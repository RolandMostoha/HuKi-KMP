package hu.mostoha.mobile.kmp.huki.model.domain

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class RasterBaseMapTest {

    @Test
    fun `Given tile scales - When tileSize - Then the base size is multiplied by the scale`() {
        testCases().forEach { testCase ->
            val actual = RasterBaseMap.TUHU.tileSize(testCase.input)

            actual shouldBe testCase.result
        }
    }

    private data class TestCase(
        val input: MapTileScale,
        val result: Long,
    )

    companion object {
        private fun testCases() =
            listOf(
                TestCase(input = MapTileScale.NORMAL, result = 256),
                TestCase(input = MapTileScale.LARGE, result = 512),
            )
    }
}
