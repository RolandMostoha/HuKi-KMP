package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.Place
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceSource
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PlaceSubtitleTest {

    @Test
    fun `Given place - When toSubtitle - Then the address wins or else the category and elevation`() {
        testCases().forEach { testCase ->
            val actual = testCase.input.place.toSubtitle(testCase.input.categoryTitle)

            actual shouldBe testCase.result
        }
    }

    data class Input(
        val place: Place,
        val categoryTitle: String?,
    )

    data class TestCase(
        val input: Input,
        val result: String?,
    )

    companion object {
        private val PLACE = Place(
            osmId = "1",
            location = Location(47.7194, 18.8955),
            name = "Dobogókő",
            placeSource = PlaceSource.MAP_POI,
        )

        fun testCases() =
            listOf(
                TestCase(
                    input = Input(PLACE.copy(address = "Pilisszentkereszt", elevation = 699), "Peak"),
                    result = "Pilisszentkereszt",
                ),
                TestCase(input = Input(PLACE.copy(elevation = 699), "Peak"), result = "Peak · 699 m"),
                TestCase(input = Input(PLACE.copy(address = " "), "Church"), result = "Church"),
                TestCase(input = Input(PLACE.copy(elevation = 699), null), result = "699 m"),
                TestCase(input = Input(PLACE, null), result = null),
            )
    }
}
