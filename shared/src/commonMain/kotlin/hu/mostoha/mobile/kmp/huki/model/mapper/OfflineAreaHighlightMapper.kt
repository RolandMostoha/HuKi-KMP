package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaHighlight
import hu.mostoha.mobile.kmp.huki.util.CorridorOutline
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val MASK_LATITUDE = 85.0
private const val MASK_LONGITUDE = 180.0

/**
 * The world, counter-clockwise: the corridor's outer rings, reversed to clockwise, cut holes in it.
 */
private val WorldRing = listOf(
    Location(-MASK_LATITUDE, -MASK_LONGITUDE),
    Location(-MASK_LATITUDE, MASK_LONGITUDE),
    Location(MASK_LATITUDE, MASK_LONGITUDE),
    Location(MASK_LATITUDE, -MASK_LONGITUDE),
    Location(-MASK_LATITUDE, -MASK_LONGITUDE),
)

fun CorridorOutline.toOfflineAreaHighlight(): OfflineAreaHighlight {
    val worldWithHoles = listOf(WorldRing) + outerRings.map { it.reversed() }
    // A hole left inside a loop is dimmed too: its own counter-clockwise polygon
    val uncoveredIslands = holeRings.map { listOf(it.reversed()) }
    val bounds = outerRings.flatten()
    return OfflineAreaHighlight(
        maskGeoJson = featureCollection(
            (listOf(worldWithHoles) + uncoveredIslands).map { geometry("Polygon", polygonCoordinates(it)) },
        ),
        outlineGeoJson = featureCollection(
            (outerRings + holeRings).map { geometry("LineString", ringCoordinates(it)) },
        ),
        bounds = bounds,
        labelLocation = Location(
            latitude = bounds.minOf { it.latitude },
            longitude = (bounds.minOf { it.longitude } + bounds.maxOf { it.longitude }) / 2,
        ),
        areaSquareKilometers = areaSquareKilometers,
    )
}

private fun featureCollection(geometries: List<JsonObject>): String =
    buildJsonObject {
        put("type", "FeatureCollection")
        put(
            "features",
            JsonArray(
                geometries.map { geometry ->
                    buildJsonObject {
                        put("type", "Feature")
                        put("properties", JsonObject(emptyMap()))
                        put("geometry", geometry)
                    }
                },
            ),
        )
    }.toString()

private fun geometry(type: String, coordinates: JsonArray): JsonObject =
    buildJsonObject {
        put("type", type)
        put("coordinates", coordinates)
    }

private fun polygonCoordinates(rings: List<List<Location>>): JsonArray = JsonArray(rings.map(::ringCoordinates))

private fun ringCoordinates(ring: List<Location>): JsonArray =
    JsonArray(
        ring.map { location ->
            buildJsonArray {
                add(JsonPrimitive(location.longitude))
                add(JsonPrimitive(location.latitude))
            }
        },
    )
