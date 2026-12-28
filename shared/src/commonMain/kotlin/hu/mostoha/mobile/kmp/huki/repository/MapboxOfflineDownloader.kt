package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineError
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegion
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import kotlinx.coroutines.flow.Flow

interface MapboxOfflineDownloader {
    /**
     * Loads a region for [styleUris], with [tiles] as its geometry: a corridor tile cover. Loading the same region
     * again only fetches what is missing, or with [refresh] also what expired; without [tiles] it keeps the stored
     * geometry. Fails with [MapboxOfflineException].
     */
    fun download(
        regionId: String,
        tiles: Collection<MapTile>?,
        styleUris: List<String>,
        refresh: Boolean = false,
    ): Flow<MapboxTileRegionProgress>

    /**
     * Also frees the regions' tiles no other region uses: Mapbox would keep them on disk as cache, up to 1 GB. Unknown
     * ids are ignored.
     */
    suspend fun deleteRegions(regionIds: List<String>)

    suspend fun regions(): List<MapboxTileRegion>

    /**
     * Clears Mapbox's cache of the map browsed online, the downloaded regions stay. Fails with [IllegalStateException].
     */
    suspend fun clearAmbientCache()

    companion object {
        /**
         * The zoom of the squares that make up a region's geometry: finer than a tile pack, far fewer than the cover.
         */
        const val GEOMETRY_ZOOM = 13
    }
}

class MapboxOfflineException(val error: MapboxOfflineError) :
    Exception("Mapbox offline: ${error.type} ${error.message}")
