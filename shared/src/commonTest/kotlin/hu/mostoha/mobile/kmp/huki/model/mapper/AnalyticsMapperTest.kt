package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineAnalyticsLayer
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOrigin
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOutcome
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLayerOutcome
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLimitHit
import hu.mostoha.mobile.kmp.huki.model.analytics.SupporterLevel
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.domain.SupportAnimal
import hu.mostoha.mobile.kmp.huki.model.domain.SupporterState
import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch
import kotlin.test.Test

class AnalyticsMapperTest {

    @Test
    fun `Given supporter states - When mapped - Then the supporter level is returned`() {
        testCases().forEach { testCase ->
            val actual = testCase.input.toSupporterLevel()

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given every downloadable layer - When mapped - Then each has a known analytics layer`() {
        val layerIds = downloadableRasterLayers().map { OfflineLayer.Raster(it).id } +
            OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS).id + OfflineLayer.MapboxTileset(OverlayLayer.TURISTAUTAK).id

        val actual = layerIds.map { it.toOfflineAnalyticsLayer() }

        actual shouldNotContain OfflineAnalyticsLayer.OTHER
    }

    @Test
    fun `Given layer progress - When mapped - Then its outcome is returned`() {
        layerOutcomeTestCases().forEach { testCase ->
            val actual = testCase.input.toOfflineLayerOutcome()

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given every offline event - When named - Then the name is a valid GA4 event name`() {
        val events = OfflineDownloadOutcome.entries.flatMap { outcome ->
            OfflineDownloadOrigin.entries.map { AnalyticsEvent.OfflineDownloadFinished(outcome, it, 0, 0, 0) }
        } + OfflineAnalyticsLayer.entries.flatMap { layer ->
            OfflineLayerOutcome.entries.map { AnalyticsEvent.OfflineLayerFinished(layer, it, 0, 0) }
        } + OfflineLimitHit.entries.map { AnalyticsEvent.OfflineLimitReached(it) }

        events.forEach { event ->
            event.name shouldMatch GA4_EVENT_NAME
        }
    }

    private data class TestCase<I, R>(
        val input: I,
        val result: R,
    )

    companion object {
        private val GA4_EVENT_NAME = Regex("[a-z][a-z0-9_]{0,39}")

        private fun layerOutcomeTestCases() =
            listOf(
                TestCase(OfflineLayerProgress(completed = 10, total = 10, isFinished = true), OfflineLayerOutcome.COMPLETE),
                TestCase(
                    OfflineLayerProgress(completed = 8, total = 10, failed = 2, isFinished = true),
                    OfflineLayerOutcome.INCOMPLETE,
                ),
                TestCase(
                    OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.RATE_LIMITED),
                    OfflineLayerOutcome.RATE_LIMITED,
                ),
                TestCase(
                    OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.REFUSED),
                    OfflineLayerOutcome.REFUSED,
                ),
                TestCase(
                    OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED),
                    OfflineLayerOutcome.MAPBOX_LIMIT,
                ),
                TestCase(
                    OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.NO_CONNECTION),
                    OfflineLayerOutcome.NO_CONNECTION,
                ),
                TestCase(
                    OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.DISK_FULL),
                    OfflineLayerOutcome.DISK_FULL,
                ),
                TestCase(
                    OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.OTHER),
                    OfflineLayerOutcome.ERROR,
                ),
            )

        private fun testCases() =
            listOf(
                TestCase(input = SupporterState(), result = SupporterLevel.NONE),
                TestCase(
                    input = SupporterState(oneTimePurchaseCounts = mapOf(SupportAnimal.OWL to 2)),
                    result = SupporterLevel.ONE_TIME,
                ),
                TestCase(
                    input = SupporterState(activeSubscriptions = setOf(SupportAnimal.DEER)),
                    result = SupporterLevel.RECURRING,
                ),
                TestCase(
                    input = SupporterState(
                        activeSubscriptions = setOf(SupportAnimal.DEER),
                        oneTimePurchaseCounts = mapOf(SupportAnimal.OWL to 1),
                    ),
                    result = SupporterLevel.RECURRING,
                ),
            )
    }
}
