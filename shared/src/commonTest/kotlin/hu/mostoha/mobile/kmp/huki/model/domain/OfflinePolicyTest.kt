package hu.mostoha.mobile.kmp.huki.model.domain

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OfflinePolicyTest {

    @Test
    fun `Given base layer - When offlinePolicy - Then Mapbox layers use the tile store and only Mapnik is prohibited`() {
        baseLayerTestCases().forEach { testCase ->
            val actual = testCase.input.offlinePolicy

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given overlay - When offlinePolicy - Then the vector one uses the tile store and the raster ones are allowed`() {
        OverlayLayer.entries.forEach { overlay ->
            val actual = overlay.offlinePolicy

            actual shouldBe if (overlay.raster == null) OfflinePolicy.MAPBOX_TILESTORE else OfflinePolicy.ALLOWED
        }
    }

    @Test
    fun `Given offline policy - When isDownloadable - Then only prohibited is not downloadable`() {
        downloadableTestCases().forEach { testCase ->
            val actual = testCase.input.isDownloadable

            actual shouldBe testCase.result
        }
    }

    private data class TestCase<I, R>(
        val input: I,
        val result: R,
    )

    companion object {
        private fun baseLayerTestCases() =
            listOf(
                TestCase(input = BaseLayer.OUTDOORS, result = OfflinePolicy.MAPBOX_TILESTORE),
                TestCase(input = BaseLayer.CITY, result = OfflinePolicy.MAPBOX_TILESTORE),
                TestCase(input = BaseLayer.SATELLITE, result = OfflinePolicy.MAPBOX_TILESTORE),
                TestCase(input = BaseLayer.TUHU, result = OfflinePolicy.ALLOWED),
                TestCase(input = BaseLayer.MAPNIK, result = OfflinePolicy.PROHIBITED),
                TestCase(input = BaseLayer.OPEN_TOPO, result = OfflinePolicy.ALLOWED),
            )

        private fun downloadableTestCases() =
            listOf(
                TestCase(input = OfflinePolicy.MAPBOX_TILESTORE, result = true),
                TestCase(input = OfflinePolicy.ALLOWED, result = true),
                TestCase(input = OfflinePolicy.PROHIBITED, result = false),
            )
    }
}
