package hu.mostoha.mobile.kmp.huki.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * In-memory view of the stored tiles, fast enough for the map's HTTP interceptor.
 */
interface StoredTileIndex {
    /**
     * The `file://` tile URL of every layer key with stored tiles.
     */
    val tileUrlTemplates: StateFlow<Map<String, String>>

    /**
     * Thread-safe and never throws: the map's HTTP interceptor calls it for every tile request. Deeper than
     * [hu.mostoha.mobile.kmp.huki.util.OFFLINE_RASTER_MAX_ZOOM], a tile counts as stored when its ancestor there is.
     */
    fun isStoredTileUrl(url: String): Boolean
}
