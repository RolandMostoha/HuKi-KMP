package hu.mostoha.mobile.kmp.huki.util

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create

/**
 * [EmptyTileResponse.pngBytes] for the Swift interceptor.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun emptyTilePngData(): NSData {
    val bytes = EmptyTileResponse.pngBytes
    return bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
}
