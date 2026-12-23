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

@Composable
@MapboxMapComposable
fun OverlayTileLayer(overlay: OverlayLayer, raster: RasterOverlay, tileScale: MapTileScale) {
    val sourceId = overlay.sourceId(tileScale)
    key(sourceId) {
        RasterLayer(
            layerId = sourceId,
            sourceState = rememberRasterSourceState(sourceId = sourceId) {
                tileSize = LongValue(raster.scaledTileSize(tileScale))
                tiles = StringListValue(raster.scaledTiles(tileScale))
                minZoom = LongValue(raster.minZoom)
                maxZoom = LongValue(raster.maxZoom)
                prefetchZoomDelta = LongValue(raster.prefetchZoomDelta)
                maxOverscaleFactorForParentTiles = LongValue(raster.maxOverscaleFactorForParentTiles)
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
) {
    // A layer added later is placed at the anchor, not after its siblings, so all are re-added to keep the order
    key(overlays) {
        overlays.forEach { overlay ->
            val raster = overlay.raster
            if (raster != null) {
                OverlayTileLayer(overlay, raster, tileScale)
            } else {
                HikingVectorLayer(hikingLayerSettings, isDarkMap, isDarkOutdoors, hikingTrails)
            }
        }
    }
}
