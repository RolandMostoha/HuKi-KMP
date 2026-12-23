package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.JelSymbol
import hu.mostoha.mobile.kmp.huki.model.domain.TrailSymbol
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class TrailSymbolMapperTest {

    @Test
    fun `Given a jel symbol - When toTrailSymbol - Then its guide entry is returned`() {
        testCases().forEach { testCase ->
            val actual = testCase.input.toTrailSymbol()

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given the guide icons - When toTrailSymbol - Then each icon's jel maps back to its entry`() {
        val iconSymbols = TrailSymbol.entries.filter { it != TrailSymbol.STRIPE_COLORS }

        val actual = iconSymbols.map { symbol -> JelSymbol.entries.first { it.icon == symbol.iconRes }.toTrailSymbol() }

        actual shouldBe iconSymbols
    }

    data class TestCase(
        val input: JelSymbol,
        val result: TrailSymbol?,
    )

    companion object {
        fun testCases() =
            listOf(
                TestCase(input = JelSymbol.K, result = TrailSymbol.BLUE_STRIPE),
                TestCase(input = JelSymbol.P, result = TrailSymbol.RED_STRIPE),
                TestCase(input = JelSymbol.S, result = TrailSymbol.YELLOW_STRIPE),
                TestCase(input = JelSymbol.Z, result = TrailSymbol.GREEN_STRIPE),
                TestCase(input = JelSymbol.PP, result = TrailSymbol.CROSS),
                TestCase(input = JelSymbol.K3, result = TrailSymbol.TRIANGLE),
                TestCase(input = JelSymbol.SQ, result = TrailSymbol.CIRCLE),
                TestCase(input = JelSymbol.ZTMP, result = TrailSymbol.CHAPEL),
                TestCase(input = JelSymbol.ST, result = TrailSymbol.EDUCATIONAL_TRAIL),
                TestCase(input = JelSymbol.PMTB, result = TrailSymbol.BICYCLE),
                TestCase(input = JelSymbol.KM, result = TrailSymbol.MARY_WAY),
                TestCase(input = JelSymbol.LM, result = TrailSymbol.MARY_WAY),
                TestCase(input = JelSymbol.STM, result = TrailSymbol.ST_MARTIN),
                TestCase(input = JelSymbol.SMZ, result = TrailSymbol.HUNGARIAN_PILGRIM),
                TestCase(input = JelSymbol.KII, result = null),
                TestCase(input = JelSymbol.KATL, result = null),
                TestCase(input = JelSymbol.T, result = null),
            )
    }
}
