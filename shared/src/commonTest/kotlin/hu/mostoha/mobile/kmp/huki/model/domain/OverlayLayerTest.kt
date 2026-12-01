package hu.mostoha.mobile.kmp.huki.model.domain

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OverlayLayerTest {

    @Test
    fun `Given overlays and tile scales - When scaled - Then large doubles the tile size and uses the sharper tiles if any`() {
        testCases().forEach { testCase ->
            val actual = ScaledOverlay(
                tileSize = testCase.overlay.scaledTileSize(testCase.tileScale),
                tiles = testCase.overlay.scaledTiles(testCase.tileScale),
                sourceId = testCase.overlay.sourceId(testCase.tileScale),
            )

            actual shouldBe testCase.result
        }
    }

    private data class ScaledOverlay(
        val tileSize: Long,
        val tiles: List<String>,
        val sourceId: String,
    )

    private data class TestCase(
        val overlay: OverlayLayer,
        val tileScale: MapTileScale,
        val result: ScaledOverlay,
    )

    companion object {
        private const val FREEMAP_2X = "https://outdoor.tiles.freemap.sk/o/hiking/{z}/{x}/{y}@2x"
        private const val FREEMAP_4X = "https://outdoor.tiles.freemap.sk/o/hiking/{z}/{x}/{y}@4x"

        private fun testCases() =
            listOf(
                TestCase(
                    overlay = OverlayLayer.FREEMAP_HIKING,
                    tileScale = MapTileScale.NORMAL,
                    result = ScaledOverlay(tileSize = 256, tiles = listOf(FREEMAP_2X), sourceId = "freemap-hiking"),
                ),
                TestCase(
                    overlay = OverlayLayer.FREEMAP_HIKING,
                    tileScale = MapTileScale.LARGE,
                    result = ScaledOverlay(tileSize = 512, tiles = listOf(FREEMAP_4X), sourceId = "freemap-hiking-512"),
                ),
                TestCase(
                    overlay = OverlayLayer.TURISTAUTAK,
                    tileScale = MapTileScale.NORMAL,
                    result = ScaledOverlay(
                        tileSize = 256,
                        tiles = OverlayLayer.TURISTAUTAK.tiles,
                        sourceId = "turistautak",
                    ),
                ),
                TestCase(
                    overlay = OverlayLayer.TURISTAUTAK,
                    tileScale = MapTileScale.LARGE,
                    result = ScaledOverlay(
                        tileSize = 512,
                        tiles = OverlayLayer.TURISTAUTAK.tiles,
                        sourceId = "turistautak-512",
                    ),
                ),
            )
    }
}
