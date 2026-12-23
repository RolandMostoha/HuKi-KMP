package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.JelSymbol
import hu.mostoha.mobile.kmp.huki.model.domain.TrailRoute
import io.kotest.matchers.shouldBe
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.test.Test

class TrailRouteMapperTest {

    @Test
    fun `Given routes property - When toTrailRoutes - Then routes are mapped in order`() {
        testCases().forEach { testCase ->
            val actual = testCase.input.toTrailRoutes()

            actual shouldBe testCase.result
        }
    }

    data class TestCase(
        val input: String,
        val result: List<TrailRoute>,
    )

    companion object {
        private val blueSection = TrailRoute(
            id = 2,
            jel = "k",
            jelSymbol = JelSymbol.K,
            name = "Országos Kéktúra 11.",
            length = 22.1.kilometers,
            continuesAbroad = false,
        )

        fun testCases() =
            listOf(
                // The whole Kéktúra and its section share jel + ref: only the shorter section stays
                TestCase(
                    input = """[{"id":1,"jel":"k","name":"Országos Kéktúra","ref":"OKT","network":"nwn","km":1172.5},""" +
                        """{"id":2,"jel":"k","name":"Országos Kéktúra 11.","ref":"OKT","network":"nwn","km":22.1}]""",
                    result = listOf(blueSection),
                ),
                TestCase(
                    input = """[{"id":3,"jel":"stm","name":"Via Sancti Martini","network":"iwn","partial":true},""" +
                        """{"id":4,"jel":"xyz","ref":"X"}]""",
                    result = listOf(
                        TrailRoute(
                            id = 3,
                            jel = "stm",
                            jelSymbol = JelSymbol.STM,
                            name = "Via Sancti Martini",
                            length = null,
                            continuesAbroad = true,
                        ),
                        TrailRoute(
                            id = 4,
                            jel = "xyz",
                            jelSymbol = null,
                            name = "X",
                            length = null,
                            continuesAbroad = false,
                        ),
                    ),
                ),
                // Different routes sharing jel + ref, like neighbouring sections, both stay
                TestCase(
                    input = """[{"id":5,"jel":"s","name":"S (A – B)","ref":"S","km":22.2},""" +
                        """{"id":6,"jel":"s","name":"S (B – C)","ref":"S","km":30.0}]""",
                    result = listOf(
                        TrailRoute(
                            id = 5,
                            jel = "s",
                            jelSymbol = JelSymbol.S,
                            name = "S (A – B)",
                            length = 22.2.kilometers,
                            continuesAbroad = false,
                        ),
                        TrailRoute(
                            id = 6,
                            jel = "s",
                            jelSymbol = JelSymbol.S,
                            name = "S (B – C)",
                            length = 30.0.kilometers,
                            continuesAbroad = false,
                        ),
                    ),
                ),
                // A route without a length is never taken for the whole trail
                TestCase(
                    input = """[{"id":7,"jel":"k","name":"Országos Kéktúra 11.","ref":"OKT","km":22.1},""" +
                        """{"id":8,"jel":"k","name":"Kéktúra leágazás","ref":"OKT"}]""",
                    result = listOf(
                        blueSection.copy(id = 7),
                        TrailRoute(
                            id = 8,
                            jel = "k",
                            jelSymbol = JelSymbol.K,
                            name = "Kéktúra leágazás",
                            length = null,
                            continuesAbroad = false,
                        ),
                    ),
                ),
                TestCase(input = "not json", result = emptyList()),
                TestCase(input = "[]", result = emptyList()),
            )
    }
}
