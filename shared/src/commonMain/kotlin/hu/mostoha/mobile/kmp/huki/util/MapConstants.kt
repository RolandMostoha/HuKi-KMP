package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.BoundingBox
import hu.mostoha.mobile.kmp.huki.model.domain.CameraPosition
import hu.mostoha.mobile.kmp.huki.model.domain.Location

object MapConstants {
    const val HUNGARY_ZOOM_LEVEL = 5.4
    const val HUNGARY_CENTER_LATITUDE = 47.162494
    const val HUNGARY_CENTER_LONGITUDE = 19.503304
    val HUNGARY_LOCATION = Location(HUNGARY_CENTER_LATITUDE, HUNGARY_CENTER_LONGITUDE)
    val HUNGARY_CAMERA_POSITION = CameraPosition(
        zoom = HUNGARY_ZOOM_LEVEL,
        location = HUNGARY_LOCATION,
        bearing = 0.0,
        pitch = 0.0,
    )
    val HUNGARY_BOUNDING_BOX = BoundingBox(
        north = 48.585,
        east = 22.897,
        south = 45.737,
        west = 16.114,
    )

    /**
     * Outdoors style layer the hiking raster is drawn below, keeping road, peak and place names above the trails.
     */
    const val OUTDOORS_HIKING_LAYER_BELOW_ID = "road-label"

    /**
     * Outdoors style label layers whose features open as a place on tap: points of interest and natural points (peaks).
     */
    val OUTDOORS_POI_LAYER_IDS = listOf("poi-label", "natural-point-label")
    const val STANDARD_POI_FEATURESET_ID = "poi"
    const val STANDARD_BASEMAP_IMPORT_ID = "basemap"
    const val POI_NAME_PROPERTY = "name"
    const val POI_MAKI_PROPERTY = "maki"
    const val POI_CLASS_PROPERTY = "class"
    const val POI_ELEVATION_PROPERTY = "elevation_m"

    const val NEARBY_DESTINATIONS_MIN_ZOOM = 6.0

    const val PLACE_DEFAULT_CAMERA_ZOOM = 16.0
    const val FOLLOW_LOCATION_ZOOM_LEVEL = 16.0
    const val FOLLOW_LOCATION_LIVE_COMPASS_PITCH = 45.0

    /**
     * Smallest bearing change worth reacting to, matching Mapbox's own compass throttling.
     */
    const val MAP_BEARING_EPSILON = 0.1

    /**
     * View annotation priorities shared across map features: place pins above every marker, info windows above all.
     */
    const val PLACE_MARKER_PRIORITY = 12
    const val INFO_WINDOW_PRIORITY = 13

    /**
     * Bearing tolerance in degrees within which the camera counts as facing north, for compass uses to fade out.
     */
    const val MAP_FACING_NORTH_TOLERANCE = 1.0

    const val MAP_ZOOM_STEP = 1.0
    const val MAP_MIN_ZOOM = 3.0
    const val MAP_MAX_ZOOM = 20.0
}
