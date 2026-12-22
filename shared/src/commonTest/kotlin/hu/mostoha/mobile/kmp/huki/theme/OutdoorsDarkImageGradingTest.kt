package hu.mostoha.mobile.kmp.huki.theme

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OutdoorsDarkImageGradingTest {

    @Test
    fun `Given sign colour - When pre-graded - Then the colour the dark theme grades into it is returned`() {
        testCases().forEach { testCase ->
            val actual = OutdoorsDarkImageGrading.preGrade(testCase.argb)

            actual shouldBe testCase.result
        }
    }

    companion object {
        fun testCases() =
            listOf(
                TestCase(argb = 0xFFFFFFFF.toInt(), result = 0xFF000000.toInt()),
                TestCase(argb = 0xFF000000.toInt(), result = 0xFFFFFAFA.toInt()),
                TestCase(argb = 0x80FFFFFF.toInt(), result = 0x80000000.toInt()),
            )
    }

    data class TestCase(
        val argb: Int,
        val result: Int,
    )
}
