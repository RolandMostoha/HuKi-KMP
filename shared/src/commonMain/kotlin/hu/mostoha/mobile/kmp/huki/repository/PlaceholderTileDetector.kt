package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile

/**
 * Spots a tile server answering a refused bulk download with one placeholder image ("Access blocked") and a success
 * status. Real tiles repeat too (open water, forest), so a repeated content is only a suspect until a canary tile,
 * one at a low zoom where real tiles are never uniform, is compared with it. Not thread-safe.
 */
class PlaceholderTileDetector(private val threshold: Int = THRESHOLD) {
    private val tilesByContent = mutableMapOf<ContentKey, MutableList<MapTile>>()
    private val realContents = mutableSetOf<ContentKey>()

    /**
     * Records a downloaded non-empty tile. Returns every tile with its content once [threshold] tiles share it and it
     * is not known as real yet: then the canary decides.
     */
    fun record(tile: MapTile, bytes: ByteArray): List<MapTile>? {
        val key = ContentKey(bytes)
        if (key in realContents) return null
        val tiles = tilesByContent.getOrPut(key) { mutableListOf() }
        tiles += tile
        return tiles.toList().takeIf { it.size >= threshold }
    }

    fun markReal(bytes: ByteArray) {
        val key = ContentKey(bytes)
        realContents += key
        tilesByContent.remove(key)
    }

    /**
     * Size and hash only, so the tiles' bytes aren't kept: a collision costs one canary request, never a refusal.
     */
    private data class ContentKey(
        val size: Int,
        val hash: Int,
    ) {
        constructor(bytes: ByteArray) : this(bytes.size, bytes.contentHashCode())
    }

    companion object {
        private const val THRESHOLD = 8

        /**
         * A tile at this zoom spans ~100 km in Hungary: it is never a single colour.
         */
        const val CANARY_ZOOM = 8
    }
}
