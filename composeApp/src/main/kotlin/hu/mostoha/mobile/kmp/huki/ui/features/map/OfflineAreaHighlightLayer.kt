package hu.mostoha.mobile.kmp.huki.ui.features.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mapbox.maps.AnnotatedFeature
import com.mapbox.maps.ViewAnnotationAnchor
import com.mapbox.maps.ViewAnnotationAnchorConfig
import com.mapbox.maps.ViewAnnotationOptions
import com.mapbox.maps.extension.compose.MapboxMapComposable
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.style.ColorValue
import com.mapbox.maps.extension.compose.style.DoubleValue
import com.mapbox.maps.extension.compose.style.StringValue
import com.mapbox.maps.extension.compose.style.layers.generated.FillLayer
import com.mapbox.maps.extension.compose.style.layers.generated.LineCapValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineJoinValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineLayer
import com.mapbox.maps.extension.compose.style.sources.GeoJSONData
import com.mapbox.maps.extension.compose.style.sources.generated.GeoJsonSourceState
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaHighlight
import hu.mostoha.mobile.kmp.huki.model.mapper.toPoint
import hu.mostoha.mobile.kmp.huki.theme.AppThemeOnMap
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.LocalIsDarkTheme
import hu.mostoha.mobile.kmp.huki.theme.MapLighting
import hu.mostoha.mobile.kmp.huki.theme.OutdoorsColorTheme
import hu.mostoha.mobile.kmp.huki.ui.features.offlinedownload.OfflineAreaSizePill
import hu.mostoha.mobile.kmp.huki.util.mokoColor

private const val MASK_LAYER_ID = "offline_area_mask_layer"
private const val OUTLINE_LAYER_ID = "offline_area_outline_layer"
private const val MASK_OPACITY = 0.3
private const val MASK_DARK_OPACITY = 0.45
private const val OUTLINE_WIDTH = 2.5

@Composable
@MapboxMapComposable
fun OfflineAreaHighlightLayer(highlight: OfflineAreaHighlight) {
    val isDarkMode = LocalIsDarkTheme.current
    val maskSource = rememberHighlightSource(highlight.maskGeoJson)
    val outlineSource = rememberHighlightSource(highlight.outlineGeoJson)
    val outlineColor = mokoColor(SharedRes.colors.offlineAreaOutline)
    FillLayer(sourceState = maskSource, layerId = MASK_LAYER_ID) {
        fillColor = ColorValue(Color.Black)
        fillOpacity = DoubleValue(if (isDarkMode) MASK_DARK_OPACITY else MASK_OPACITY)
        fillColorUseTheme = StringValue(OutdoorsColorTheme.COLOR_USE_THEME_NONE)
        fillEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
    }
    LineLayer(sourceState = outlineSource, layerId = OUTLINE_LAYER_ID) {
        lineWidth = DoubleValue(OUTLINE_WIDTH)
        lineColor = ColorValue(outlineColor)
        lineCap = LineCapValue.ROUND
        lineJoin = LineJoinValue.ROUND
        lineColorUseTheme = StringValue(OutdoorsColorTheme.COLOR_USE_THEME_NONE)
        lineEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
    }
    OfflineAreaSizeAnnotation(highlight = highlight)
}

@Composable
@MapboxMapComposable
private fun OfflineAreaSizeAnnotation(highlight: OfflineAreaHighlight) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    ViewAnnotation(
        options = ViewAnnotationOptions.Builder()
            .annotatedFeature(AnnotatedFeature(highlight.labelLocation.toPoint()))
            .variableAnchors(
                listOf(ViewAnnotationAnchorConfig.Builder().anchor(ViewAnnotationAnchor.TOP).build()),
            )
            .allowOverlap(true)
            .allowOverlapWithPuck(true)
            .ignoreCameraPadding(true)
            .build(),
    ) {
        AppThemeOnMap {
            AnimatedVisibility(visibleState = visibleState, enter = fadeIn(), exit = fadeOut()) {
                // The padding gives the pill's shadow room inside the annotation's view
                OfflineAreaSizePill(
                    areaSquareKilometers = highlight.areaSquareKilometers,
                    modifier = Modifier.padding(
                        start = Dimens.Small,
                        top = Dimens.Medium,
                        end = Dimens.Small,
                        bottom = Dimens.Small,
                    ),
                )
            }
        }
    }
}

@Composable
private fun rememberHighlightSource(geoJson: String): GeoJsonSourceState {
    val source = rememberGeoJsonSource()
    LaunchedEffect(geoJson) {
        source.data = GeoJSONData(geoJson)
    }
    return source
}
