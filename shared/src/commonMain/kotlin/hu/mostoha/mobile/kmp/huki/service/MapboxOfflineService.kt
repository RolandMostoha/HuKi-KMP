package hu.mostoha.mobile.kmp.huki.service

import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineError
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegion
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionRequest

/**
 * Mapbox's TileStore, implemented natively per platform. Callbacks may run on any thread.
 */
interface MapboxOfflineService {
    /**
     * Loads the region's tiles and the style packs of its styles. [onFinished] is called once, with null on success.
     */
    fun loadTileRegion(
        request: MapboxTileRegionRequest,
        onProgress: (MapboxTileRegionProgress) -> Unit,
        onFinished: (MapboxOfflineError?) -> Unit,
    ): MapboxOfflineTask

    /**
     * Its tiles move to the TileStore's ambient cache, still on disk until it is cleared. [onFinished] is called once.
     */
    fun removeTileRegion(regionId: String, onFinished: () -> Unit)

    fun tileRegions(onResult: (List<MapboxTileRegion>) -> Unit)

    /**
     * Clears the tiles Mapbox cached while the map was browsed online. [onFinished] is called once, null on success.
     */
    fun clearAmbientCache(onFinished: (errorMessage: String?) -> Unit)

    /**
     * Frees the TileStore's ambient cache: the tiles of removed regions no other region uses, and the vector tiles
     * cached online. [onFinished] is called once, null on success.
     */
    fun clearTileStoreAmbientCache(onFinished: (errorMessage: String?) -> Unit)
}

interface MapboxOfflineTask {
    fun cancel()
}
