package hu.mostoha.mobile.kmp.huki.ui.features.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.mapbox.maps.extension.compose.MapboxMapComposable
import com.mapbox.maps.extension.compose.style.DoubleValue
import com.mapbox.maps.extension.compose.style.LongValue
import com.mapbox.maps.extension.compose.style.StringListValue
import com.mapbox.maps.extension.compose.style.StringValue
import com.mapbox.maps.extension.compose.style.layers.generated.RasterLayer
import com.mapbox.maps.extension.compose.style.sources.generated.rememberRasterSourceState
import hu.mostoha.mobile.kmp.huki.model.domain.HikingLayerSettings
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterOverlay
import hu.mostoha.mobile.kmp.huki.theme.MapLighting
import hu.mostoha.mobile.kmp.huki.util.OFFLINE_MAX_OVERSCALE_FACTOR_FOR_PARENT_TILES
import hu.mostoha.mobile.kmp.huki.util.offlineRasterMaxZoom

@Composable
@MapboxMapComposable
fun OverlayTileLayer(
    raster: RasterOverlay,
    tileScale: MapTileScale,
    tiles: List<String>,
    sourceId: String,
    maxZoom: Long = raster.maxZoom,
    parentTilesOverscaleFactor: Long = raster.maxOverscaleFactorForParentTiles,
) {
    key(sourceId) {
        RasterLayer(
            layerId = sourceId,
            sourceState = rememberRasterSourceState(sourceId = sourceId) {
                tileSize = LongValue(raster.scaledTileSize(tileScale))
                this.tiles = StringListValue(tiles)
                minZoom = LongValue(raster.minZoom)
                this.maxZoom = LongValue(maxZoom)
                prefetchZoomDelta = LongValue(raster.prefetchZoomDelta)
                maxOverscaleFactorForParentTiles = LongValue(parentTilesOverscaleFactor)
                raster.attribution?.let { attribution = StringValue(it) }
            },
        ) {
            rasterEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
        }
    }
}

@Composable
@MapboxMapComposable
fun OverlayTileLayers(
    overlays: List<OverlayLayer>,
    tileScale: MapTileScale,
    hikingLayerSettings: HikingLayerSettings,
    hikingTrails: HikingTrailsLayerState,
    isDarkMap: Boolean = false,
    isDarkOutdoors: Boolean = false,
    offlineTileUrls: Map<String, String> = emptyMap(),
) {
    // A layer added later is placed at the anchor, not after its siblings, so all are re-added to keep the order
    key(overlays, offlineTileUrls) {
        overlays.forEach { overlay ->
            val raster = overlay.raster
            if (raster != null) {
                val sourceId = overlay.sourceId(tileScale)
                OverlayTileLayer(raster, tileScale, raster.tiles, sourceId)
                offlineTileUrls[sourceId]?.let { url ->
                    OverlayTileLayer(
                        raster = raster,
                        tileScale = tileScale,
                        tiles = listOf(url),
                        sourceId = sourceId + OFFLINE_SOURCE_SUFFIX,
                        maxZoom = offlineRasterMaxZoom(raster.maxZoom),
                        parentTilesOverscaleFactor = OFFLINE_MAX_OVERSCALE_FACTOR_FOR_PARENT_TILES,
                    )
                }
            } else {
                HikingVectorLayer(hikingLayerSettings, isDarkMap, isDarkOutdoors, hikingTrails)
            }
        }
    }
}

const val OFFLINE_SOURCE_SUFFIX = "-offline"
