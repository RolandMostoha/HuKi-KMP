package hu.mostoha.mobile.kmp.huki.util.formatter

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class FileSizeFormatterTest {

    @Test
    fun `Given byte count - When formatSize - Then it is shown in the largest fitting unit`() {
        testCases().forEach { testCase ->
            val actual = FileSizeFormatter.formatSize(testCase.input)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given byte count - When formatEstimate - Then it is rounded to two digits and marked approximate`() {
        estimateTestCases().forEach { testCase ->
            val actual = FileSizeFormatter.formatEstimate(testCase.input)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given same unit - When formatSizeProgress - Then the unit is shown once`() {
        val actual = FileSizeFormatter.formatSizeProgress(6 * MB, 18 * MB)

        actual shouldBe "6 / 18 MB"
    }

    @Test
    fun `Given different units - When formatSizeProgress - Then both units are shown`() {
        val actual = FileSizeFormatter.formatSizeProgress(850 * KB, 18 * MB)

        actual shouldBe "850 KB / 18 MB"
    }

    private data class TestCase(
        val input: Long,
        val result: String,
    )

    private companion object {
        const val KB = 1024L
        const val MB = 1024L * KB

        fun testCases() =
            listOf(
                TestCase(input = 0, result = "0 KB"),
                TestCase(input = 850 * KB, result = "850 KB"),
                TestCase(input = 12 * MB + 410 * KB, result = "12.4 MB"),
                TestCase(input = 15 * MB, result = "15 MB"),
                TestCase(input = 230 * MB + 400 * KB, result = "230 MB"),
                TestCase(input = 1229 * MB, result = "1.2 GB"),
            )

        fun estimateTestCases() =
            listOf(
                TestCase(input = 0, result = "~0 KB"),
                TestCase(input = 22 * KB, result = "~22 KB"),
                TestCase(input = 854 * KB, result = "~850 KB"),
                TestCase(input = 8 * MB + 460 * KB, result = "~8.4 MB"),
                TestCase(input = 76 * MB + 300 * KB, result = "~76 MB"),
                TestCase(input = 144 * MB, result = "~140 MB"),
                TestCase(input = 1229 * MB, result = "~1.2 GB"),
            )
    }
}
