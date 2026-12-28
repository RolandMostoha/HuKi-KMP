package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.math.PI
import kotlin.math.cos
import kotlin.test.Test

class CorridorOutlineTest {

    @Test
    fun `Given no path - When tracing the corridor - Then it is empty`() {
        val actual = corridorOutline(emptyList(), RADIUS)

        actual shouldBe CorridorOutline.Empty
    }

    @Test
    fun `Given one point - When tracing the corridor - Then it is a circle of the radius`() {
        val path = listOf(at(0.0, 0.0))

        val actual = corridorOutline(path, RADIUS)

        actual.outerRings shouldHaveSize 1
        actual.holeRings shouldHaveSize 0
        actual.areaSquareMeters shouldBe (PI * RADIUS_METERS * RADIUS_METERS plusOrMinus TOLERANCE)
    }

    @Test
    fun `Given a straight line - When tracing the corridor - Then it is a capsule around it`() {
        val path = listOf(at(0.0, 0.0), at(10_000.0, 0.0))

        val actual = corridorOutline(path, RADIUS)

        val expected = 2 * RADIUS_METERS * 10_000.0 + PI * RADIUS_METERS * RADIUS_METERS
        actual.outerRings shouldHaveSize 1
        actual.holeRings shouldHaveSize 0
        actual.areaSquareMeters shouldBe (expected plusOrMinus expected * RELATIVE_TOLERANCE)
    }

    @Test
    fun `Given a straight line - When tracing the corridor - Then its border lies the radius away from the line`() {
        val path = listOf(at(0.0, 0.0), at(10_000.0, 0.0))

        val actual = corridorOutline(path, RADIUS)

        actual.outerRings.single().forEach { location ->
            val (x, y) = metersOf(location)
            val distance = kotlin.math.hypot(x - x.coerceIn(0.0, 10_000.0), y)
            distance shouldBe (RADIUS_METERS plusOrMinus RADIUS_METERS * RELATIVE_TOLERANCE)
        }
    }

    @Test
    fun `Given a loop larger than the corridor - When tracing the corridor - Then its uncovered middle is a hole`() {
        val path = listOf(at(0.0, 0.0), at(10_000.0, 0.0), at(10_000.0, 10_000.0), at(0.0, 10_000.0), at(0.0, 0.0))

        val actual = corridorOutline(path, RADIUS)

        val side = 10_000.0 + 2 * RADIUS_METERS
        val outer = side * side - (4 - PI) * RADIUS_METERS * RADIUS_METERS
        val hole = (10_000.0 - 2 * RADIUS_METERS).let { it * it }
        actual.outerRings shouldHaveSize 1
        actual.holeRings shouldHaveSize 1
        actual.areaSquareMeters shouldBe ((outer - hole) plusOrMinus (outer - hole) * RELATIVE_TOLERANCE)
    }

    @Test
    fun `Given a loop - When tracing the corridor - Then outer rings run counter-clockwise and holes clockwise`() {
        val path = listOf(at(0.0, 0.0), at(10_000.0, 0.0), at(10_000.0, 10_000.0), at(0.0, 10_000.0), at(0.0, 0.0))

        val actual = corridorOutline(path, RADIUS)

        actual.outerRings.single().signedArea() shouldBeGreaterThan 0.0
        actual.holeRings.single().signedArea() shouldBeLessThan 0.0
    }

    @Test
    fun `Given a loop smaller than the corridor - When tracing the corridor - Then it has no hole`() {
        val path = listOf(at(0.0, 0.0), at(2_000.0, 0.0), at(2_000.0, 2_000.0), at(0.0, 2_000.0), at(0.0, 0.0))

        val actual = corridorOutline(path, RADIUS)

        actual.outerRings shouldHaveSize 1
        actual.holeRings shouldHaveSize 0
    }

    @Test
    fun `Given two far apart points - When tracing the corridor - Then each closes its own ring`() {
        val path = listOf(at(0.0, 0.0), at(0.0, 0.0), at(30_000.0, 0.0))

        val actual = corridorOutline(path, RADIUS)

        actual.outerRings shouldHaveSize 1
        actual.outerRings.single().first() shouldBe actual.outerRings.single().last()
    }

    private fun at(eastMeters: Double, northMeters: Double) =
        Location(
            latitude = ORIGIN.latitude + northMeters / METERS_PER_DEGREE,
            longitude = ORIGIN.longitude + eastMeters / (METERS_PER_DEGREE * cos(ORIGIN.latitude * PI / 180)),
        )

    private fun metersOf(location: Location): Pair<Double, Double> =
        (location.longitude - ORIGIN.longitude) * METERS_PER_DEGREE * cos(ORIGIN.latitude * PI / 180) to
            (location.latitude - ORIGIN.latitude) * METERS_PER_DEGREE

    private fun List<Location>.signedArea(): Double = zipWithNext { a, b -> a.longitude * b.latitude - b.longitude * a.latitude }.sum() / 2

    private companion object {
        val RADIUS = 1.5.kilometers
        const val RADIUS_METERS = 1_500.0
        const val RELATIVE_TOLERANCE = 0.01
        const val TOLERANCE = PI * RADIUS_METERS * RADIUS_METERS * RELATIVE_TOLERANCE
        const val METERS_PER_DEGREE = 6_371_008.8 * PI / 180
        val ORIGIN = Location(47.7, 18.9)
    }
}
