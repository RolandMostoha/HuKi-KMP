package hu.mostoha.mobile.kmp.huki.ui.features.map

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.mapbox.bindgen.DataRef
import com.mapbox.maps.Image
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
import com.mapbox.maps.extension.compose.style.layers.LayerInteractionsState
import com.mapbox.maps.extension.compose.style.layers.generated.IconPitchAlignmentValue
import com.mapbox.maps.extension.compose.style.layers.generated.IconRotationAlignmentValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineCapValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineJoinValue
import com.mapbox.maps.extension.compose.style.layers.generated.LineLayer
import com.mapbox.maps.extension.compose.style.layers.generated.SymbolLayer
import com.mapbox.maps.extension.compose.style.sources.generated.VectorSourceState
import com.mapbox.maps.extension.compose.style.sources.generated.rememberVectorSourceState
import com.mapbox.maps.extension.style.expressions.generated.Expression
import hu.mostoha.mobile.kmp.huki.model.domain.HikingLayerSettings
import hu.mostoha.mobile.kmp.huki.theme.HikingVectorStyle
import hu.mostoha.mobile.kmp.huki.theme.MapLighting
import hu.mostoha.mobile.kmp.huki.theme.OutdoorsColorTheme
import kotlinx.coroutines.awaitCancellation

/**
 * Hiking and MTB ways, horse-only ways show only their signs.
 */
private val hasLine = Expression.eq(Expression.get("line"), Expression.literal(true))
private val isHiking = Expression.eq(Expression.get("hiking"), Expression.literal(true))
private val isMtb = Expression.eq(Expression.get("mtb"), Expression.literal(true))
private val isMtbOnly = Expression.all(isMtb, Expression.not(isHiking))

/**
 * A `k;kmtb` list holds only MTB jels when their lengths, each with a separator, add up to the whole list.
 */
private val hasOnlyMtbJels = Expression.eq(
    Expression.sum(
        *HikingVectorStyle.MTB_JELS.map { jel ->
            Expression.switchCase(
                Expression.inExpression(Expression.literal(jel), Expression.get("jel")),
                Expression.literal(jel.length + 1L),
                Expression.literal(0L),
            )
        }.toTypedArray(),
    ),
    Expression.sum(Expression.length(Expression.get("jel")), Expression.literal(1L)),
)

private fun widthExpression(stops: List<Pair<Double, Double>>, factor: Float): Expression =
    Expression.interpolate(
        Expression.linear(),
        Expression.zoom(),
        *HikingVectorStyle.scaledStops(stops, factor)
            .flatMap { (zoom, width) -> listOf(Expression.literal(zoom), Expression.literal(width)) }
            .toTypedArray(),
    )

private val jelLineColor: Expression =
    Expression.match(
        Expression.get(HikingVectorStyle.COLOR_PROPERTY),
        *HikingVectorStyle.JEL_LINE_COLORS
            .flatMap { (name, color) -> listOf(Expression.literal(name), Expression.color(color.toInt())) }
            .toTypedArray(),
        Expression.color(HikingVectorStyle.TRAIL_COLOR.toInt()),
    )

/**
 * Tap handling and highlight of the hiking layer's routes.
 */
data class HikingTrailsLayerState(
    val highlightedRouteIds: List<Long> = emptyList(),
    val onTrailClick: (routesJson: String) -> Unit = {},
)

@Composable
@MapboxMapComposable
fun HikingVectorLayer(
    settings: HikingLayerSettings,
    isDarkMap: Boolean,
    isDarkOutdoors: Boolean,
    trails: HikingTrailsLayerState,
) {
    val source = rememberVectorSourceState(sourceId = HikingVectorStyle.SOURCE_ID) {
        url = StringValue(HikingVectorStyle.TILESET_URL)
        minZoom = LongValue(HikingVectorStyle.MIN_ZOOM)
        maxZoom = LongValue(HikingVectorStyle.MAX_ZOOM)
    }
    JelStackImagesEffect()
    val trailWidth = remember(settings.lineWidthFactor) {
        widthExpression(HikingVectorStyle.TRAIL_WIDTH_STOPS, settings.lineWidthFactor)
    }
    val casingWidth = remember(settings.lineWidthFactor) {
        widthExpression(HikingVectorStyle.CASING_WIDTH_STOPS, settings.lineWidthFactor)
    }
    val casingColor = if (isDarkMap) HikingVectorStyle.DARK_CASING_COLOR else HikingVectorStyle.CASING_COLOR
    val lineColor = if (settings.colorByJel) jelLineColor else Expression.color(HikingVectorStyle.TRAIL_COLOR.toInt())
    TrailHighlightLayer(source, trails.highlightedRouteIds, settings)
    val lineFilter = if (settings.showMtbRoutes) hasLine else isHiking
    TrailLineLayer(
        source = source,
        layerId = HikingVectorStyle.CASING_LAYER_ID,
        lineFilter = lineFilter,
        color = Expression.color(casingColor.toInt()),
        width = casingWidth,
    )
    TrailLineLayer(source, HikingVectorStyle.LINE_LAYER_ID, lineFilter, lineColor, trailWidth)
    if (settings.showMtbRoutes) {
        MtbDashLayer(source, trailWidth)
    }
    HikingVectorStyle.ICON_ZOOMS.forEach { zoom ->
        JelStackLayer(source, zoom, settings, isDarkOutdoors)
    }
    TrailHitLayer(source, settings.showMtbRoutes, trails.onTrailClick)
}

@Composable
@MapboxMapComposable
private fun TrailHighlightLayer(source: VectorSourceState, routeIds: List<Long>, settings: HikingLayerSettings) {
    val width = remember(settings.lineWidthFactor) {
        widthExpression(HikingVectorStyle.HIGHLIGHT_WIDTH_STOPS, settings.lineWidthFactor)
    }
    val filter = remember(routeIds, settings.showMtbRoutes) {
        // An empty `any` matches nothing, so no route is highlighted
        val isHighlighted = Expression.any(
            *routeIds.map { routeId ->
                Expression.inExpression(
                    Expression.literal(HikingVectorStyle.routeIdToken(routeId)),
                    Expression.get(HikingVectorStyle.ROUTE_IDS_PROPERTY),
                )
            }.toTypedArray(),
        )
        val hasRouteIds = Expression.has(HikingVectorStyle.ROUTE_IDS_PROPERTY)
        if (settings.showMtbRoutes) {
            Expression.all(hasRouteIds, isHighlighted)
        } else {
            Expression.all(hasRouteIds, Expression.not(isMtbOnly), isHighlighted)
        }
    }
    LineLayer(layerId = HikingVectorStyle.HIGHLIGHT_LAYER_ID, sourceState = source) {
        sourceLayer = StringValue(HikingVectorStyle.TRAILS_SOURCE_LAYER)
        this.filter = Filter(filter)
        lineColor = ColorValue(Expression.color(HikingVectorStyle.HIGHLIGHT_COLOR.toInt()))
        lineColorUseTheme = StringValue(OutdoorsColorTheme.COLOR_USE_THEME_NONE)
        lineWidth = DoubleValue(width)
        lineEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
        lineCap = LineCapValue.ROUND
        lineJoin = LineJoinValue.ROUND
    }
}

@Composable
@MapboxMapComposable
private fun TrailHitLayer(source: VectorSourceState, showMtbRoutes: Boolean, onTrailClick: (String) -> Unit) {
    val currentOnTrailClick by rememberUpdatedState(onTrailClick)
    val interactionsState = remember {
        LayerInteractionsState().onClicked { feature, _ ->
            val routesJson = feature.properties.optString(HikingVectorStyle.ROUTES_PROPERTY)
            if (routesJson.isNotEmpty()) currentOnTrailClick(routesJson)
            routesJson.isNotEmpty()
        }
    }
    LineLayer(layerId = HikingVectorStyle.HIT_LAYER_ID, sourceState = source) {
        sourceLayer = StringValue(HikingVectorStyle.TRAILS_SOURCE_LAYER)
        val hasRoutes = Expression.has(HikingVectorStyle.ROUTES_PROPERTY)
        filter = Filter(if (showMtbRoutes) hasRoutes else Expression.all(hasRoutes, Expression.not(isMtbOnly)))
        lineColor = ColorValue(Expression.color(HikingVectorStyle.CASING_COLOR.toInt()))
        lineOpacity = DoubleValue(HikingVectorStyle.HIT_OPACITY)
        lineWidth = DoubleValue(HikingVectorStyle.HIT_WIDTH)
        this.interactionsState = interactionsState
    }
}

@Composable
@MapboxMapComposable
private fun TrailLineLayer(
    source: VectorSourceState,
    layerId: String,
    lineFilter: Expression,
    color: Expression,
    width: Expression,
) {
    LineLayer(layerId = layerId, sourceState = source) {
        sourceLayer = StringValue(HikingVectorStyle.TRAILS_SOURCE_LAYER)
        filter = Filter(lineFilter)
        lineColor = ColorValue(color)
        lineColorUseTheme = StringValue(OutdoorsColorTheme.COLOR_USE_THEME_NONE)
        lineWidth = DoubleValue(width)
        lineEmissiveStrength = DoubleValue(MapLighting.OVERLAY_EMISSIVE_STRENGTH)
        lineCap = LineCapValue.ROUND
        lineJoin = LineJoinValue.ROUND
    }
}

@Composable
@MapboxMapComposable
private fun MtbDashLayer(source: VectorSourceState, trailWidth: Expression) {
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
private fun JelStackLayer(
    source: VectorSourceState,
    zoom: Long,
    settings: HikingLayerSettings,
    isDarkOutdoors: Boolean,
) {
    SymbolLayer(layerId = HikingVectorStyle.ICONS_LAYER_ID_PREFIX + zoom, sourceState = source) {
        sourceLayer = StringValue(HikingVectorStyle.ICONS_SOURCE_LAYER)
        val isZoom = Expression.eq(Expression.get("z"), Expression.literal(zoom))
        filter = Filter(if (settings.showMtbRoutes) isZoom else Expression.all(isZoom, Expression.not(hasOnlyMtbJels)))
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
        iconSize = DoubleValue(settings.signScaleFactor.toDouble())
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
            val pixelRatio =
                mapView.context.resources.displayMetrics.density * HikingVectorStyle.JEL_STACK_IMAGE_OVERSAMPLE
            val bitmap = drawJelStack(mapView.context, request.jels, request.preGraded, pixelRatio)
            mapboxMap.addStyleImage(
                event.imageId,
                pixelRatio,
                bitmap.toMapboxImage(),
                false,
                emptyList(),
                emptyList(),
                null,
            )
        }
        try {
            awaitCancellation()
        } finally {
            imageMissing.cancel()
        }
    }
}

private fun Bitmap.toMapboxImage(): Image {
    val data = DataRef.allocateNative(byteCount)
    copyPixelsToBuffer(data.buffer)
    return Image(width, height, data)
}
