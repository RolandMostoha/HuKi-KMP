package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterBaseMap
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OfflineLayerMapperTest {

    @Test
    fun `Given overlay - When toOfflineRasterLayer - Then a raster one is keyed by its layer id and a vector one is null`() {
        testCases().forEach { testCase ->
            val actual = testCase.overlay.toOfflineRasterLayer()

            actual?.let { it.layerKey to it.tiles } shouldBe testCase.result
        }
    }

    @Test
    fun `Given raster base map - When toOfflineRasterLayer - Then its id is the key`() {
        val actual = RasterBaseMap.OPEN_TOPO.toOfflineRasterLayer()

        (actual.layerKey to actual.maxZoom) shouldBe ("opentopo" to 17)
    }

    @Test
    fun `Given layer deeper than zoom 17 - When toOfflineRasterLayer - Then its max zoom is 17`() {
        val actual = listOf(
            OverlayLayer.FREEMAP_HIKING.toOfflineRasterLayer(),
            RasterBaseMap.TUHU.toOfflineRasterLayer(),
        ).map { it?.maxZoom }

        actual shouldBe listOf(17, 17)
    }

    @Test
    fun `Given overlays - When toOfflineLayer - Then the vector one is a tileset and the raster ones raster`() {
        val hiking = OverlayLayer.TURISTAUTAK.toOfflineLayer()?.id
        val cycling = OverlayLayer.WAYMARKED_CYCLING.toOfflineLayer()?.id

        hiking shouldBe "tileset:turistautak"
        cycling shouldBe "raster:waymarked-cycling"
    }

    private data class TestCase(
        val overlay: OverlayLayer,
        val result: Pair<String, List<String>>?,
    )

    companion object {
        private val FREEMAP = requireNotNull(OverlayLayer.FREEMAP_HIKING.raster)

        private fun testCases() =
            listOf(
                TestCase(OverlayLayer.TURISTAUTAK, null),
                TestCase(OverlayLayer.FREEMAP_HIKING, "freemap-hiking" to FREEMAP.tiles),
            )
    }
}
