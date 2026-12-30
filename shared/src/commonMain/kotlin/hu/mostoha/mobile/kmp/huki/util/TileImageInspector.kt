package hu.mostoha.mobile.kmp.huki.util

interface TileImageInspector {
    /**
     * True when every pixel is fully transparent: such a tile draws nothing and is stored without a file.
     */
    fun isTransparent(bytes: ByteArray): Boolean
}
