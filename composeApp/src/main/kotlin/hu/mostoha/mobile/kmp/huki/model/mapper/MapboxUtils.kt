package hu.mostoha.mobile.kmp.huki.model.mapper

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mapbox.maps.plugin.animation.MapAnimationOwnerRegistry
import com.mapbox.maps.plugin.viewport.ViewportPlugin
import com.mapbox.maps.plugin.viewport.ViewportStatus
import com.mapbox.maps.plugin.viewport.data.DefaultViewportTransitionOptions
import com.mapbox.maps.plugin.viewport.data.FollowPuckViewportStateBearing
import com.mapbox.maps.plugin.viewport.data.FollowPuckViewportStateOptions
import com.mapbox.maps.plugin.viewport.data.OverviewViewportStateOptions
import com.mapbox.maps.plugin.viewport.data.ViewportStatusChangeReason
import com.mapbox.maps.plugin.viewport.state.FollowPuckViewportState
import com.mapbox.maps.plugin.viewport.state.OverviewViewportState
import hu.mostoha.mobile.kmp.huki.features.map.MapUiEffects
import hu.mostoha.mobile.kmp.huki.model.domain.CameraTarget
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationStatus
import hu.mostoha.mobile.kmp.huki.util.AnimationConstants.MAP_FOLLOW_ANIM_DURATION
import hu.mostoha.mobile.kmp.huki.util.MapConstants

fun ViewportStatus.isIdle(): Boolean = this is ViewportStatus.Idle

/**
 * The follow-puck state the viewport is in or transitioning towards, or null when not following.
 */
private fun ViewportStatus.followPuckStateOrNull(): FollowPuckViewportState? =
    (this as? ViewportStatus.State)?.state as? FollowPuckViewportState
        ?: (this as? ViewportStatus.Transition)?.toState as? FollowPuckViewportState

fun ViewportStatus.isFollow(): Boolean = followPuckStateOrNull() != null

fun ViewportStatus.isOverview(): Boolean =
    (this as? ViewportStatus.State)?.state is OverviewViewportState ||
        (this as? ViewportStatus.Transition)?.toState is OverviewViewportState

/**
 * Flushes the observer a finished follow-puck transition leaves behind until the next location update,
 * which would then set the camera back to the puck even if the user has panned away since.
 */
fun ViewportPlugin.releaseFinishedFollowTransition(to: ViewportStatus, reason: ViewportStatusChangeReason) {
    if (reason != ViewportStatusChangeReason.TRANSITION_SUCCEEDED || status != to) return
    val followState = (to as? ViewportStatus.State)?.state as? FollowPuckViewportState ?: return
    followState.options = followState.options
}

/**
 * Zooms the map in or out by one step, clamped to the min/max zoom.
 * Keeps the follow-puck state while following, otherwise eases the free camera.
 */
internal fun MapViewportState.zoom(zoomIn: Boolean) {
    val step = if (zoomIn) MapConstants.MAP_ZOOM_STEP else -MapConstants.MAP_ZOOM_STEP
    val currentZoom = cameraState?.zoom ?: return
    val newZoom = (currentZoom + step).coerceIn(MapConstants.MAP_MIN_ZOOM, MapConstants.MAP_MAX_ZOOM)
    val followState = mapViewportStatus?.followPuckStateOrNull()
    if (followState != null) {
        transitionToFollowPuckState(
            followPuckViewportStateOptions = followState.options.toBuilder()
                .zoom(newZoom)
                .build(),
            defaultTransitionOptions = DefaultViewportTransitionOptions.Builder()
                .maxDurationMs(MAP_FOLLOW_ANIM_DURATION.inWholeMilliseconds)
                .build(),
        )
    } else {
        easeTo(
            cameraOptions = CameraOptions.Builder()
                .zoom(newZoom)
                .build(),
            animationOptions = MapAnimationOptions.mapAnimationOptions {
                duration(MAP_FOLLOW_ANIM_DURATION.inWholeMilliseconds)
            },
        )
    }
}

/**
 * Transitions the camera to follow the location puck for the given status (north-up or live compass).
 * Preserves the current zoom while already following, otherwise applies at least the default follow zoom.
 */
internal fun MapViewportState.followLocation(effect: MapUiEffects.ShowMyLocation) {
    val alreadyFollowing = mapViewportStatus?.isFollow() == true
    val currentZoom = cameraState?.zoom ?: MapConstants.FOLLOW_LOCATION_ZOOM_LEVEL
    val zoom = if (alreadyFollowing) {
        currentZoom
    } else {
        currentZoom.coerceAtLeast(MapConstants.FOLLOW_LOCATION_ZOOM_LEVEL)
    }
    val transitionOptions = DefaultViewportTransitionOptions.Builder()
        .maxDurationMs(effect.maxDurationMs)
        .build()
    when (effect.myLocationStatus) {
        MyLocationStatus.Following -> {
            this.transitionToFollowPuckState(
                followPuckViewportStateOptions = FollowPuckViewportStateOptions.Builder()
                    .zoom(zoom)
                    .pitch(0.0)
                    .bearing(FollowPuckViewportStateBearing.Constant(0.0))
                    .padding(NO_PADDING)
                    .build(),
                defaultTransitionOptions = transitionOptions,
            )
        }
        MyLocationStatus.FollowingLiveCompass -> {
            this.transitionToFollowPuckState(
                followPuckViewportStateOptions = FollowPuckViewportStateOptions.Builder()
                    .zoom(zoom)
                    .pitch(MapConstants.FOLLOW_LOCATION_LIVE_COMPASS_PITCH)
                    .bearing(FollowPuckViewportStateBearing.SyncWithLocationPuck)
                    .padding(NO_PADDING)
                    .build(),
                defaultTransitionOptions = transitionOptions,
            )
        }
        MyLocationStatus.Default, MyLocationStatus.NotAvailable -> Unit
    }
}

/**
 * Eases the camera back to north-up, keeping the center and zoom.
 * Uses the GESTURES animation owner so it can interrupt an active viewport state.
 */
internal fun MapViewportState.resetBearing() {
    easeTo(
        cameraOptions = CameraOptions.Builder()
            .bearing(0.0)
            .build(),
        animationOptions = MapAnimationOptions.mapAnimationOptions {
            duration(MAP_FOLLOW_ANIM_DURATION.inWholeMilliseconds)
            owner(MapAnimationOwnerRegistry.GESTURES)
        },
    )
}

/**
 * Moves the camera to a single point (flyTo) or fits a bounds/route with padding (overview).
 */
internal fun MapViewportState.moveCamera(
    density: Density,
    effect: MapUiEffects.UpdateCamera,
    isLandscape: Boolean,
    routePlannerBottomInset: Dp? = null,
    listSheetHeight: Dp? = null,
    sidePanelInset: Dp = 0.dp,
) {
    val durationMs = if (effect.animated) effect.durationMs else 0L
    when (val target = effect.target) {
        is CameraTarget.Center -> this.flyTo(
            cameraOptions = CameraOptions.Builder()
                .apply {
                    center(target.location.toPoint())
                    target.zoom?.let { zoom(it) }
                    effect.bearing?.let { bearing(it) }
                    effect.pitch?.let { pitch(it) }
                    effect.contentPadding?.let {
                        padding(
                            it.toEdgeInset(
                                density,
                                isLandscape,
                                routePlannerBottomInset,
                                listSheetHeight,
                                sidePanelInset,
                            ),
                        )
                    }
                }
                .build(),
            animationOptions = MapAnimationOptions.mapAnimationOptions {
                duration(durationMs)
            },
        )
        is CameraTarget.Bounds -> {
            val transitionOptions = DefaultViewportTransitionOptions.Builder()
                .maxDurationMs(durationMs)
                .build()
            this.transitionToOverviewState(
                overviewViewportStateOptions = OverviewViewportStateOptions.Builder()
                    .geometry(target.locations.toLineString())
                    .apply {
                        effect.bearing?.let { bearing(it) }
                        effect.pitch?.let { pitch(it) }
                        effect.contentPadding?.let {
                            padding(
                                it.toEdgeInset(
                                    density,
                                    isLandscape,
                                    routePlannerBottomInset,
                                    listSheetHeight,
                                    sidePanelInset,
                                ),
                            )
                        }
                        target.maxZoom?.let { maxZoom(it) }
                    }
                    .build(),
                defaultTransitionOptions = transitionOptions,
            )
        }
    }
}

private val NO_PADDING = EdgeInsets(0.0, 0.0, 0.0, 0.0)
