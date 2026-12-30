package hu.mostoha.mobile.kmp.huki.util

import dev.icerock.moko.resources.desc.Raw
import dev.icerock.moko.resources.desc.Resource
import dev.icerock.moko.resources.desc.StringDesc
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.map.LandscapesGrouping
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaFrame
import hu.mostoha.mobile.kmp.huki.features.routeplanner.RoutePlannerUiState
import hu.mostoha.mobile.kmp.huki.model.domain.CameraPosition
import hu.mostoha.mobile.kmp.huki.model.domain.CameraTarget
import hu.mostoha.mobile.kmp.huki.model.domain.ContentPadding
import hu.mostoha.mobile.kmp.huki.model.domain.FeatureSession
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MainSession
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationStatus
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerProfile
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerSession
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerWaypoint

/**
 * Store screenshot scenes, opened in debug builds by the [AppLaunchConfig.ARG_SCREENSHOT_SCENE] launch argument.
 * The camera fits [bounds], so a scene frames the same area on phones, tablets and both screens of a foldable.
 * [compactBounds], when set, replaces it in the bottom sheet layout, whose sheet padding leaves a small map.
 * [offlineAreaFrame], when set, opens the offline area drawing with this frame.
 */
enum class ScreenshotScene(
    val id: Int,
    val bounds: CameraTarget.Bounds,
    val compactBounds: CameraTarget.Bounds? = null,
    val gpx: Gpx? = null,
    val routePlanner: RoutePlannerSession? = null,
    val landscapes: FeatureSession.Landscapes? = null,
    val showsSheetInSidePanel: Boolean = false,
    val cameraPadding: ContentPadding? = null,
    val offlineAreaFrame: OfflineAreaFrame? = null,
) {
    DANUBE_BEND(
        id = 1,
        bounds = CameraTarget.Bounds(
            locations = listOf(Location(47.7317, 18.8922), Location(47.8317, 18.9772)),
        ),
    ),
    NAVIGATION(
        id = 2,
        bounds = CameraTarget.Bounds(
            locations = listOf(Location(47.7168, 18.8968), Location(47.7206, 18.9000)),
        ),
        gpx = Gpx(isSheetVisible = false, isAllDistancesVisible = true),
    ),
    GPX_TRACKS(
        id = 3,
        bounds = CameraTarget.Bounds(
            locations = listOf(Location(46.8899, 17.8495), Location(46.9189, 17.8920)),
        ),
        // Smaller than the track, which then reaches into the sheet's generous top and side padding
        compactBounds = CameraTarget.Bounds(
            locations = listOf(Location(46.8950, 17.8571), Location(46.9137, 17.8845)),
        ),
        gpx = Gpx(isSheetVisible = true, isAllDistancesVisible = false),
        cameraPadding = ContentPadding.MAP_GPX,
    ),
    ROUTE_PLANNER(
        id = 4,
        bounds = CameraTarget.Bounds(
            locations = listOf(Location(47.7160, 18.8890), Location(47.7325, 18.9040)),
        ),
        routePlanner = RoutePlannerSession(
            routeProfile = RoutePlannerProfile.ON_TRAILS,
            // The planner's last waypoint is its empty "add stop" slot
            waypoints = listOf(
                RoutePlannerWaypoint(
                    id = RoutePlannerUiState.MY_LOCATION_WAYPOINT_ID,
                    name = StringDesc.Resource(SharedRes.strings.route_planner_my_location),
                ),
                RoutePlannerWaypoint(
                    name = StringDesc.Raw("Rám-hegy"),
                    placeName = "Rám-hegy",
                    location = Location(47.7309529, 18.8970441),
                ),
                RoutePlannerWaypoint(),
            ),
        ),
        cameraPadding = ContentPadding.MAP_ROUTE_PLANNER,
    ),
    DESTINATIONS(
        id = 5,
        bounds = CameraTarget.Bounds(
            locations = listOf(Location(47.6550, 18.6600), Location(48.2750, 19.2400)),
        ),
        landscapes = FeatureSession.Landscapes(
            grouping = LandscapesGrouping.LANDSCAPE,
            selectedLandscapeId = "borzsony",
            selectedCategoryId = null,
            selectedDestinationId = "nograd_csovanyos",
            isSheetVisible = false,
        ),
        showsSheetInSidePanel = true,
    ),
    OFFLINE_MAPS(
        id = 6,
        bounds = CameraTarget.Bounds(
            locations = listOf(Location(46.77571, 17.45727), Location(46.82702, 17.53222)),
        ),
        cameraPadding = ContentPadding.MAP_OFFLINE_AREA_DRAW,
        // The largest frame fills the camera's padded region, so the drawn area is the scene's bounds
        offlineAreaFrame = OfflineAreaFrame(
            left = OfflineAreaFrame.MAX_EDGE,
            top = OfflineAreaFrame.MAX_EDGE,
            right = OfflineAreaFrame.MAX_EDGE,
            bottom = OfflineAreaFrame.MAX_EDGE,
        ),
    ),
    ;

    /**
     * How a scene shows its GPX, read from the path the screenshot script puts on the device.
     */
    data class Gpx(
        val isSheetVisible: Boolean,
        val isAllDistancesVisible: Boolean,
    )

    fun boundsFor(usesSidePanel: Boolean): CameraTarget.Bounds = if (usesSidePanel) bounds else compactBounds ?: bounds

    fun toMainSession(gpxPath: String? = null): MainSession {
        val locations = bounds.locations
        val center = Location(
            latitude = (locations.minOf { it.latitude } + locations.maxOf { it.latitude }) / 2,
            longitude = (locations.minOf { it.longitude } + locations.maxOf { it.longitude }) / 2,
        )
        return MainSession(
            camera = CameraPosition(location = center, zoom = SESSION_ZOOM, bearing = 0.0, pitch = 0.0),
            cameraPadding = cameraPadding,
            myLocationStatus = MyLocationStatus.Default,
            hikingLayerVisible = true,
            bikeLayerVisible = false,
            freemapLayerVisible = false,
            feature = gpx?.let { gpx -> gpxPath?.let { gpx.toFeature(it) } }
                ?: routePlanner?.let(FeatureSession::RoutePlanner)
                ?: landscapes,
        )
    }

    private fun Gpx.toFeature(path: String) =
        FeatureSession.Gpx(
            fileUri = path,
            isReversed = false,
            isLayerVisible = true,
            isRouteVisible = true,
            isAllDistancesVisible = isAllDistancesVisible,
            isSlopeColorsVisible = false,
            isSheetVisible = isSheetVisible,
        )

    companion object {
        /**
         * Only stands in until the map fits [bounds].
         */
        private const val SESSION_ZOOM = 12.0

        fun fromId(id: Int): ScreenshotScene? = entries.firstOrNull { it.id == id }
    }
}
