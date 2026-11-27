package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLink
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLinkStop
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class RouteLinkParserTest {

    @Test
    fun `Given shared route link text - When parsed - Then it returns the route link it describes`() {
        testCases().forEach { testCase ->
            val actual = RouteLinkParser.parse(testCase.input)

            actual shouldBe testCase.result
        }
    }

    data class TestCase(
        val input: String,
        val result: RouteLink?,
    )

    companion object {
        private val MUFLON_KO = Location(48.0575, 20.48208)
        private val HAROM_KO = Location(48.06032, 20.47315)

        private val HEREG_RET_STOP = RouteLinkStop("Hereg-rét", null)
        private val MUFLON_KO_STOP = RouteLinkStop("Muflon-kő", MUFLON_KO)
        private val HAROM_KO_STOP = RouteLinkStop("Három-kő", HAROM_KO)

        private val BUKK_ROUTE = RouteLink(
            name = "Bükk – Három-kő",
            stops = listOf(HEREG_RET_STOP, MUFLON_KO_STOP, HAROM_KO_STOP),
            isLoop = true,
        )

        fun testCases() =
            listOf(
                // Percent-encoded
                TestCase(
                    "https://huki.hu/route?v=1&name=B%C3%BCkk+%E2%80%93+H%C3%A1rom-k%C5%91&s=Hereg-r%C3%A9t" +
                        "&s=Muflon-k%C5%91%4048.0575%2C20.48208&s=H%C3%A1rom-k%C5%91@48.06032,20.47315&loop=1",
                    BUKK_ROUTE,
                ),
                // Raw accented names without spaces
                TestCase(
                    "https://huki.hu/route?v=1&name=Bükk%20–%20Három-kő&s=Hereg-rét" +
                        "&s=Muflon-kő@48.0575,20.48208&s=Három-kő@48.06032,20.47315&loop=1",
                    BUKK_ROUTE,
                ),
                // A link ends at the first whitespace, words after it on the same line stay out
                TestCase(
                    "https://huki.hu/route?v=1&s=Muflon-k%C5%91@48.0575,20.48208" +
                        "&s=H%C3%A1rom-k%C5%91@48.06032,20.47315&loop=1 Have a nice hike!",
                    RouteLink(name = null, stops = listOf(MUFLON_KO_STOP, HAROM_KO_STOP), isLoop = true),
                ),
                // Embedded in an AI answer, Markdown link included
                TestCase(
                    "Here is your route:\n[Open in HuKi](https://www.huki.hu/route/?v=1&s=Hereg-r%C3%A9t" +
                        "&s=Muflon-k%C5%91@48.0575,20.48208).\nEnjoy!",
                    RouteLink(name = null, stops = listOf(HEREG_RET_STOP, MUFLON_KO_STOP), isLoop = false),
                ),
                // Markdown link with the URL as its own text, as ChatGPT copies a plain clickable link
                TestCase(
                    "[https://huki.hu/route?v=1&s=Muflon-k%C5%91@48.0575,20.48208&s=H%C3%A1rom-k%C5%91@48.06032,20.47315]" +
                        "(https://huki.hu/route?v=1&s=Muflon-k%C5%91@48.0575,20.48208&s=H%C3%A1rom-k%C5%91@48.06032,20.47315)",
                    RouteLink(name = null, stops = listOf(MUFLON_KO_STOP, HAROM_KO_STOP), isLoop = false),
                ),
                // Copied from ChatGPT, with the zero-width characters it wraps long links with
                TestCase(
                    "https://huki.hu/route?v=1&s=Muflon-k%C5%⁠￼91@48.0575,20.48208" +
                        "&s=H%C3%A1rom-k%C5%91@48.06032,20.47315&loop=1⁠￼",
                    RouteLink(name = null, stops = listOf(MUFLON_KO_STOP, HAROM_KO_STOP), isLoop = true),
                ),
                // A name may contain commas, the coordinates follow the last @
                TestCase(
                    "https://huki.hu/route?s=R%C3%A9p%C3%A1shuta%2C%20buszfordul%C3%B3@48.0575,20.48208&s=Három-kő",
                    RouteLink(
                        name = null,
                        stops = listOf(
                            RouteLinkStop("Répáshuta, buszforduló", MUFLON_KO),
                            RouteLinkStop("Három-kő", null),
                        ),
                        isLoop = false,
                    ),
                ),
                // Missing version is tolerated, coordinate-only stops, loop=true
                TestCase(
                    "https://huki.hu/route?s=48.0575,20.48208&s=Három-kő&loop=true",
                    RouteLink(
                        name = null,
                        stops = listOf(RouteLinkStop(null, MUFLON_KO), RouteLinkStop("Három-kő", null)),
                        isLoop = true,
                    ),
                ),
                // Invalid coordinates keep the name only
                TestCase(
                    "https://huki.hu/route?v=1&s=Hereg-rét@91,20.4&s=Muflon-kő@48.0575,20.48208",
                    RouteLink(name = null, stops = listOf(HEREG_RET_STOP, MUFLON_KO_STOP), isLoop = false),
                ),
                // Malformed percent-encoding is read as it is
                TestCase(
                    "https://huki.hu/route?v=1&s=100%&s=Három-kő",
                    RouteLink(
                        name = null,
                        stops = listOf(RouteLinkStop("100%", null), RouteLinkStop("Három-kő", null)),
                        isLoop = false,
                    ),
                ),
                // Unsupported
                TestCase("https://huki.hu/route?v=2&s=Hereg-rét&s=Három-kő", null),
                TestCase("https://huki.hu/route?v=1&s=Hereg-rét", null),
                TestCase("https://huki.hu/route?v=1&s=&s=48.0575", null),
                TestCase("https://huki.hu/routes?v=1&s=Hereg-rét&s=Három-kő", null),
                TestCase("https://example.com/route?v=1&s=Hereg-rét&s=Három-kő", null),
                TestCase("https://huki.hu/place?lat=47.7136&lon=18.4507", null),
                TestCase("See you at the trailhead!", null),
            )
    }
}
