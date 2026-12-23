package hu.mostoha.mobile.kmp.huki.model.domain

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class HikingLayerSettingsTest {

    @Test
    fun `Given factor - When coerced - Then it is clamped and rounded to the slider steps`() {
        testCases().forEach { testCase ->
            val actual = HikingLayerSettings.coerceFactor(testCase.input)

            actual shouldBe testCase.result
        }
    }

    companion object {
        fun testCases() =
            listOf(
                TestCase(input = 1f, result = 1f),
                TestCase(input = 1.1f, result = 1f),
                TestCase(input = 1.4f, result = 1.5f),
                TestCase(input = 0.5f, result = 0.75f),
                TestCase(input = 3f, result = 2f),
            )
    }

    data class TestCase(
        val input: Float,
        val result: Float,
    )
}
