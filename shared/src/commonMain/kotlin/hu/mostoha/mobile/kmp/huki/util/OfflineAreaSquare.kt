package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong

private const val EARTH_RADIUS_METERS = 6_371_008.8
private const val WEB_MERCATOR_EARTH_RADIUS_METERS = 6_378_137.0
private const val DEGREES_PER_RADIAN = 180.0 / PI
private const val SQUARE_METERS_PER_SQUARE_KILOMETER = 1_000_000.0

/**
 * The world's width in screen points at zoom 0 of Mapbox's 512 point tiles.
 */
private const val MAPBOX_WORLD_POINTS_AT_ZOOM_0 = 512.0
private const val MICRODEGREES_PER_DEGREE = 1_000_000.0
private const val MANUAL_REFERENCE_PREFIX = "manual:"
private const val BOUNDS_VALUE_COUNT = 4

/**
 * The square of [sideMeters] centered on [center].
 */
fun squareBounds(center: Location, sideMeters: Double): OfflineAreaBounds =
    rectangleBounds(center, sideMeters / 2, sideMeters / 2, sideMeters / 2, sideMeters / 2)

/**
 * The rectangle whose edges lie the given distances from [center].
 */
fun rectangleBounds(
    center: Location,
    westMeters: Double,
    northMeters: Double,
    eastMeters: Double,
    southMeters: Double,
): OfflineAreaBounds {
    val degreesPerMeter = DEGREES_PER_RADIAN / EARTH_RADIUS_METERS
    val longitudeScale = 1 / cos(center.latitude / DEGREES_PER_RADIAN)
    return OfflineAreaBounds(
        south = center.latitude - southMeters * degreesPerMeter,
        west = center.longitude - westMeters * degreesPerMeter * longitudeScale,
        north = center.latitude + northMeters * degreesPerMeter,
        east = center.longitude + eastMeters * degreesPerMeter * longitudeScale,
    )
}

/**
 * The ground [screenPoints] (dp) cover at the map's [zoom] and [latitude].
 */
fun screenPointsToMeters(screenPoints: Double, latitude: Double, zoom: Double): Double {
    val metersPerPoint = cos(latitude / DEGREES_PER_RADIAN) * 2 * PI * WEB_MERCATOR_EARTH_RADIUS_METERS /
        (MAPBOX_WORLD_POINTS_AT_ZOOM_0 * 2.0.pow(zoom))
    return screenPoints * metersPerPoint
}

fun OfflineAreaBounds.areaSquareKilometers(): Double {
    val heightMeters = (north - south) / DEGREES_PER_RADIAN * EARTH_RADIUS_METERS
    val widthMeters =
        (east - west) / DEGREES_PER_RADIAN * EARTH_RADIUS_METERS * cos(center.latitude / DEGREES_PER_RADIAN)
    return heightMeters * widthMeters / SQUARE_METERS_PER_SQUARE_KILOMETER
}

/**
 * The bounds as a single counter-clockwise ring, like a corridor's.
 */
fun OfflineAreaBounds.toCorridorOutline(): CorridorOutline =
    CorridorOutline(
        outerRings = listOf(
            listOf(
                Location(south, west),
                Location(south, east),
                Location(north, east),
                Location(north, west),
                Location(south, west),
            ),
        ),
        holeRings = emptyList(),
        areaSquareMeters = areaSquareKilometers() * SQUARE_METERS_PER_SQUARE_KILOMETER,
    )

/**
 * The bounds in micro degrees, e.g. `manual:47650000,18900000,47700000,18950000`: what makes two hand-drawn areas the
 * same.
 */
fun manualOfflineSourceReference(bounds: OfflineAreaBounds): String =
    MANUAL_REFERENCE_PREFIX + listOf(bounds.south, bounds.west, bounds.north, bounds.east)
        .joinToString(",") { (it * MICRODEGREES_PER_DEGREE).roundToLong().toString() }

fun manualOfflineAreaBounds(sourceReference: String): OfflineAreaBounds? {
    if (!sourceReference.startsWith(MANUAL_REFERENCE_PREFIX)) return null
    val values = sourceReference.removePrefix(MANUAL_REFERENCE_PREFIX).split(",").mapNotNull { it.toLongOrNull() }
    if (values.size != BOUNDS_VALUE_COUNT) return null
    val degrees = values.map { it / MICRODEGREES_PER_DEGREE }
    return OfflineAreaBounds(south = degrees[0], west = degrees[1], north = degrees[2], east = degrees[3])
}
