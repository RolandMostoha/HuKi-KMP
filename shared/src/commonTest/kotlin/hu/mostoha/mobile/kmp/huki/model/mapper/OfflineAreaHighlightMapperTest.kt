package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.util.CorridorOutline
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

class OfflineAreaHighlightMapperTest {

    @Test
    fun `Given a corridor - When mapping to a highlight - Then the mask is the world with the corridor cut out`() {
        val outline = CorridorOutline(outerRings = listOf(OUTER), holeRings = emptyList(), areaSquareMeters = 4.0e6)

        val actual = outline.toOfflineAreaHighlight()

        val rings = polygons(actual.maskGeoJson).single()
        rings.size shouldBe 2
        rings[0].signedArea() shouldBeGreaterThan 0.0
        rings[1].signedArea() shouldBeLessThan 0.0
    }

    @Test
    fun `Given a corridor with a hole - When mapping to a highlight - Then the hole is dimmed as its own polygon`() {
        val outline = CorridorOutline(outerRings = listOf(OUTER), holeRings = listOf(HOLE), areaSquareMeters = 3.0e6)

        val actual = outline.toOfflineAreaHighlight()

        val polygons = polygons(actual.maskGeoJson)
        polygons.size shouldBe 2
        polygons[1].single().signedArea() shouldBeGreaterThan 0.0
    }

    @Test
    fun `Given a corridor - When mapping to a highlight - Then area and bounds come from its outer rings`() {
        val outline = CorridorOutline(outerRings = listOf(OUTER), holeRings = listOf(HOLE), areaSquareMeters = 3.0e6)

        val actual = outline.toOfflineAreaHighlight()

        actual.areaSquareKilometers shouldBe 3.0
        actual.bounds shouldBe OUTER
    }

    @Test
    fun `Given a corridor - When mapping to a highlight - Then the label sits at the center of its southern edge`() {
        val outline = CorridorOutline(outerRings = listOf(OUTER), holeRings = emptyList(), areaSquareMeters = 4.0e6)

        val actual = outline.toOfflineAreaHighlight()

        actual.labelLocation shouldBe Location(47.0, 19.05)
    }

    private fun polygons(geoJson: String): List<List<List<Pair<Double, Double>>>> =
        Json.parseToJsonElement(geoJson).jsonObject.getValue("features").jsonArray.map { feature ->
            feature.jsonObject.getValue("geometry").jsonObject.getValue("coordinates").jsonArray.map { ring ->
                (ring as JsonArray).map { point ->
                    point.jsonArray[0].jsonPrimitive.double to point.jsonArray[1].jsonPrimitive.double
                }
            }
        }

    private fun List<Pair<Double, Double>>.signedArea(): Double = zipWithNext { a, b -> a.first * b.second - b.first * a.second }.sum() / 2

    private companion object {
        val OUTER = listOf(
            Location(47.0, 19.0),
            Location(47.0, 19.1),
            Location(47.1, 19.1),
            Location(47.1, 19.0),
            Location(47.0, 19.0),
        )
        val HOLE = listOf(
            Location(47.02, 19.02),
            Location(47.08, 19.02),
            Location(47.08, 19.08),
            Location(47.02, 19.08),
            Location(47.02, 19.02),
        )
    }
}
