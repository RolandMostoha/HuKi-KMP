package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OfflineAreaSquareTest {

    @Test
    fun `Given a center and a side - When squareBounds - Then the square covers the side squared`() {
        val center = Location(47.70, 18.90)

        val actual = squareBounds(center, sideMeters = 7_000.0)

        actual.center.latitude shouldBe (center.latitude plusOrMinus 1e-9)
        actual.center.longitude shouldBe (center.longitude plusOrMinus 1e-9)
        actual.areaSquareKilometers() shouldBe (49.0 plusOrMinus 0.01)
    }

    @Test
    fun `Given 256 points at zoom 0 on the equator - When screenPointsToMeters - Then it is half the equator`() {
        val actual = screenPointsToMeters(screenPoints = 256.0, latitude = 0.0, zoom = 0.0)

        actual shouldBe (20_037_508.34 plusOrMinus 1.0)
    }

    @Test
    fun `Given a zoom level higher - When screenPointsToMeters - Then the same points cover half the ground`() {
        val lower = screenPointsToMeters(screenPoints = 300.0, latitude = 47.7, zoom = 11.0)

        val actual = screenPointsToMeters(screenPoints = 300.0, latitude = 47.7, zoom = 12.0)

        actual shouldBe (lower / 2 plusOrMinus 1e-6)
    }

    @Test
    fun `Given bounds - When the source reference is written and read - Then the bounds come back to micro degrees`() {
        val bounds = OfflineAreaBounds(south = 47.6512345, west = 18.8512345, north = 47.7512345, east = 18.9912345)

        val actual = manualOfflineAreaBounds(manualOfflineSourceReference(bounds))

        actual shouldBe OfflineAreaBounds(south = 47.651235, west = 18.851235, north = 47.751235, east = 18.991235)
    }

    @Test
    fun `Given a reference - When manualOfflineAreaBounds - Then only a manual reference with four values is read`() {
        testCases().forEach { testCase ->
            val actual = manualOfflineAreaBounds(testCase.input)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given bounds - When toCorridorOutline - Then it is one closed counter-clockwise ring`() {
        val bounds = OfflineAreaBounds(south = 47.65, west = 18.85, north = 47.75, east = 19.00)

        val actual = bounds.toCorridorOutline()

        actual.outerRings shouldBe listOf(
            listOf(
                Location(47.65, 18.85),
                Location(47.65, 19.00),
                Location(47.75, 19.00),
                Location(47.75, 18.85),
                Location(47.65, 18.85),
            ),
        )
        actual.holeRings shouldBe emptyList()
    }

    private data class TestCase(
        val input: String,
        val result: OfflineAreaBounds?,
    )

    companion object {
        private fun testCases() =
            listOf(
                TestCase("manual:47000000,18000000,48000000,19000000", OfflineAreaBounds(47.0, 18.0, 48.0, 19.0)),
                TestCase("manual:47000000,18000000,48000000", null),
                TestCase("manual:a,b,c,d", null),
                TestCase("external/okt_15.gpx", null),
            )
    }
}
