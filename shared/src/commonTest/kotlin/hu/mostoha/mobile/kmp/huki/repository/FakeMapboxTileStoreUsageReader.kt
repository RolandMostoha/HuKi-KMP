package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapboxStoredPack
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileStoreUsage

/**
 * Every region shares the same packs, as the low zoom ones are in the real tile store.
 */
class FakeMapboxTileStoreUsageReader(
    private val mapbox: FakeMapboxOfflineDownloader = FakeMapboxOfflineDownloader(),
) : MapboxTileStoreUsageReader {
    var failure: Exception? = null
    var usedTilePacks: Long? = null
    var storedPacks: List<MapboxStoredPack> = emptyList()
    val storedPackRequests = mutableListOf<Collection<String>>()

    override suspend fun usage(): MapboxTileStoreUsage {
        failure?.let { throw it }
        usedTilePacks?.let { return MapboxTileStoreUsage(bytes = 0, tilePacks = it) }
        return if (mapbox.regionIds.isEmpty()) {
            MapboxTileStoreUsage(bytes = 0, tilePacks = 0)
        } else {
            MapboxTileStoreUsage(bytes = FakeMapboxOfflineDownloader.REGION_BYTES, tilePacks = FakeMapboxOfflineDownloader.REGION_PACKS)
        }
    }

    override suspend fun storedPacks(regionIds: Collection<String>): List<MapboxStoredPack> {
        failure?.let { throw it }
        storedPackRequests += regionIds
        return if (regionIds.isEmpty()) emptyList() else storedPacks
    }
}
