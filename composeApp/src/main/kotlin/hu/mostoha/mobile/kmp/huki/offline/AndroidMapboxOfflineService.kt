package hu.mostoha.mobile.kmp.huki.offline

import com.mapbox.common.TileRegionError
import com.mapbox.common.TileRegionErrorType
import com.mapbox.common.TileRegionLoadOptions
import com.mapbox.common.TileStore
import com.mapbox.geojson.MultiPolygon
import com.mapbox.geojson.Point
import com.mapbox.maps.GlyphsRasterizationMode
import com.mapbox.maps.MapboxMap
import com.mapbox.maps.OfflineManager
import com.mapbox.maps.StylePackLoadOptions
import com.mapbox.maps.TilesetDescriptorOptions
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineError
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineErrorType
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegion
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionRequest
import hu.mostoha.mobile.kmp.huki.service.MapboxOfflineService
import hu.mostoha.mobile.kmp.huki.service.MapboxOfflineTask

class AndroidMapboxOfflineService(private val pixelRatio: Float) : MapboxOfflineService {
    private val offlineManager by lazy { OfflineManager() }
    private val tileStore by lazy { TileStore.create() }

    override fun loadTileRegion(
        request: MapboxTileRegionRequest,
        onProgress: (MapboxTileRegionProgress) -> Unit,
        onFinished: (MapboxOfflineError?) -> Unit,
    ): MapboxOfflineTask {
        val cancelable = tileStore.loadTileRegion(
            request.regionId,
            request.toLoadOptions(),
            { progress ->
                onProgress(
                    MapboxTileRegionProgress(
                        completedResourceCount = progress.completedResourceCount,
                        requiredResourceCount = progress.requiredResourceCount,
                        completedResourceSize = progress.completedResourceSize,
                    ),
                )
            },
            { result -> onFinished(result.error?.toOfflineError()) },
        )
        return object : MapboxOfflineTask {
            override fun cancel() = cancelable.cancel()
        }
    }

    override fun removeTileRegion(regionId: String, onFinished: () -> Unit) {
        tileStore.removeTileRegion(regionId) { onFinished() }
    }

    override fun tileRegions(onResult: (List<MapboxTileRegion>) -> Unit) {
        tileStore.getAllTileRegions { result ->
            val regions = result.value.orEmpty()
            onResult(
                regions.map {
                    MapboxTileRegion(
                        id = it.id,
                        completedResourceCount = it.completedResourceCount,
                        requiredResourceCount = it.requiredResourceCount,
                        completedResourceSize = it.completedResourceSize,
                    )
                },
            )
        }
    }

    override fun clearAmbientCache(onFinished: (errorMessage: String?) -> Unit) {
        MapboxMap.clearData { result -> onFinished(result.error) }
    }

    override fun clearTileStoreAmbientCache(onFinished: (errorMessage: String?) -> Unit) {
        tileStore.clearAmbientCache { result -> onFinished(result.error?.message) }
    }

    private fun MapboxTileRegionRequest.toLoadOptions(): TileRegionLoadOptions {
        val stylePackOptions = StylePackLoadOptions.Builder()
            .glyphsRasterizationMode(GlyphsRasterizationMode.IDEOGRAPHS_RASTERIZED_LOCALLY)
            .acceptExpired(acceptsExpired)
            .build()
        val descriptors = styleUris.map { styleUri ->
            offlineManager.createTilesetDescriptor(
                TilesetDescriptorOptions.Builder()
                    .styleURI(styleUri)
                    .minZoom(minZoom.toByte())
                    .maxZoom(maxZoom.toByte())
                    .pixelRatio(pixelRatio)
                    .stylePackOptions(stylePackOptions)
                    .build(),
            )
        }
        val geometry = polygons?.let { polygons ->
            MultiPolygon.fromLngLats(
                polygons.map { ring -> listOf(ring.map { Point.fromLngLat(it.longitude, it.latitude) }) },
            )
        }
        return TileRegionLoadOptions.Builder()
            .geometry(geometry)
            .descriptors(descriptors)
            .acceptExpired(acceptsExpired)
            .build()
    }

    private fun TileRegionError.toOfflineError(): MapboxOfflineError = MapboxOfflineError(type.toErrorType(), message)

    private fun TileRegionErrorType.toErrorType(): MapboxOfflineErrorType =
        when (this) {
            TileRegionErrorType.CANCELED -> MapboxOfflineErrorType.CANCELED
            TileRegionErrorType.TILE_COUNT_EXCEEDED -> MapboxOfflineErrorType.TILE_COUNT_EXCEEDED
            TileRegionErrorType.DISK_FULL -> MapboxOfflineErrorType.DISK_FULL
            else -> MapboxOfflineErrorType.OTHER
        }
}
