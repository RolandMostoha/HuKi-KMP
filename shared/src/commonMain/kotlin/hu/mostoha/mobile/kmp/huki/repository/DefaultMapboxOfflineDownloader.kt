package hu.mostoha.mobile.kmp.huki.repository

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegion
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionRequest
import hu.mostoha.mobile.kmp.huki.service.MapboxOfflineService
import hu.mostoha.mobile.kmp.huki.util.cornerRing
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class DefaultMapboxOfflineDownloader(private val service: MapboxOfflineService) : MapboxOfflineDownloader {

    override fun download(
        regionId: String,
        tiles: Collection<MapTile>?,
        styleUris: List<String>,
        refresh: Boolean,
    ): Flow<MapboxTileRegionProgress> =
        callbackFlow {
            val request = MapboxTileRegionRequest(
                regionId = regionId,
                styleUris = styleUris,
                polygons = tiles?.let { regionTiles(it).map { tile -> tile.cornerRing(GEOMETRY_INSET) } },
                minZoom = MIN_ZOOM,
                maxZoom = MAX_ZOOM,
                acceptsExpired = !refresh,
            )
            val task = service.loadTileRegion(
                request = request,
                onProgress = { trySend(it) },
                onFinished = { error -> if (error == null) close() else close(MapboxOfflineException(error)) },
            )
            awaitClose { task.cancel() }
        }

    override suspend fun deleteRegions(regionIds: List<String>) {
        regionIds.forEach { regionId ->
            suspendCancellableCoroutine { continuation ->
                service.removeTileRegion(regionId) { if (continuation.isActive) continuation.resume(Unit) }
            }
        }
        suspendCancellableCoroutine { continuation ->
            service.clearTileStoreAmbientCache { errorMessage ->
                errorMessage?.let { Logger.w { "Offline: failed to free the tiles of regions $regionIds: $it" } }
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }

    override suspend fun regions(): List<MapboxTileRegion> =
        suspendCancellableCoroutine { continuation ->
            service.tileRegions { regions -> if (continuation.isActive) continuation.resume(regions) }
        }

    override suspend fun clearAmbientCache() =
        suspendCancellableCoroutine { continuation ->
            service.clearAmbientCache { errorMessage ->
                if (!continuation.isActive) return@clearAmbientCache
                if (errorMessage == null) {
                    continuation.resume(Unit)
                } else {
                    continuation.resumeWithException(IllegalStateException(errorMessage))
                }
            }
        }

    private fun regionTiles(tiles: Collection<MapTile>): Set<MapTile> =
        tiles.filter { it.z >= MapboxOfflineDownloader.GEOMETRY_ZOOM }
            .mapTo(mutableSetOf()) { it.parent(it.z - MapboxOfflineDownloader.GEOMETRY_ZOOM) }

    private companion object {
        /**
         * Mapbox vector tilesets end at zoom 16 and are overzoomed beyond it.
         */
        const val MIN_ZOOM = 0
        const val MAX_ZOOM = 16

        /**
         * Mapbox also downloads the packs a region only touches: without it, an edge on a pack's border adds a whole
         * row of them.
         */
        const val GEOMETRY_INSET = 0.01
    }
}
