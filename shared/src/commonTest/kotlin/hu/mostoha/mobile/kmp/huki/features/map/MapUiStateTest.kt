package hu.mostoha.mobile.kmp.huki.features.map

import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class MapUiStateTest {

    @Test
    fun `Given overlay flags - When visibleOverlays - Then overlays come in drawing order`() {
        testCases().forEach { testCase ->
            val actual = testCase.input.visibleOverlays

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given stored Freemap tiles - When the tile scale changes - Then both scales draw them`() {
        val url = "file:///tiles/freemap-hiking/{z}/{x}/{y}"

        val actual = MapTileScale.entries.map { tileScale ->
            MapUiState(
                hikingLayerVisible = false,
                freemapLayerVisible = true,
                tileScale = tileScale,
                offlineTileUrls = mapOf("freemap-hiking" to url),
            ).offlineOverlayTileUrls
        }

        actual shouldBe listOf(mapOf("freemap-hiking" to url), mapOf("freemap-hiking-512" to url))
    }

    data class TestCase(
        val input: MapUiState,
        val result: List<OverlayLayer>,
    )

    companion object {
        private val LANDSCAPES = LandscapesUiState(
            landscapes = emptyList(),
            outlinesGeoJson = "{}",
            labelsGeoJson = "{}",
            hungaryMaskGeoJson = "{}",
        )

        fun testCases() =
            listOf(
                TestCase(
                    input = MapUiState(hikingLayerVisible = false, bikeLayerVisible = false),
                    result = emptyList(),
                ),
                TestCase(
                    input = MapUiState(hikingLayerVisible = true, bikeLayerVisible = false),
                    result = listOf(OverlayLayer.TURISTAUTAK),
                ),
                TestCase(
                    input = MapUiState(hikingLayerVisible = true, bikeLayerVisible = true),
                    result = listOf(OverlayLayer.TURISTAUTAK, OverlayLayer.WAYMARKED_CYCLING),
                ),
                TestCase(
                    input = MapUiState(hikingLayerVisible = false, bikeLayerVisible = true),
                    result = listOf(OverlayLayer.WAYMARKED_CYCLING),
                ),
                TestCase(
                    input = MapUiState(hikingLayerVisible = false, bikeLayerVisible = true, landscapes = LANDSCAPES),
                    result = emptyList(),
                ),
                TestCase(
                    input = MapUiState(hikingLayerVisible = false, freemapLayerVisible = true),
                    result = listOf(OverlayLayer.FREEMAP_HIKING),
                ),
                TestCase(
                    input = MapUiState(hikingLayerVisible = true, bikeLayerVisible = true, freemapLayerVisible = true),
                    result = listOf(OverlayLayer.FREEMAP_HIKING, OverlayLayer.TURISTAUTAK, OverlayLayer.WAYMARKED_CYCLING),
                ),
                TestCase(
                    input = MapUiState(hikingLayerVisible = false, freemapLayerVisible = true, landscapes = LANDSCAPES),
                    result = emptyList(),
                ),
            )
    }
}
