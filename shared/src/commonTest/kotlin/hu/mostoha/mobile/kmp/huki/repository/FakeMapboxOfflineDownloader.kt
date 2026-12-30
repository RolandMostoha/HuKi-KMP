package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineError
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegion
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.yield

class FakeMapboxOfflineDownloader(
    private val progress: List<MapboxTileRegionProgress> = listOf(MapboxTileRegionProgress(20, 20, 5000)),
    private val resumedProgress: List<MapboxTileRegionProgress> = progress,
    private val error: MapboxOfflineError? = null,
) : MapboxOfflineDownloader {
    val styleUris = mutableListOf<List<String>>()
    val refreshes = mutableListOf<Boolean>()
    val regionIds = mutableListOf<String>()
    var deleteRegionsCount = 0
    var regionsFailure: Exception? = null
    val geometries = mutableListOf<Collection<MapTile>?>()

    override fun download(
        regionId: String,
        tiles: Collection<MapTile>?,
        styleUris: List<String>,
        refresh: Boolean,
    ): Flow<MapboxTileRegionProgress> =
        flow {
            refreshes += refresh
            this@FakeMapboxOfflineDownloader.styleUris += styleUris
            regionIds += regionId
            geometries += tiles
            val isResumed = refreshes.size > 1
            (if (isResumed) resumedProgress else progress).forEach {
                emit(it)
                yield()
            }
            error?.let { throw MapboxOfflineException(it) }
        }

    override suspend fun deleteRegions(regionIds: List<String>) {
        deleteRegionsCount++
        this.regionIds -= regionIds.toSet()
    }

    override suspend fun clearAmbientCache() = Unit

    override suspend fun regions(): List<MapboxTileRegion> {
        regionsFailure?.let { throw it }
        return regionIds.map { MapboxTileRegion(it, REGION_PACKS, REGION_PACKS, REGION_BYTES) }
    }

    companion object {
        const val REGION_PACKS = 30L
        const val REGION_BYTES = 60_000_000L
    }
}
