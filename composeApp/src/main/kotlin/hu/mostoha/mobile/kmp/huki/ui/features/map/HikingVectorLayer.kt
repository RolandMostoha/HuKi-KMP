package hu.mostoha.mobile.kmp.huki.ui.features.map

import androidx.compose.runtime.Composable
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMapComposable
import com.mapbox.maps.extension.compose.style.BooleanValue
import com.mapbox.maps.extension.compose.style.ColorValue
import com.mapbox.maps.extension.compose.style.DoubleListValue
import com.mapbox.maps.extension.compose.style.DoubleValue
import com.mapbox.maps.extension.compose.style.LongValue
import com.mapbox.maps.extension.compose.style.StringValue
import com.mapbox.maps.extension.compose.style.layers.Filter
import com.mapbox.maps.extension.compose.style.layers.ImageValue
import com.mapbox.maps.extension.compose.style.layers.generated.IconPitchAlignmentValue
import com.mapbox.maps.extension.compose.style.layers.generated.IconRotationAlignmentValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineCapValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineJoinValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineLayer
import com.mapbox.maps.extension.compose.style.layers.generated.SymbolLayer
import com.mapbox.maps.extension.compose.style.sources.generated.VectorSourceState
import com.mapbox.maps.extension.compose.style.sources.generated.rememberVectorSourceState
import com.mapbox.maps.extension.style.expressions.generated.Expression
import hu.mostoha.mobile.kmp.huki.theme.HikingVectorStyle
import hu.mostoha.mobile.kmp.huki.theme.MapLighting
import hu.mostoha.mobile.kmp.huki.theme.OutdoorsColorTheme
import kotlinx.coroutines.awaitCancellation

private val trailWidth = widthExpression(HikingVectorStyle.TRAIL_WIDTH_STOPS)

/**
 * Hiking and MTB ways, horse-only ways show only their signs.
 */
private val casingWidth = widthExpression(HikingVectorStyle.CASING_WIDTH_STOPS)

private val hasLine = Expression.eq(Expression.get("line"), Expression.literal(true))
private val isMtb = Expression.eq(Expression.get("mtb"), Expression.literal(true))

private fun widthExpression(stops: List<Pair<Double, Double>>): Expression =
    Expression.interpolate(
        Expression.linear(),
        Expression.zoom(),
        *stops.flatMap { (zoom, width) -> listOf(Expression.literal(zoom), Expression.literal(width)) }.toTypedArray(),
    )

@Composable
@MapboxMapComposable
fun HikingVectorLayer(isDarkMap: Boolean, isDarkOutdoors: Boolean) {
    val source = rememberVectorSourceState(sourceId = HikingVectorStyle.SOURCE_ID) {
        url = StringValue(HikingVectorStyle.TILESET_URL)
        minZoom = LongValue(HikingVectorStyle.MIN_ZOOM)
        maxZoom = LongValue(HikingVectorStyle.MAX_ZOOM)
    }
    JelStackImagesEffect()
    val casingColor = if (isDarkMap) HikingVectorStyle.DARK_CASING_COLOR else HikingVectorStyle.CASING_COLOR
    TrailLineLayer(source, HikingVectorStyle.CASING_LAYER_ID, casingColor, casingWidth)
    TrailLineLayer(source, HikingVectorStyle.LINE_LAYER_ID, HikingVectorStyle.TRAIL_COLOR, trailWidth)
    MtbDashLayer(source)
    HikingVectorStyle.ICON_ZOOMS.forEach { zoom -> JelStackLayer(source, zoom, isDarkOutdoors) }
}

@Composable
@MapboxMapComposable
private fun TrailLineLayer(
    source: VectorSourceState,
    layerId: String,
    color: Long,
    width: Expression,
) {
    LineLayer(layerId = layerId, sourceState = source) {
        sourceLayer = StringValue(HikingVectorStyle.TRAILS_SOURCE_LAYER)
        filter = Filter(hasLine)
        lineColor = ColorValue(Expression.color(color.toInt()))
        lineColorUseTheme = StringValue(OutdoorsColorTheme.COLOR_USE_THEME_NONE)
        lineWidth = DoubleValue(width)
        lineEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
        lineCap = LineCapValue.ROUND
        lineJoin = LineJoinValue.ROUND
    }
}

@Composable
@MapboxMapComposable
private fun MtbDashLayer(source: VectorSourceState) {
    LineLayer(layerId = HikingVectorStyle.MTB_DASH_LAYER_ID, sourceState = source) {
        sourceLayer = StringValue(HikingVectorStyle.TRAILS_SOURCE_LAYER)
        filter = Filter(isMtb)
        lineColor = ColorValue(Expression.color(HikingVectorStyle.MTB_DASH_COLOR.toInt()))
        lineColorUseTheme = StringValue(OutdoorsColorTheme.COLOR_USE_THEME_NONE)
        lineWidth = DoubleValue(trailWidth)
        lineDasharray = DoubleListValue(HikingVectorStyle.MTB_DASH_LENGTH, HikingVectorStyle.MTB_DASH_LENGTH)
        lineEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
        lineCap = LineCapValue.BUTT
        lineJoin = LineJoinValue.ROUND
    }
}

@Composable
@MapboxMapComposable
private fun JelStackLayer(source: VectorSourceState, zoom: Long, isDarkOutdoors: Boolean) {
    SymbolLayer(layerId = HikingVectorStyle.ICONS_LAYER_ID_PREFIX + zoom, sourceState = source) {
        sourceLayer = StringValue(HikingVectorStyle.ICONS_SOURCE_LAYER)
        filter = Filter(Expression.eq(Expression.get("z"), Expression.literal(zoom)))
        minZoom = LongValue(if (zoom == HikingVectorStyle.ICON_FIRST_ZOOM) 0L else zoom)
        maxZoom = LongValue(
            if (zoom == HikingVectorStyle.ICON_LAST_ZOOM) HikingVectorStyle.ICON_LAST_ZOOM_MAX else zoom + 1,
        )
        iconImage = ImageValue(
            if (isDarkOutdoors) {
                Expression.concat(
                    Expression.literal(HikingVectorStyle.PRE_GRADED_JEL_STACK_IMAGE_PREFIX),
                    Expression.get("jel"),
                )
            } else {
                Expression.get("stack")
            },
        )
        symbolSortKey = DoubleValue(Expression.get("rank"))
        iconRotationAlignment = IconRotationAlignmentValue.VIEWPORT
        iconPitchAlignment = IconPitchAlignmentValue.VIEWPORT
        iconAllowOverlap = BooleanValue(false)
        iconPadding = DoubleValue(1.0)
        iconColorUseTheme = StringValue(OutdoorsColorTheme.COLOR_USE_THEME_NONE)
        iconEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
    }
}

/**
 * Draws a jel stack image the first time the style asks for it: there is one per jel combination in the data.
 */
@Composable
@MapboxMapComposable
private fun JelStackImagesEffect() {
    MapEffect(Unit) { mapView ->
        val mapboxMap = mapView.mapboxMap
        val imageMissing = mapboxMap.subscribeStyleImageMissing { event ->
            val request = HikingVectorStyle.jelStackRequest(event.imageId) ?: return@subscribeStyleImageMissing
            mapboxMap.addImage(event.imageId, drawJelStack(mapView.context, request.jels, request.preGraded), false)
        }
        try {
            awaitCancellation()
        } finally {
            imageMissing.cancel()
        }
    }
}
