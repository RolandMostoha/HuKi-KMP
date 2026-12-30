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
import hu.mostoha.mobile.kmp.huki.model.domain.RasterBaseMap
import hu.mostoha.mobile.kmp.huki.theme.MapLighting
import hu.mostoha.mobile.kmp.huki.util.OFFLINE_MAX_OVERSCALE_FACTOR_FOR_PARENT_TILES
import hu.mostoha.mobile.kmp.huki.util.offlineRasterMaxZoom

@Composable
@MapboxMapComposable
fun RasterBaseMapLayer(rasterBaseMap: RasterBaseMap, tileSize: Long, offlineTileUrl: String? = null) {
    val layerId = rasterBaseMap.layerId(tileSize)
    RasterBaseMapSourceLayer(rasterBaseMap, tileSize, rasterBaseMap.tiles, layerId, rasterBaseMap.maxZoom)
    offlineTileUrl?.let { url ->
        RasterBaseMapSourceLayer(
            rasterBaseMap = rasterBaseMap,
            tileSize = tileSize,
            tiles = listOf(url),
            layerId = layerId + OFFLINE_SOURCE_SUFFIX,
            maxZoom = offlineRasterMaxZoom(rasterBaseMap.maxZoom),
            parentTilesOverscaleFactor = OFFLINE_MAX_OVERSCALE_FACTOR_FOR_PARENT_TILES,
        )
    }
}

@Composable
@MapboxMapComposable
private fun RasterBaseMapSourceLayer(
    rasterBaseMap: RasterBaseMap,
    tileSize: Long,
    tiles: List<String>,
    layerId: String,
    maxZoom: Long,
    parentTilesOverscaleFactor: Long? = null,
) {
    key(layerId) {
        RasterLayer(
            layerId = layerId,
            sourceState = rememberRasterSourceState(sourceId = layerId) {
                this.tileSize = LongValue(tileSize)
                this.tiles = StringListValue(tiles)
                minZoom = LongValue(rasterBaseMap.minZoom)
                this.maxZoom = LongValue(maxZoom)
                parentTilesOverscaleFactor?.let { maxOverscaleFactorForParentTiles = LongValue(it) }
                attribution = StringValue(rasterBaseMap.attribution)
            },
        ) {
            rasterEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
        }
    }
}
