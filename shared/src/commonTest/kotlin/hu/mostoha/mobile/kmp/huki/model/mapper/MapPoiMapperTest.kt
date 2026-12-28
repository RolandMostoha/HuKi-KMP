package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapPoi
import hu.mostoha.mobile.kmp.huki.model.domain.Place
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceCategory
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceSource
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class MapPoiMapperTest {

    @Test
    fun `Given map POI - When toPlace - Then place has the POI name and position and category`() {
        val poi = MapPoi(
            name = "Bohém Büfé",
            location = Location(47.7193412, 18.8955556),
            maki = "fast-food",
            poiClass = "food_and_drink",
        )

        val actual = poi.toPlace()

        actual shouldBe Place(
            osmId = "map_poi:47719:18896:Bohém Büfé",
            location = poi.location,
            name = "Bohém Büfé",
            placeSource = PlaceSource.MAP_POI,
            placeCategory = PlaceCategory.RESTAURANT,
        )
    }

    @Test
    fun `Given the same POI read at another zoom level - When toPlace - Then the id is the same`() {
        val poi = MapPoi(name = "Dobogókő", location = Location(47.71912, 18.89527))
        val samePoi = poi.copy(location = Location(47.71934, 18.89549))

        val actual = samePoi.toPlace().osmId

        actual shouldBe poi.toPlace().osmId
    }

    @Test
    fun `Given POIs with the same name at different positions - When toPlace - Then the ids differ`() {
        val poi = MapPoi(name = "Turista tájékoztató", location = Location(47.7180, 18.8970))
        val otherPoi = poi.copy(location = Location(47.7230, 18.8970))

        val actual = otherPoi.toPlace().osmId

        actual shouldNotBe poi.toPlace().osmId
    }

    @Test
    fun `Given maki icon and class - When toPlaceCategory - Then it returns the place category`() {
        testCases().forEach { testCase ->
            val actual = testCase.input.toPlaceCategory()

            actual shouldBe testCase.result
        }
    }

    data class TestCase(
        val input: MapPoi,
        val result: PlaceCategory?,
    )

    companion object {
        private val LOCATION = Location(47.7193, 18.8955)

        private fun poi(maki: String?, poiClass: String? = null) = MapPoi(name = "POI", location = LOCATION, maki = maki, poiClass = poiClass)

        fun testCases() =
            listOf(
                TestCase(input = poi(maki = "cafe"), result = PlaceCategory.RESTAURANT),
                TestCase(input = poi(maki = "restaurant-pizza"), result = PlaceCategory.RESTAURANT),
                TestCase(input = poi(maki = "parking"), result = PlaceCategory.PARKING),
                TestCase(input = poi(maki = "information"), result = PlaceCategory.GUIDEPOST),
                TestCase(input = poi(maki = "toilet"), result = PlaceCategory.TOILET),
                TestCase(input = poi(maki = "mountain"), result = PlaceCategory.PEAK),
                TestCase(input = poi(maki = "drinking-water"), result = PlaceCategory.DRINKING_WATER),
                TestCase(input = poi(maki = "religious-christian"), result = PlaceCategory.CHURCH),
                TestCase(input = poi(maki = "rail-light"), result = PlaceCategory.PUBLIC_TRANSPORT),
                TestCase(input = poi(maki = "lodging", poiClass = "lodging"), result = null),
                TestCase(input = poi(maki = null, poiClass = "historic"), result = PlaceCategory.HISTORIC),
                TestCase(input = poi(maki = "park"), result = null),
                TestCase(input = poi(maki = null), result = null),
            )
    }
}
