package hu.mostoha.mobile.kmp.huki.util

import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UIRectFill
import platform.posix.memcpy
import kotlin.test.Test

@OptIn(ExperimentalForeignApi::class)
class IosTileImageInspectorTest {

    private val inspector = IosTileImageInspector()

    @Test
    fun `Given fully transparent PNG - When inspecting - Then it is transparent`() {
        val bytes = tile(isPng = true) {}

        inspector.isTransparent(bytes) shouldBe true
    }

    @Test
    fun `Given PNG with one visible pixel - When inspecting - Then it is not transparent`() {
        val bytes = tile(isPng = true) {
            UIColor.redColor.setFill()
            UIRectFill(CGRectMake(128.0, 128.0, 1.0, 1.0))
        }

        inspector.isTransparent(bytes) shouldBe false
    }

    @Test
    fun `Given opaque JPEG - When inspecting - Then it is not transparent`() {
        val bytes = tile(isPng = false) {
            UIColor.whiteColor.setFill()
            UIRectFill(CGRectMake(0.0, 0.0, 256.0, 256.0))
        }

        inspector.isTransparent(bytes) shouldBe false
    }

    @Test
    fun `Given bytes that are no image - When inspecting - Then it is not transparent`() {
        inspector.isTransparent(byteArrayOf(1, 2, 3)) shouldBe false
    }

    private fun tile(isPng: Boolean, draw: () -> Unit): ByteArray {
        UIGraphicsBeginImageContextWithOptions(CGSizeMake(256.0, 256.0), false, 1.0)
        draw()
        val image = requireNotNull(UIGraphicsGetImageFromCurrentImageContext())
        UIGraphicsEndImageContext()
        val data = requireNotNull(if (isPng) UIImagePNGRepresentation(image) else UIImageJPEGRepresentation(image, 1.0))
        return data.toByteArray()
    }

    private fun NSData.toByteArray(): ByteArray {
        val bytes = ByteArray(length.toInt())
        bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
        return bytes
    }
}
