package hu.mostoha.mobile.kmp.huki.util

import android.graphics.BitmapFactory
import android.graphics.Color

class AndroidTileImageInspector : TileImageInspector {
    override fun isTransparent(bytes: ByteArray): Boolean {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
        if (!bitmap.hasAlpha()) return false
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        bitmap.recycle()
        return pixels.all { Color.alpha(it) == 0 }
    }
}
