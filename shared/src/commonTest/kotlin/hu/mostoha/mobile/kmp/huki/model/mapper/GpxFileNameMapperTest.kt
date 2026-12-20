package hu.mostoha.mobile.kmp.huki.model.mapper

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class GpxFileNameMapperTest {

    @Test
    fun `Given a typed name - When mapped to a gpx file name - Then it is sanitized and gets the gpx extension`() {
        testCases().forEach { testCase ->
            val actual = testCase.input.toGpxFileName()

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given a gpx file name - When mapped to its base name - Then the extension is removed`() {
        val fileNames = listOf("Pilis.gpx", "Pilis.GPX", "Pilis", "Pilis.gpx.gpx")

        val actual = fileNames.map { it.toGpxBaseName() }

        actual shouldBe listOf("Pilis", "Pilis", "Pilis", "Pilis.gpx")
    }

    companion object {
        fun testCases() =
            listOf(
                TestCase(input = "Pilis tour", result = "Pilis tour.gpx"),
                TestCase(input = "  Pilis tour  ", result = "Pilis tour.gpx"),
                TestCase(input = "Pilis tour.gpx", result = "Pilis tour.gpx"),
                TestCase(input = "Pilis tour.GPX", result = "Pilis tour.gpx"),
                TestCase(input = "Pilis tour.gpx ", result = "Pilis tour.gpx"),
                TestCase(input = "Rám-szakadék: Dera/szurdok?", result = "Rám-szakadék Deraszurdok.gpx"),
                TestCase(input = ".hidden", result = "hidden.gpx"),
                TestCase(input = "a".repeat(120), result = "a".repeat(100) + ".gpx"),
                TestCase(input = "", result = null),
                TestCase(input = "   ", result = null),
                TestCase(input = ".gpx", result = null),
                TestCase(input = "///", result = null),
            )
    }

    data class TestCase(
        val input: String,
        val result: String?,
    )
}
