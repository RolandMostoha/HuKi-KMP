package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapboxStoredPack
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileStoreUsage

interface MapboxTileStoreUsageReader {
    /**
     * What Mapbox's tile store keeps for the offline regions, a tile pack or resource shared by several regions
     * counted once. Fails when the store can't be read.
     */
    suspend fun usage(): MapboxTileStoreUsage

    /**
     * The downloaded tile packs of the tilesets the [regionIds] use, whichever region they were loaded for.
     */
    suspend fun storedPacks(regionIds: Collection<String>): List<MapboxStoredPack>
}
