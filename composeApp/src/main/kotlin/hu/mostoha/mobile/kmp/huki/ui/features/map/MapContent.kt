package hu.mostoha.mobile.kmp.huki.ui.features.map

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import co.touchlab.kermit.Logger
import com.mapbox.android.gestures.MoveGestureDetector
import com.mapbox.android.gestures.RotateGestureDetector
import com.mapbox.android.gestures.ShoveGestureDetector
import com.mapbox.android.gestures.StandardScaleGestureDetector
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.ImageHolder
import com.mapbox.maps.MapView
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.MapboxMapComposable
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.generated.PointAnnotation
import com.mapbox.maps.extension.compose.annotation.rememberIconImage
import com.mapbox.maps.extension.compose.ornaments.compass.MapCompassScope
import com.mapbox.maps.extension.compose.ornaments.scalebar.MapScaleBarScope
import com.mapbox.maps.extension.compose.rememberMapState
import com.mapbox.maps.extension.compose.style.BooleanValue
import com.mapbox.maps.extension.compose.style.sources.GeoJSONData
import com.mapbox.maps.extension.style.expressions.dsl.generated.literal
import com.mapbox.maps.plugin.DistanceUnits
import com.mapbox.maps.plugin.LocationPuck2D
import com.mapbox.maps.plugin.PuckBearing
import com.mapbox.maps.plugin.gestures.OnMapClickListener
import com.mapbox.maps.plugin.gestures.OnMapLongClickListener
import com.mapbox.maps.plugin.gestures.OnMoveListener
import com.mapbox.maps.plugin.gestures.OnRotateListener
import com.mapbox.maps.plugin.gestures.OnScaleListener
import com.mapbox.maps.plugin.gestures.OnShoveListener
import com.mapbox.maps.plugin.gestures.generated.GesturesSettings
import com.mapbox.maps.plugin.gestures.gestures
import com.mapbox.maps.plugin.locationcomponent.LocationComponentConstants.LOCATION_INDICATOR_LAYER
import com.mapbox.maps.plugin.locationcomponent.OnIndicatorPositionChangedListener
import com.mapbox.maps.plugin.locationcomponent.location
import com.mapbox.maps.plugin.viewport.data.ViewportStatusChangeReason
import com.mapbox.maps.plugin.viewport.viewport
import dev.icerock.moko.resources.ImageResource
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.main.GpxUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.HikingTrailsUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.LandscapesUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.MainUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.OktUiEvents
import hu.mostoha.mobile.kmp.huki.features.map.MapUiEffects
import hu.mostoha.mobile.kmp.huki.features.map.MapUiState
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.CameraTarget
import hu.mostoha.mobile.kmp.huki.model.domain.ContentPadding
import hu.mostoha.mobile.kmp.huki.model.domain.MapPoi
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaHighlight
import hu.mostoha.mobile.kmp.huki.model.mapper.MarkerIcons
import hu.mostoha.mobile.kmp.huki.model.mapper.WaypointMarkerOrder
import hu.mostoha.mobile.kmp.huki.model.mapper.followLocation
import hu.mostoha.mobile.kmp.huki.model.mapper.isFollow
import hu.mostoha.mobile.kmp.huki.model.mapper.moveCamera
import hu.mostoha.mobile.kmp.huki.model.mapper.releaseFinishedFollowTransition
import hu.mostoha.mobile.kmp.huki.model.mapper.resetBearing
import hu.mostoha.mobile.kmp.huki.model.mapper.toCameraOptions
import hu.mostoha.mobile.kmp.huki.model.mapper.toCameraPosition
import hu.mostoha.mobile.kmp.huki.model.mapper.toLineString
import hu.mostoha.mobile.kmp.huki.model.mapper.toLocation
import hu.mostoha.mobile.kmp.huki.model.mapper.toPoint
import hu.mostoha.mobile.kmp.huki.model.mapper.toSlopeFeatures
import hu.mostoha.mobile.kmp.huki.model.mapper.toSymbolScaleBehavior
import hu.mostoha.mobile.kmp.huki.model.mapper.zoom
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.LocalIsDarkTheme
import hu.mostoha.mobile.kmp.huki.theme.LocalThemedContext
import hu.mostoha.mobile.kmp.huki.theme.MapInkTheme
import hu.mostoha.mobile.kmp.huki.theme.MapLighting
import hu.mostoha.mobile.kmp.huki.theme.SharedDimens.MY_LOCATION_PUCK_SCALE
import hu.mostoha.mobile.kmp.huki.theme.SlopeColorScale
import hu.mostoha.mobile.kmp.huki.util.FeatureFlags
import hu.mostoha.mobile.kmp.huki.util.MapConstants
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoPainter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds

private const val SCALE_BAR_RATIO_PORTRAIT = 0.5f
private const val ROUTE_PLANNER_SETTLE_FRAMES = 2

/**
 * A sheet that resizes by less than this keeps the camera, as such a shift does not change what the route shows.
 */
private val RoutePlannerInsetTolerance = 12.dp
private const val SCALE_BAR_RATIO_LANDSCAPE = 0.25f
private val ALTITUDE_TOP_PADDING = 32.dp
private val DEBUG_ZOOM_TOP_PADDING = 52.dp

/**
 * Landscape moves the compass off the zoom buttons, below the scale bar and the altitude.
 */
private val COMPASS_LANDSCAPE_TOP_PADDING = 52.dp
private const val DIRECTION_LAYER_SUFFIX = "_direction"
private const val SLOPE_LAYER_SUFFIX = "_slope"

/**
 * The sheet opens after the previous one slides out: over a second on the GPX sheet.
 */
private val SHEET_MEASURE_TIMEOUT = 3.seconds
@Composable
fun MapContent(
    mapUiState: MapUiState,
    mapUiEffects: Flow<MapUiEffects>,
    onEvent: (MainUiEvents) -> Unit,
    modifier: Modifier = Modifier,
    routePlannerBottomInset: Dp? = null,
    listSheetHeight: Dp? = null,
    offlineDownloadSheetHeight: Dp? = null,
    sidePanelInset: Dp = 0.dp,
    altitude: Int? = null,
    offlineAreaHighlight: OfflineAreaHighlight? = null,
    zoomOutRequests: MapZoomOutRequests? = null,
) {
    val density = LocalDensity.current
    val isLandscape by rememberUpdatedState(
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE,
    )
    val insetPadding = WindowInsets.safeDrawing.asPaddingValues()
    val isDarkMode = LocalIsDarkTheme.current
    val isDarkMap = mapUiState.baseLayer.isDarkMap(isDarkMode)
    val mapViewportState = rememberMapViewportState {
        setCameraOptions(MapConstants.HUNGARY_CAMERA_POSITION.toCameraOptions())
    }
    val mapState = rememberMapState()
    val styleLoaded = remember { CompletableDeferred<Unit>() }
    var isCameraPanelVisible by remember { mutableStateOf(false) }
    var lastRoutePlannerCamera by remember { mutableStateOf<MapUiEffects.UpdateCamera?>(null) }
    val routePlannerFit = remember { RoutePlannerFit() }
    val currentRoutePlannerInset by rememberUpdatedState(routePlannerBottomInset)
    val isRoutePlanPending by rememberUpdatedState(mapUiState.isRoutePlanPending)
    val currentListSheetHeight by rememberUpdatedState(listSheetHeight)
    val currentOfflineDownloadSheetHeight by rememberUpdatedState(offlineDownloadSheetHeight)
    val currentSidePanelInset by rememberUpdatedState(sidePanelInset)

    LaunchedEffect(mapUiState.rotationEnabled) {
        mapState.gesturesSettings = GesturesSettings { rotateEnabled = mapUiState.rotationEnabled }
    }

    LaunchedEffect(mapViewportState) {
        snapshotFlow { mapViewportState.cameraState }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { onEvent(MainUiEvents.MapCameraChanged(it.toCameraPosition())) }
    }

    ZoomOutRequestsEffect(zoomOutRequests, mapViewportState)

    LaunchedEffect(mapUiEffects) {
        styleLoaded.await()
        mapUiEffects.collect { effect ->
            Logger.d { "Map: Camera effect ${effect.toLogString()}, planner inset=$currentRoutePlannerInset" }
            if (effect is MapUiEffects.UpdateCamera && effect.contentPadding == ContentPadding.MAP_ROUTE_PLANNER) {
                lastRoutePlannerCamera = effect
                // The planner camera waits for its sheet to settle, see RefitOnRoutePlannerResize
                if (currentRoutePlannerInset != null) return@collect
            }
            val sheetHeight = cameraSheetHeight(effect, { currentOfflineDownloadSheetHeight }, currentListSheetHeight)
            mapViewportState.handleMapEffect(
                effect,
                density,
                isLandscape,
                currentRoutePlannerInset,
                sheetHeight,
                currentSidePanelInset,
            )
        }
    }

    LaunchedEffect(mapUiState.routePlan) {
        if (mapUiState.routePlan == null) {
            lastRoutePlannerCamera = null
        }
    }

    RefitOnRoutePlannerResize(
        fit = routePlannerFit,
        routePlannerInset = { currentRoutePlannerInset },
        routePlannerCamera = { lastRoutePlannerCamera },
        isRoutePlanPending = { isRoutePlanPending },
        mapViewportState = mapViewportState,
        isLandscape = { isLandscape },
    )

    Box(modifier = modifier.fillMaxSize()) {
        MapboxMap(
            modifier = Modifier
                .testTag(TestTags.MAP_MAPBOX)
                .fillMaxSize(),
            style = {
                MapBaseStyle(
                    baseLayer = mapUiState.baseLayer,
                    isDarkMode = isDarkMode,
                    overlays = mapUiState.visibleOverlays,
                    tileScale = mapUiState.tileScale,
                    hikingLayerSettings = mapUiState.hikingLayerSettings,
                    hikingTrails = HikingTrailsLayerState(
                        highlightedRouteIds = mapUiState.highlightedTrailRouteIds,
                        onTrailClick = { routesJson -> onHikingTrailClick(routesJson, mapUiState, onEvent) },
                    ),
                    onPoiClick = { poi -> onPoiClick(poi, mapUiState, onEvent) },
                    offlineOverlayTileUrls = mapUiState.offlineOverlayTileUrls,
                    offlineBaseMapTileUrl = mapUiState.offlineBaseMapTileUrl,
                )
            },
            mapViewportState = mapViewportState,
            mapState = mapState,
            onMapClickListener = OnMapClickListener {
                onEvent(MainUiEvents.MapClicked)
                dismissInfoWindows(mapUiState, onEvent)
            },
            onMapLongClickListener = OnMapLongClickListener { point ->
                onEvent(MainUiEvents.MapLongClicked(point.toLocation()))
                true
            },
            scaleBar = {
                HuKiScaleBar(isLandscape = isLandscape, contentPadding = insetPadding)
            },
            compass = {
                HuKiCompass(
                    isLandscape = isLandscape,
                    contentPadding = insetPadding,
                    cameraBearing = mapViewportState::compassBearing,
                    onClick = { onEvent(MainUiEvents.CompassClicked) },
                )
            },
            attribution = {
                Attribution(
                    modifier = Modifier.padding(
                        top = Dimens.Medium,
                        end = Dimens.Small,
                    ),
                    alignment = Alignment.TopEnd,
                    contentPadding = insetPadding,
                )
            },
            logo = {
                Logo(
                    modifier = Modifier.padding(
                        top = Dimens.Medium,
                        end = Dimens.Huge,
                    ),
                    alignment = Alignment.TopEnd,
                    contentPadding = insetPadding,
                )
            },
        ) {
            MapInkTheme(isDarkMap = isDarkMap) {
                val primaryColor = mokoColor(SharedRes.colors.primary)
                val mapStrokeColor = mokoColor(SharedRes.colors.mapStroke)
                val accuracyRingColor = mokoColor(SharedRes.colors.accuracyRing)
                val mapContext = LocalThemedContext.current ?: LocalContext.current

                MapEffect(Unit) { mapView ->
                    mapView.mapboxMap.subscribeStyleLoaded { styleLoaded.complete(Unit) }
                    if (mapView.mapboxMap.isStyleLoaded()) styleLoaded.complete(Unit)
                    mapView.location.updateSettings {
                        enabled = true
                        puckBearingEnabled = true
                        puckBearing = PuckBearing.HEADING
                        showAccuracyRing = true
                    }
                    val positionListener = object : OnIndicatorPositionChangedListener {
                        override fun onIndicatorPositionChanged(point: Point) {
                            onEvent(MainUiEvents.MyLocationReceived)
                            mapView.location.removeOnIndicatorPositionChangedListener(this)
                        }
                    }
                    mapView.location.addOnIndicatorPositionChangedListener(positionListener)
                    mapView.addUserMoveListener { onEvent(MainUiEvents.MapMovedByUser) }
                    mapView.viewport.addStatusObserver { from, to, reason ->
                        Logger.d { "Mapbox: Viewport status: from=$from, to=$to, reason=$reason" }
                        // Programmatic idles (camera effects, map disposal) are not the user leaving follow mode
                        if (reason == ViewportStatusChangeReason.USER_INTERACTION && from.isFollow()) {
                            onEvent(MainUiEvents.FollowingDisabled)
                        }
                        mapView.viewport.releaseFinishedFollowTransition(to, reason)
                    }
                    onEvent(MainUiEvents.MapCreated)
                }
                MapEffect(mapUiState.labelScale) { mapView ->
                    mapView.mapboxMap.symbolScaleBehavior = mapUiState.labelScale.toSymbolScaleBehavior()
                }
                MapEffect(isDarkMap) { mapView ->
                    mapView.location.updateSettings {
                        locationPuck = LocationPuck2D(
                            topImage = mapContext.toImageHolder(SharedRes.images.ic_my_location_top_image),
                            bearingImage = mapContext.toImageHolder(SharedRes.images.ic_my_location_bearing),
                            shadowImage = mapContext.toImageHolder(SharedRes.images.ic_my_location_shadow),
                            scaleExpression = literal(MY_LOCATION_PUCK_SCALE).toJson(),
                        )
                        this.accuracyRingColor = accuracyRingColor.toArgb()
                        // A transparent border hides the whole accuracy ring in Mapbox, so the fill color masks it
                        this.accuracyRingBorderColor = accuracyRingColor.toArgb()
                    }
                }
                BaseLabelsVisibilityEffect(isHidden = mapUiState.isBaseLabelsHidden)
                OutdoorsDarkStyleEffect(isActive = isDarkMode && mapUiState.baseLayer == BaseLayer.OUTDOORS)
                mapUiState.landscapes?.let { landscapes ->
                    LandscapesLayer(landscapes = landscapes, onEvent = onEvent)
                }
                offlineAreaHighlight?.let { OfflineAreaHighlightLayer(highlight = it) }
                mapUiState.okt?.let { okt ->
                    OktLayer(okt = okt, onEvent = onEvent)
                }
                if (mapUiState.gpxLayerVisible) {
                    GpxLayer(
                        mapUiState = mapUiState,
                        onEvent = onEvent,
                        routeColor = primaryColor,
                        routeStrokeColor = mapStrokeColor,
                        isDarkMap = isDarkMap,
                    )
                }
                if (mapUiState.routePlan != null || mapUiState.routePlanMarkers.isNotEmpty()) {
                    RoutePlanLayer(
                        routePlan = mapUiState.routePlan,
                        markers = mapUiState.routePlanMarkers,
                        selectedMarker = mapUiState.selectedRoutePlanMarker,
                        isRoutePlanLoading = mapUiState.isRoutePlanLoading,
                        routeColor = primaryColor,
                        routeStrokeColor = mapStrokeColor,
                        onMarkerDropped = { from, to -> onEvent(MainUiEvents.RoutePlanMarkerDragged(from, to)) },
                        onMarkerClick = { onEvent(MainUiEvents.RoutePlanMarkerClicked(it)) },
                    )
                }
                PlaceMarkersLayer(mapUiState = mapUiState, onEvent = onEvent)
            }
        }
        MapAltitude(
            altitude = altitude,
            isDarkMap = isDarkMap,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(insetPadding)
                .padding(start = Dimens.Large, top = ALTITUDE_TOP_PADDING),
        )
        MapDebugZoomLevel(
            enabled = FeatureFlags.DEBUG_ZOOM_LEVEL_ENABLED,
            zoom = { mapViewportState.cameraState?.zoom ?: 0.0 },
            isDarkMap = isDarkMap,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(insetPadding)
                .padding(start = Dimens.Large, top = DEBUG_ZOOM_TOP_PADDING),
        )
        MapCameraDebugPanel(
            enabled = FeatureFlags.DEBUG_CAMERA_PANEL_ENABLED,
            visible = isCameraPanelVisible,
            cameraState = if (isCameraPanelVisible) mapViewportState.cameraState else null,
            onMoveCamera = { position -> mapViewportState.setCameraOptions(position.toCameraOptions()) },
            onOpen = { isCameraPanelVisible = true },
            onClose = { isCameraPanelVisible = false },
        )
    }
}

/**
 * The trail takes the tap from the map, which would close an open info window first.
 */
private fun onHikingTrailClick(routesJson: String, mapUiState: MapUiState, onEvent: (MainUiEvents) -> Unit) {
    if (!dismissInfoWindows(mapUiState, onEvent)) onEvent(HikingTrailsUiEvents.HikingTrailClicked(routesJson))
}

private fun onPoiClick(poi: MapPoi, mapUiState: MapUiState, onEvent: (MainUiEvents) -> Unit): Boolean {
    if (!dismissInfoWindows(mapUiState, onEvent)) onEvent(MainUiEvents.MapPoiClicked(poi))
    return true
}

/**
 * The planner sheet inset and camera request the route planner camera was last fitted to.
 */
private class RoutePlannerFit {
    var inset: Dp? = null
    var camera: MapUiEffects.UpdateCamera? = null
}

private fun Dp?.isCloseTo(other: Dp): Boolean =
    this != null && abs(value - other.value) < RoutePlannerInsetTolerance.value

@Composable
private fun ZoomOutRequestsEffect(zoomOutRequests: MapZoomOutRequests?, mapViewportState: MapViewportState) {
    LaunchedEffect(zoomOutRequests) {
        zoomOutRequests?.collect { levels ->
            val zoom = mapViewportState.cameraState?.zoom ?: return@collect
            mapViewportState.setCameraOptions(CameraOptions.Builder().zoom(zoom - levels).build())
        }
    }
}

@Composable
private fun RefitOnRoutePlannerResize(
    fit: RoutePlannerFit,
    routePlannerInset: () -> Dp?,
    routePlannerCamera: () -> MapUiEffects.UpdateCamera?,
    isRoutePlanPending: () -> Boolean,
    mapViewportState: MapViewportState,
    isLandscape: () -> Boolean,
) {
    val density = LocalDensity.current
    LaunchedEffect(mapViewportState) {
        // One action can change the inset in steps a frame apart, e.g. the sheet minimizes and then its hint
        // shows, so the camera moves once the inset holds for a couple of frames, and once after an animation
        // Changed stops are one action with the plan they wait for, so the camera holds until that plan frames it
        snapshotFlow { Triple(routePlannerInset(), routePlannerCamera(), isRoutePlanPending()) }
            .collectLatest { (inset, camera, isPending) ->
                repeat(ROUTE_PLANNER_SETTLE_FRAMES) { withFrameNanos { } }
                if (inset == null || camera == null || isPending) return@collectLatest
                if (camera === fit.camera && fit.inset.isCloseTo(inset)) return@collectLatest
                fit.inset = inset
                fit.camera = camera
                Logger.d { "Map: Route planner camera fit, inset=$inset" }
                mapViewportState.moveCamera(density, camera, isLandscape(), inset)
            }
    }
}

private fun MapUiEffects.toLogString(): String =
    when (this) {
        is MapUiEffects.UpdateCamera -> {
            val target = when (val cameraTarget = target) {
                is CameraTarget.Bounds -> "Bounds(${cameraTarget.locations.size} points)"
                is CameraTarget.Center -> "Center(zoom=${cameraTarget.zoom})"
            }
            "UpdateCamera($target, padding=$contentPadding, animated=$animated, durationMs=$durationMs)"
        }
        else -> toString()
    }

private fun dismissInfoWindows(mapUiState: MapUiState, onEvent: (MainUiEvents) -> Unit): Boolean =
    when {
        mapUiState.distanceInfoWindows.isNotEmpty() -> {
            onEvent(GpxUiEvents.DistanceInfoWindowDismissed)
            true
        }
        mapUiState.okt?.infoWindow != null -> {
            onEvent(OktUiEvents.OktInfoWindowDismissed)
            true
        }
        mapUiState.landscapes?.selectedDestinationId != null -> {
            onEvent(LandscapesUiEvents.LandscapesInfoWindowDismissed)
            true
        }
        else -> false
    }

private fun MapView.addUserMoveListener(onMoved: () -> Unit) {
    gestures.addOnMoveListener(
        object : OnMoveListener {
            override fun onMoveBegin(detector: MoveGestureDetector) = onMoved()

            override fun onMove(detector: MoveGestureDetector): Boolean = false

            override fun onMoveEnd(detector: MoveGestureDetector) = Unit
        },
    )
    gestures.addOnScaleListener(
        object : OnScaleListener {
            override fun onScaleBegin(detector: StandardScaleGestureDetector) = onMoved()

            override fun onScale(detector: StandardScaleGestureDetector) = Unit

            override fun onScaleEnd(detector: StandardScaleGestureDetector) = Unit
        },
    )
    gestures.addOnRotateListener(
        object : OnRotateListener {
            override fun onRotateBegin(detector: RotateGestureDetector) = onMoved()

            override fun onRotate(detector: RotateGestureDetector) = Unit

            override fun onRotateEnd(detector: RotateGestureDetector) = Unit
        },
    )
    gestures.addOnShoveListener(
        object : OnShoveListener {
            override fun onShoveBegin(detector: ShoveGestureDetector) = onMoved()

            override fun onShove(detector: ShoveGestureDetector) = Unit

            override fun onShoveEnd(detector: ShoveGestureDetector) = Unit
        },
    )
}

/**
 * The sheet height the camera leaves room for. The offline download and drawing cameras wait until their sheet is
 * measured: one move, not one under a guessed height and then a correction.
 */
private suspend fun cameraSheetHeight(
    effect: MapUiEffects,
    offlineDownloadSheetHeight: () -> Dp?,
    listSheetHeight: Dp?,
): Dp? {
    val waitsForSheet = effect is MapUiEffects.UpdateCamera &&
        (
            effect.contentPadding == ContentPadding.MAP_OFFLINE_DOWNLOAD ||
                effect.contentPadding == ContentPadding.MAP_OFFLINE_AREA_DRAW
            )
    if (!waitsForSheet) {
        return listSheetHeight
    }
    return withTimeoutOrNull(SHEET_MEASURE_TIMEOUT) {
        snapshotFlow(offlineDownloadSheetHeight).first { it != null }
    }
}

private fun MapViewportState.handleMapEffect(
    effect: MapUiEffects,
    density: Density,
    isLandscape: Boolean,
    routePlannerBottomInset: Dp?,
    listSheetHeight: Dp?,
    sidePanelInset: Dp,
) {
    when (effect) {
        is MapUiEffects.UpdateCamera -> moveCamera(
            density,
            effect,
            isLandscape,
            routePlannerBottomInset,
            listSheetHeight,
            sidePanelInset,
        )
        is MapUiEffects.ShowMyLocation -> followLocation(effect)
        is MapUiEffects.Zoom -> zoom(effect.zoomIn)
        is MapUiEffects.ResetBearing -> resetBearing()
    }
}

@Composable
@MapboxMapComposable
private fun GpxLayer(
    mapUiState: MapUiState,
    onEvent: (MainUiEvents) -> Unit,
    routeColor: Color,
    routeStrokeColor: Color,
    isDarkMap: Boolean,
) {
    val gpxDetails = mapUiState.gpxDetails ?: return
    if (mapUiState.gpxRouteVisible) {
        val geoJsonSource = rememberGeoJsonSource {
            lineMetrics = BooleanValue(true)
        }
        LaunchedEffect(key1 = gpxDetails.layerId) {
            geoJsonSource.data = GeoJSONData(gpxDetails.locations.toLineString())
        }
        if (mapUiState.gpxSlopeColorsVisible && gpxDetails.hasSlopeSegments) {
            val slopeSourceId = "${gpxDetails.layerId}$SLOPE_LAYER_SUFFIX"
            val slopeSource = rememberGeoJsonSource()
            val flatColor = routeColor.toArgb()
            LaunchedEffect(gpxDetails.layerId, flatColor) {
                slopeSource.data = GeoJSONData(gpxDetails.slopeSegments.toSlopeFeatures(SlopeColorScale(flatColor)))
            }
            SlopeRouteLineLayer(
                routeSourceState = geoJsonSource,
                slopeSourceState = slopeSource,
                layerId = slopeSourceId,
                casingColor = mokoColor(SharedRes.colors.markerStroke),
            )
        } else {
            RouteLineLayer(
                sourceState = geoJsonSource,
                layerId = gpxDetails.layerId,
                routeColor = routeColor,
                routeStrokeColor = routeStrokeColor,
            )
        }
        RouteDirectionLayer(
            sourceState = geoJsonSource,
            layerId = "${gpxDetails.layerId}$DIRECTION_LAYER_SUFFIX",
            arrowColor = routeStrokeColor,
            arrowHaloColor = mokoColor(SharedRes.colors.mapStrokeContrast),
        )
    }
    WaypointMarkerOrder.sort(gpxDetails.waypoints).forEach { waypoint ->
        val jelSymbol = MarkerIcons.waypointJelSymbol(waypoint.type, gpxDetails.jelSymbol)
        val waypointIconImage = if (jelSymbol != null) {
            rememberJelMarkerIconImage(MarkerIcons.jelMarkerFrame(isDarkMap, mapUiState.baseLayer), jelSymbol)
        } else {
            val symbol = MarkerIcons.waypointSymbol(waypoint.type, isDarkMap, mapUiState.baseLayer)
            rememberIconImage(key = symbol to isDarkMap, painter = mokoPainter(symbol))
        }
        PointAnnotation(waypoint.location.toPoint()) {
            interactionsState.onClicked {
                onEvent(GpxUiEvents.GpxWaypointClicked(waypoint))
                true
            }
            iconImage = waypointIconImage
            iconSize = waypoint.type.markerScale
            iconEmissiveStrength = MapLighting.OVERLAY_EMISSIVE_STRENGTH
        }
    }
    // Every PointAnnotation adds its layer on top of the style, so the markers would bury the location puck
    MapEffect(gpxDetails.layerId, gpxDetails.waypoints) { mapView ->
        mapView.mapboxMap.moveStyleLayer(LOCATION_INDICATOR_LAYER, null)
    }
    mapUiState.distanceInfoWindows.forEach { distanceInfoWindowData ->
        key(distanceInfoWindowData.id) {
            DistanceInfoWindowAnnotation(
                info = distanceInfoWindowData,
                gpxDetails = gpxDetails,
                onEvent = onEvent,
            )
        }
    }
}

/**
 * Mapbox decodes drawable ids with the MapView's context, which ignores the in-app dark theme.
 */
private fun Context.toImageHolder(image: ImageResource): ImageHolder =
    ImageHolder.from(requireNotNull(ContextCompat.getDrawable(this, image.drawableResId)).toBitmap())

@Composable
private fun MapCompassScope.HuKiCompass(
    isLandscape: Boolean,
    contentPadding: PaddingValues,
    cameraBearing: () -> Float,
    onClick: () -> Unit,
) {
    Compass(
        modifier = if (isLandscape) {
            Modifier.padding(top = COMPASS_LANDSCAPE_TOP_PADDING, start = Dimens.MediumLarge)
        } else {
            Modifier.padding(top = 44.dp, end = Dimens.ExtraLarge)
        },
        alignment = if (isLandscape) Alignment.TopStart else Alignment.TopEnd,
        contentPadding = contentPadding,
        resetToNorthUponClick = false,
    ) {
        MapCompass(cameraBearing = cameraBearing, onClick = onClick)
    }
}

private fun MapViewportState.compassBearing(): Float = cameraState?.bearing?.toFloat() ?: 0f

@Preview
@Composable
private fun MapContentPreview() {
    MapContent(
        mapUiState = MapUiState(),
        mapUiEffects = emptyFlow(),
        onEvent = {},
    )
}

@Composable
private fun MapScaleBarScope.HuKiScaleBar(isLandscape: Boolean, contentPadding: PaddingValues) {
    ScaleBar(
        modifier = Modifier
            .testTag(TestTags.MAIN_SCALE_BAR)
            .padding(horizontal = Dimens.Large),
        contentPadding = contentPadding,
        height = 3.dp,
        borderWidth = 1.dp,
        textSize = 10.sp,
        distanceUnits = DistanceUnits.METRIC,
        ratio = if (isLandscape) SCALE_BAR_RATIO_LANDSCAPE else SCALE_BAR_RATIO_PORTRAIT,
    )
}
