package hu.mostoha.mobile.kmp.huki.service

import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineError
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegion
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionRequest

class FakeMapboxOfflineService(
    private val progress: List<MapboxTileRegionProgress> = emptyList(),
    private val error: MapboxOfflineError? = null,
    private val finishes: Boolean = true,
) : MapboxOfflineService {
    val requests = mutableListOf<MapboxTileRegionRequest>()
    val regionIds = mutableListOf<String>()
    var cancelCount = 0
    var clearCacheCount = 0
    var clearCacheError: String? = null
    var clearTileStoreCacheCount = 0
    var clearTileStoreCacheError: String? = null

    override fun loadTileRegion(
        request: MapboxTileRegionRequest,
        onProgress: (MapboxTileRegionProgress) -> Unit,
        onFinished: (MapboxOfflineError?) -> Unit,
    ): MapboxOfflineTask {
        requests += request
        regionIds += request.regionId
        progress.forEach(onProgress)
        if (finishes) onFinished(error)
        return object : MapboxOfflineTask {
            override fun cancel() {
                cancelCount++
            }
        }
    }

    override fun removeTileRegion(regionId: String, onFinished: () -> Unit) {
        regionIds -= regionId
        onFinished()
    }

    override fun tileRegions(onResult: (List<MapboxTileRegion>) -> Unit) {
        onResult(regionIds.map { MapboxTileRegion(it, 0, 0, 0) })
    }

    override fun clearAmbientCache(onFinished: (errorMessage: String?) -> Unit) {
        clearCacheCount++
        onFinished(clearCacheError)
    }

    override fun clearTileStoreAmbientCache(onFinished: (errorMessage: String?) -> Unit) {
        clearTileStoreCacheCount++
        onFinished(clearTileStoreCacheError)
    }
}
