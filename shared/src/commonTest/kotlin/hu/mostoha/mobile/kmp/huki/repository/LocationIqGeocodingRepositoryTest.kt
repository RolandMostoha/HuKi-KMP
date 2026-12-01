package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.network.createHttpClient
import hu.mostoha.mobile.kmp.huki.service.FakeCrashlyticsService
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class LocationIqGeocodingRepositoryTest {

    private var requestParameters: Parameters? = null

    @Test
    fun `Given a search text - When autocomplete - Then it searches Hungary and its region`() {
        runTest {
            repository().autocomplete("Rysy")

            requestParameters?.get("q") shouldBe "Rysy"
            requestParameters?.get("countrycodes") shouldBe "hu,at,sk,ua,ro,rs,hr,si,pl,cz"
        }
    }

    @Test
    fun `Given a search text - When autocomplete - Then Hungary ranks first without bounding the results`() {
        runTest {
            repository().autocomplete("Rysy")

            requestParameters?.get("viewbox") shouldBe "22.897,48.585,16.114,45.737"
            requestParameters?.get("bounded").shouldBeNull()
        }
    }

    private fun repository(): LocationIqGeocodingRepository {
        val engine = MockEngine { request ->
            requestParameters = request.url.parameters
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        return LocationIqGeocodingRepository(
            httpClient = createHttpClient(engine),
            crashlyticsService = FakeCrashlyticsService(),
        )
    }
}
