package hu.mostoha.mobile.kmp.huki.ui.features.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.mapbox.maps.Style
import com.mapbox.maps.extension.compose.style.GenericStyle
import com.mapbox.maps.extension.compose.style.MapboxStyleComposable
import com.mapbox.maps.extension.compose.style.StyleColorTheme
import com.mapbox.maps.extension.compose.style.interactions.StyleInteractionsState
import com.mapbox.maps.extension.compose.style.layerPositionedContent
import com.mapbox.maps.extension.compose.style.rememberColorTheme
import com.mapbox.maps.extension.compose.style.rememberStyleColorTheme
import com.mapbox.maps.extension.compose.style.rememberStyleState
import com.mapbox.maps.extension.compose.style.standard.LightPresetValue
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardSatelliteStyle
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.extension.compose.style.standard.rememberStandardSatelliteStyleState
import com.mapbox.maps.extension.compose.style.standard.rememberStandardStyleState
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.HikingLayerSettings
import hu.mostoha.mobile.kmp.huki.model.domain.MapPoi
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterBaseMap
import hu.mostoha.mobile.kmp.huki.model.mapper.toMapPoi
import hu.mostoha.mobile.kmp.huki.theme.OutdoorsColorTheme
import hu.mostoha.mobile.kmp.huki.util.MapConstants

private typealias MapSlotContent = @Composable () -> Unit

@Composable
@MapboxStyleComposable
fun MapBaseStyle(
    baseLayer: BaseLayer,
    isDarkMode: Boolean,
    overlays: List<OverlayLayer>,
    tileScale: MapTileScale,
    hikingLayerSettings: HikingLayerSettings,
    hikingTrails: HikingTrailsLayerState,
    onPoiClick: (MapPoi) -> Boolean,
    offlineOverlayTileUrls: Map<String, String> = emptyMap(),
    offlineBaseMapTileUrl: String? = null,
) {
    // Read inside the remembered overlay content, so a setting change updates the layers instead of re-adding them
    val hikingSettings by rememberUpdatedState(hikingLayerSettings)
    val trails by rememberUpdatedState(hikingTrails)
    val currentOnPoiClick by rememberUpdatedState(onPoiClick)
    val lightPreset = if (isDarkMode) LightPresetValue.NIGHT else LightPresetValue.DAY
    val overlaySlotContent: MapSlotContent? = if (overlays.isNotEmpty()) {
        {
            OverlayTileLayers(
                overlays,
                tileScale,
                hikingSettings,
                trails,
                isDarkMap = isDarkMode,
                offlineTileUrls = offlineOverlayTileUrls,
            )
        }
    } else {
        null
    }

    when (baseLayer) {
        BaseLayer.OUTDOORS -> {
            val colorTheme = rememberColorTheme(base64 = OutdoorsColorTheme.DARK_MAP_LUT_BASE64)
            val darkColorTheme = rememberStyleColorTheme(colorTheme)
            val poiInteractions = remember {
                StyleInteractionsState().apply {
                    MapConstants.OUTDOORS_POI_LAYER_IDS.forEach { layerId ->
                        onLayerClicked(layerId) { feature, _ -> feature.toMapPoi()?.let(currentOnPoiClick) ?: false }
                    }
                }
            }

            GenericStyle(
                style = Style.OUTDOORS,
                layerPositionedContent = remember(overlays, tileScale, isDarkMode, offlineOverlayTileUrls) {
                    layerPositionedContent {
                        if (overlays.isNotEmpty()) {
                            belowLayer(MapConstants.OUTDOORS_HIKING_LAYER_BELOW_ID) {
                                OverlayTileLayers(
                                    overlays,
                                    tileScale,
                                    hikingSettings,
                                    trails,
                                    isDarkMap = isDarkMode,
                                    isDarkOutdoors = isDarkMode,
                                    offlineTileUrls = offlineOverlayTileUrls,
                                )
                            }
                        }
                    }
                },
                styleState = rememberStyleState {
                    styleColorTheme = if (isDarkMode) darkColorTheme else StyleColorTheme.STYLE_DEFAULT
                    styleInteractionsState = poiInteractions
                },
            )
        }
        BaseLayer.CITY -> {
            MapboxStandardStyle(
                middleSlot = overlaySlotContent,
                standardStyleState = rememberStandardStyleState {
                    configurationsState.lightPreset = lightPreset
                    interactionsState.onPoiClicked { poi, _ -> poi.toMapPoi()?.let(currentOnPoiClick) ?: false }
                },
            )
        }
        BaseLayer.SATELLITE -> {
            MapboxStandardSatelliteStyle(
                middleSlot = overlaySlotContent,
                standardSatelliteStyleState = rememberStandardSatelliteStyleState {
                    configurationsState.lightPreset = lightPreset
                    interactionsState = StyleInteractionsState().onFeaturesetClicked(
                        id = MapConstants.STANDARD_POI_FEATURESET_ID,
                        importId = MapConstants.STANDARD_BASEMAP_IMPORT_ID,
                    ) { feature, _ -> feature.toMapPoi()?.let(currentOnPoiClick) ?: false }
                },
            )
        }
        BaseLayer.TUHU, BaseLayer.MAPNIK, BaseLayer.OPEN_TOPO -> {
            val rasterBaseMap = requireNotNull(baseLayer.rasterBaseMap)
            val tileSize = rasterBaseMap.tileSize(tileScale)
            GenericStyle(
                style = RasterBaseMap.STYLE_JSON,
                layerPositionedContent = remember(
                    rasterBaseMap,
                    overlays,
                    tileScale,
                    offlineOverlayTileUrls,
                    offlineBaseMapTileUrl,
                ) {
                    layerPositionedContent {
                        aboveLayer(RasterBaseMap.BACKGROUND_LAYER_ID) {
                            // Re-added with the overlays, or a new overlay lands under the raster tiles
                            key(rasterBaseMap, overlays, offlineOverlayTileUrls, offlineBaseMapTileUrl) {
                                RasterBaseMapLayer(rasterBaseMap, tileSize, offlineBaseMapTileUrl)
                                OverlayTileLayers(
                                    overlays,
                                    tileScale,
                                    hikingSettings,
                                    trails,
                                    offlineTileUrls = offlineOverlayTileUrls,
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}
