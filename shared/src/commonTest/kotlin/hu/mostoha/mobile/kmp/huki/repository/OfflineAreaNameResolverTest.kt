package hu.mostoha.mobile.kmp.huki.repository

import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.network.LocationIqAddress
import hu.mostoha.mobile.kmp.huki.model.network.LocationIqPlace
import hu.mostoha.mobile.kmp.huki.model.network.NetworkError
import hu.mostoha.mobile.kmp.huki.model.network.NetworkResult
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class OfflineAreaNameResolverTest {

    private val geocodingRepository = mock<GeocodingRepository>()
    private val resolver = OfflineAreaNameResolver(geocodingRepository)

    @Test
    fun `Given a settlement under the center - When named - Then the area gets the settlement's name`() {
        runTest {
            everySuspend { geocodingRepository.reverseGeocode(any()) } returns NetworkResult.Success(PLACE)

            val actual = resolver.name(CENTER)

            actual shouldBe "Pilisszentkereszt"
        }
    }

    @Test
    fun `Given geocoding fails - When named - Then the area gets its rounded coordinates`() {
        runTest {
            everySuspend { geocodingRepository.reverseGeocode(any()) } returns NetworkResult.Error(NetworkError.NO_INTERNET)

            val actual = resolver.name(Location(47.712345, 18.912345))

            actual shouldBe "47.7123, 18.9123"
        }
    }

    private companion object {
        val CENTER = Location(47.72, 18.91)
        val PLACE = LocationIqPlace(
            placeId = "1",
            osmId = "2",
            osmType = "node",
            licence = "",
            lat = CENTER.latitude,
            lon = CENTER.longitude,
            displayName = "Pilisszentkereszt, Pest",
            address = LocationIqAddress(city = "Pilisszentkereszt"),
        )
    }
}
