package hu.mostoha.mobile.kmp.huki.util

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosTileImageInspector : TileImageInspector {
    override fun isTransparent(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        val image = UIImage.imageWithData(data)?.CGImage ?: return false
        val alphaInfo = CGImageGetAlphaInfo(image)
        if (alphaInfo == CGImageAlphaInfo.kCGImageAlphaNone ||
            alphaInfo == CGImageAlphaInfo.kCGImageAlphaNoneSkipLast ||
            alphaInfo == CGImageAlphaInfo.kCGImageAlphaNoneSkipFirst
        ) {
            return false
        }
        val width = CGImageGetWidth(image)
        val height = CGImageGetHeight(image)
        val pixelCount = (width * height).toInt()
        return memScoped {
            val buffer = allocArray<UByteVar>(pixelCount * BYTES_PER_PIXEL)
            val colorSpace = CGColorSpaceCreateDeviceRGB()
            val context = CGBitmapContextCreate(
                data = buffer,
                width = width,
                height = height,
                bitsPerComponent = BITS_PER_COMPONENT,
                bytesPerRow = width * BYTES_PER_PIXEL.toULong(),
                space = colorSpace,
                bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value,
            )
            CGColorSpaceRelease(colorSpace)
            if (context == null) return@memScoped false
            CGContextDrawImage(context, CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()), image)
            CGContextRelease(context)
            (0 until pixelCount).all { buffer[it * BYTES_PER_PIXEL + ALPHA_OFFSET].toInt() == 0 }
        }
    }

    private companion object {
        const val BYTES_PER_PIXEL = 4
        const val ALPHA_OFFSET = 3
        const val BITS_PER_COMPONENT = 8uL
    }
}
