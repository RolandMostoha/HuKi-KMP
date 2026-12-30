package hu.mostoha.mobile.kmp.huki.util

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class TileUserAgentPolicyTest {

    @Test
    fun `Given tile request - When User-Agent is applied - Then only third-party tile requests carry HuKi's`() {
        testCases().forEach { testCase ->
            val actual = TileUserAgentPolicy.headersWithUserAgent(url = testCase.url, headers = testCase.headers)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given offline User-Agent - When compared to the map's - Then only the product name differs`() {
        val actual = TileUserAgentPolicy.offlineUserAgent

        actual shouldBe TileUserAgentPolicy.userAgent.replaceFirst("HuKi/", "HuKi-O/")
    }

    companion object {
        private val USER_AGENT = TileUserAgentPolicy.userAgent
        private val REQUEST_HEADERS = mapOf("if-none-match" to "\"52b-65e6d6ccbb680\"")

        fun testCases() =
            listOf(
                TestCase(
                    url = "https://tile.waymarkedtrails.org/cycling/14/9108/5614.png",
                    headers = REQUEST_HEADERS,
                    result = REQUEST_HEADERS + ("user-agent" to USER_AGENT),
                ),
                TestCase(
                    url = "https://outdoor.tiles.freemap.sk/o/hiking/14/9108/5614",
                    headers = emptyMap(),
                    result = mapOf("user-agent" to USER_AGENT),
                ),
                TestCase(
                    url = "https://outdoor.tiles.freemap.sk/o/hiking/13/4554/2807@2x",
                    headers = emptyMap(),
                    result = mapOf("user-agent" to USER_AGENT),
                ),
                TestCase(
                    url = "https://tile.waymarkedtrails.org/cycling/15/18011/11536.png",
                    headers = mapOf("User-Agent" to "MapboxCommon/24.29.1"),
                    result = mapOf("user-agent" to USER_AGENT),
                ),
                TestCase(
                    url = "https://c.map.turistautak.hu/tiles/turistautak/15/18011/11536.png",
                    headers = emptyMap(),
                    result = mapOf("user-agent" to USER_AGENT),
                ),
                TestCase(
                    url = "https://tile.openstreetmap.org/15/18011/11536.png",
                    headers = emptyMap(),
                    result = mapOf("user-agent" to USER_AGENT),
                ),
                TestCase(
                    url = "https://a.tile.opentopomap.org/15/18011/11536.png",
                    headers = REQUEST_HEADERS,
                    result = REQUEST_HEADERS + ("user-agent" to USER_AGENT),
                ),
                TestCase(
                    url = "https://api.mapbox.com/v4/mapbox.mapbox-streets-v8/15/18011/11536.vector.pbf",
                    headers = REQUEST_HEADERS,
                    result = null,
                ),
                TestCase(
                    url = "https://tile.waymarkedtrails.org/hiking/15/18011/11536.png",
                    headers = REQUEST_HEADERS,
                    result = null,
                ),
            )
    }

    data class TestCase(
        val url: String,
        val headers: Map<String, String>,
        val result: Map<String, String>?,
    )
}
