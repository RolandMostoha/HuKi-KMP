package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OfflineTileUrlMatcherTest {

    private val matcher = OfflineTileUrlMatcher(listOf(LAYER))

    @Test
    fun `Given tile URL - When match - Then the layer key and tile are found`() {
        testCases().forEach { testCase ->
            val actual = matcher.match(testCase.url)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given downloadable raster layers - When listed - Then Mapnik is not among them`() {
        val actual = downloadableRasterLayers().map { it.layerKey }

        actual shouldNotContain "mapnik"
    }

    private data class TestCase(
        val url: String,
        val result: Pair<String, MapTile>?,
    )

    companion object {
        private val LAYER = OfflineRasterLayer(
            layerKey = "test",
            tiles = listOf("https://a.tiles.test/o/{z}/{x}/{y}@2x.png", "https://b.tiles.test/o/{z}/{x}/{y}@2x.png"),
            minZoom = 0,
            maxZoom = 18,
        )

        private fun testCases() =
            listOf(
                TestCase("https://a.tiles.test/o/14/9056/5738@2x.png", "test" to MapTile(14, 9056, 5738)),
                TestCase("https://b.tiles.test/o/14/9056/5738@2x.png?key=1", "test" to MapTile(14, 9056, 5738)),
                TestCase("https://a.tiles.test/o/14/9056/5738.png", null),
                TestCase("https://a.tiles.test/o/14/abc/5738@2x.png", null),
                TestCase("https://a.tiles.test/o/14/9056@2x.png", null),
                TestCase("https://other.test/o/14/9056/5738@2x.png", null),
            )
    }
}
