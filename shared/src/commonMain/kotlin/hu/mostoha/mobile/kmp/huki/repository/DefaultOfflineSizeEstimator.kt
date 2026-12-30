package hu.mostoha.mobile.kmp.huki.repository

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxStoredPack
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerEstimate
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.util.OFFLINE_MIN_ZOOM
import hu.mostoha.mobile.kmp.huki.util.areaSquareKilometers
import hu.mostoha.mobile.kmp.huki.util.averageRasterTileBytes
import hu.mostoha.mobile.kmp.huki.util.corridorOutline
import hu.mostoha.mobile.kmp.huki.util.mapboxPackLevels
import hu.mostoha.mobile.kmp.huki.util.offlineTileCover
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * The tiles or Mapbox packs not stored yet × their average size, all on the device. Mapbox's own estimate asks its
 * servers about every pack, up to a minute for a large area.
 */
class DefaultOfflineSizeEstimator(
    private val tileStore: OfflineTileStore,
    private val mapboxTileStoreUsageReader: MapboxTileStoreUsageReader,
    private val offlineAreas: Flow<List<OfflineArea>>,
    private val defaultDispatcher: CoroutineDispatcher,
) : OfflineSizeEstimator {

    override suspend fun estimate(layer: OfflineLayer, geometry: OfflineAreaGeometry): OfflineLayerEstimate =
        when (layer) {
            is OfflineLayer.Raster -> estimateRaster(layer.layer, geometry)
            is OfflineLayer.Mapbox -> estimateMapbox(layer, geometry)
        }

    override suspend fun areaSquareKilometers(geometry: OfflineAreaGeometry): Double =
        withContext(defaultDispatcher) {
            when (geometry) {
                is OfflineAreaGeometry.Corridor ->
                    corridorOutline(geometry.path, geometry.radius).areaSquareKilometers
                is OfflineAreaGeometry.Rectangle -> geometry.bounds.areaSquareKilometers()
            }
        }

    private suspend fun estimateRaster(
        layer: OfflineRasterLayer,
        geometry: OfflineAreaGeometry,
    ): OfflineLayerEstimate {
        val zooms = maxOf(OFFLINE_MIN_ZOOM, layer.minZoom)..layer.maxZoom
        val cover = withContext(defaultDispatcher) { offlineTileCover(geometry, zooms) }
        val stored = tileStore.storedTiles().filter { it.layerKey == layer.layerKey }.mapTo(HashSet()) { it.tile }
        val tileCount = withContext(defaultDispatcher) { cover.count { it !in stored }.toLong() }
        return OfflineLayerEstimate(
            tileCount,
            OfflineCountUnit.TILES,
            tileCount * averageRasterTileBytes(layer.layerKey),
        )
    }

    private suspend fun estimateMapbox(
        layer: OfflineLayer.Mapbox,
        geometry: OfflineAreaGeometry,
    ): OfflineLayerEstimate {
        val coverZoom = MapboxOfflineDownloader.GEOMETRY_ZOOM
        val cover = withContext(defaultDispatcher) { offlineTileCover(geometry, coverZoom..coverZoom) }
        val storedByZoom = storedPacksIn(cover, layer).groupingBy { it.tile.z }.eachCount()
        val missingByLevel = withContext(defaultDispatcher) {
            mapboxPackLevels(layer).associateWith { level ->
                val tiles = cover.mapTo(HashSet()) { it.parent(coverZoom - level.zoom) }
                (tiles.size * level.packsPerTile - (storedByZoom[level.zoom] ?: 0)).coerceAtLeast(0)
            }
        }
        return OfflineLayerEstimate(
            count = missingByLevel.values.sum(),
            unit = OfflineCountUnit.PACKS,
            sizeBytes = missingByLevel.entries.sumOf { (level, packs) -> packs * level.averagePackBytes },
        )
    }

    private suspend fun storedPacksIn(cover: Set<MapTile>, layer: OfflineLayer.Mapbox): List<MapboxStoredPack> {
        val regionIds = regionIdsOf(layer)
        val packs = try {
            mapboxTileStoreUsageReader.storedPacks(regionIds)
        } catch (exception: CancellationException) {
            throw exception
        } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
            Logger.e(exception) { "Offline: failed to read the stored Mapbox packs." }
            emptyList()
        }
        return withContext(defaultDispatcher) {
            val coverZoom = MapboxOfflineDownloader.GEOMETRY_ZOOM
            val coverByZoom = mutableMapOf<Int, Set<MapTile>>()
            packs.filter { pack ->
                val zoom = pack.tile.z
                zoom in 0..coverZoom &&
                    pack.tile in coverByZoom.getOrPut(zoom) { cover.mapTo(HashSet()) { it.parent(coverZoom - zoom) } }
            }
        }
    }

    /**
     * The regions that hold only [layer]. Styles share a region, so only areas of this one style tell which tilesets
     * it uses.
     */
    private suspend fun regionIdsOf(layer: OfflineLayer.Mapbox): List<String> {
        val areas = offlineAreas.first()
        return when (layer) {
            is OfflineLayer.MapboxStyle ->
                areas
                    .filter { area -> area.layers.filterIsInstance<OfflineLayer.MapboxStyle>() == listOf(layer) }
                    .map { it.id }
            is OfflineLayer.MapboxTileset -> areas.filter { layer in it.layers }.map { layer.regionId(it.id) }
        }
    }
}
