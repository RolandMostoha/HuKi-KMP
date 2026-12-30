package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import org.maplibre.spatialk.units.Length
import org.maplibre.spatialk.units.extensions.inMeters
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sinh
import kotlin.math.tan

private const val EARTH_RADIUS_METERS = 6_371_008.8
private const val MAX_MERCATOR_LATITUDE = 85.05112878
private const val DEGREES_PER_RADIAN = 180.0 / PI

/**
 * Track points are interpolated this many times per [corridorTileCover] radius, so the circles around them cover the
 * corridor along every segment: a quarter radius spacing loses under 1% of the radius between two circles.
 */
private const val SAMPLES_PER_RADIUS = 4

fun offlineTileCover(geometry: OfflineAreaGeometry, zoomRange: IntRange): Set<MapTile> =
    when (geometry) {
        is OfflineAreaGeometry.Corridor -> corridorTileCover(geometry.path, geometry.radius, zoomRange)
        is OfflineAreaGeometry.Rectangle -> rectangleTileCover(geometry.bounds, zoomRange)
    }

/**
 * Every tile the [bounds] touch in [zoomRange].
 */
fun rectangleTileCover(bounds: OfflineAreaBounds, zoomRange: IntRange): Set<MapTile> =
    buildSet {
        for (zoom in zoomRange) {
            val northWest = Location(bounds.north, bounds.west).toMapTile(zoom)
            val southEast = Location(bounds.south, bounds.east).toMapTile(zoom)
            for (x in northWest.x..southEast.x) {
                for (y in northWest.y..southEast.y) add(MapTile(zoom, x, y))
            }
        }
    }

/**
 * Every tile within [radius] of [path] in [zoomRange]: an exact cover of the corridor, not its bounding box.
 *
 * Tiles below the highest zoom are the parents of the highest zoom's tiles, so every zoom covers the same area.
 */
fun corridorTileCover(path: List<Location>, radius: Length, zoomRange: IntRange): Set<MapTile> {
    if (path.isEmpty() || zoomRange.isEmpty()) return emptySet()
    val maxZoom = zoomRange.last
    val radiusMeters = radius.inMeters
    val maxZoomTiles = mutableSetOf<MapTile>()
    densify(path, radiusMeters / SAMPLES_PER_RADIUS).forEach { point ->
        maxZoomTiles += tilesWithin(point, radiusMeters, maxZoom)
    }
    return buildSet {
        addAll(maxZoomTiles)
        for (zoom in zoomRange.first until maxZoom) {
            maxZoomTiles.mapTo(this) { it.parent(maxZoom - zoom) }
        }
    }
}

/**
 * The tile containing [location] at [zoom].
 */
fun Location.toMapTile(zoom: Int): MapTile {
    val tileCount = 1 shl zoom
    val latitudeRadians = latitude.coerceIn(-MAX_MERCATOR_LATITUDE, MAX_MERCATOR_LATITUDE) / DEGREES_PER_RADIAN
    val x = floor((longitude + 180.0) / 360.0 * tileCount).toInt()
    val y = floor((1.0 - asinh(tan(latitudeRadians)) / PI) / 2.0 * tileCount).toInt()
    return MapTile(z = zoom, x = x.coerceIn(0, tileCount - 1), y = y.coerceIn(0, tileCount - 1))
}

/**
 * The tile's square as a closed ring: north-west, north-east, south-east, south-west, north-west. Every side is moved
 * inwards by [inset], a fraction of the tile.
 */
fun MapTile.cornerRing(inset: Double = 0.0): List<Location> {
    val tileCount = (1 shl z).toDouble()
    val west = (x + inset) / tileCount * 360.0 - 180.0
    val east = (x + 1 - inset) / tileCount * 360.0 - 180.0
    val north = tileLatitude(y + inset, tileCount)
    val south = tileLatitude(y + 1 - inset, tileCount)
    return listOf(
        Location(north, west),
        Location(north, east),
        Location(south, east),
        Location(south, west),
        Location(north, west),
    )
}

private fun tilesWithin(center: Location, radiusMeters: Double, zoom: Int): List<MapTile> {
    val latitudeDelta = radiusMeters / EARTH_RADIUS_METERS * DEGREES_PER_RADIAN
    val longitudeDelta = latitudeDelta / cos(center.latitude / DEGREES_PER_RADIAN)
    val topLeft = Location(center.latitude + latitudeDelta, center.longitude - longitudeDelta).toMapTile(zoom)
    val bottomRight = Location(center.latitude - latitudeDelta, center.longitude + longitudeDelta).toMapTile(zoom)
    return buildList {
        for (x in topLeft.x..bottomRight.x) {
            for (y in topLeft.y..bottomRight.y) {
                val tile = MapTile(zoom, x, y)
                if (distanceToTile(center, tile) <= radiusMeters) add(tile)
            }
        }
    }
}

private fun distanceToTile(point: Location, tile: MapTile): Double {
    val tileCount = (1 shl tile.z).toDouble()
    val west = tile.x / tileCount * 360.0 - 180.0
    val east = (tile.x + 1) / tileCount * 360.0 - 180.0
    val north = tileLatitude(tile.y.toDouble(), tileCount)
    val south = tileLatitude(tile.y + 1.0, tileCount)
    val nearest = Location(
        latitude = point.latitude.coerceIn(south, north),
        longitude = point.longitude.coerceIn(west, east),
    )
    return flatDistanceMeters(point, nearest)
}

private fun tileLatitude(y: Double, tileCount: Double): Double =
    atan(sinh(PI * (1.0 - 2.0 * y / tileCount))) * DEGREES_PER_RADIAN

private fun densify(path: List<Location>, stepMeters: Double): List<Location> {
    if (path.size == 1) return path
    return buildList {
        add(path.first())
        path.zipWithNext { from, to ->
            val steps = max(1, (flatDistanceMeters(from, to) / stepMeters).toInt() + 1)
            for (step in 1..steps) {
                val fraction = step.toDouble() / steps
                add(
                    Location(
                        latitude = from.latitude + (to.latitude - from.latitude) * fraction,
                        longitude = from.longitude + (to.longitude - from.longitude) * fraction,
                    ),
                )
            }
        }
    }
}

/**
 * Equirectangular distance: within 0.1% of the great-circle distance over a few kilometres.
 */
private fun flatDistanceMeters(from: Location, to: Location): Double {
    val meanLatitude = (from.latitude + to.latitude) / 2.0 / DEGREES_PER_RADIAN
    val dx = (to.longitude - from.longitude) / DEGREES_PER_RADIAN * cos(meanLatitude)
    val dy = (to.latitude - from.latitude) / DEGREES_PER_RADIAN
    return hypot(dx, dy) * EARTH_RADIUS_METERS
}
