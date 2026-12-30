package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOrigin
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOutcome
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import hu.mostoha.mobile.kmp.huki.service.FakeCrashlyticsService
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class OfflineDownloadReporterTest {

    private val analyticsService = FakeAnalyticsService()
    private val crashlyticsService = FakeCrashlyticsService()
    private val clock = MutableClock()
    private val reporter = OfflineDownloadReporter(analyticsService, crashlyticsService, clock)

    @Test
    fun `Given a download started and paused - When it finishes - Then its size failures and whole duration are reported`() {
        reporter.started(AREA_ID)
        clock.now += 3.minutes
        reporter.started(AREA_ID)
        clock.now += 2.minutes

        reporter.finished(AREA_ID, OfflineDownloadOrigin.GPX, PROGRESS)

        analyticsService.loggedEvents.first() shouldBe AnalyticsEvent.OfflineDownloadFinished(
            outcome = OfflineDownloadOutcome.INCOMPLETE,
            origin = OfflineDownloadOrigin.GPX,
            sizeMegabytes = 12,
            durationSeconds = 300,
            failedTiles = 4,
        )
    }

    @Test
    fun `Given a download that just finished - When it is cancelled - Then only its finish is reported`() {
        reporter.started(AREA_ID)
        reporter.finished(AREA_ID, OfflineDownloadOrigin.GPX, PROGRESS)

        reporter.cancelled(AREA_ID, OfflineDownloadOrigin.GPX, PROGRESS)

        analyticsService.loggedEvents.count { it is AnalyticsEvent.OfflineDownloadFinished } shouldBe 1
    }

    @Test
    fun `Given a finished layer - When reported - Then a breadcrumb describes it`() {
        reporter.finished(AREA_ID, OfflineDownloadOrigin.AREA, PROGRESS)

        crashlyticsService.logs shouldBe listOf("offline: hiking incomplete: 96 of 100, 4 failed")
    }

    @Test
    fun `Given a refusing server - When downloads keep stopping on it - Then the non-fatal is recorded once`() {
        val refused = OfflineDownloadProgress(
            mapOf("raster:opentopo" to OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.REFUSED)),
        )

        repeat(3) { reporter.finished("area-$it", OfflineDownloadOrigin.GPX, refused) }

        crashlyticsService.recordedExceptions.size shouldBe 1
        analyticsService.loggedEvents.count { it.name == "offline_layer_opentopo_refused" } shouldBe 3
    }

    @Test
    fun `Given two servers stopping - When reported - Then each gets its own non-fatal`() {
        val stopped = OfflineDownloadProgress(
            mapOf(
                "raster:opentopo" to OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.REFUSED),
                "raster:tuhu" to OfflineLayerProgress(isFinished = true, error = OfflineDownloadError.RATE_LIMITED),
            ),
        )

        reporter.finished(AREA_ID, OfflineDownloadOrigin.GPX, stopped)

        crashlyticsService.recordedExceptions.map { it.message } shouldBe listOf(
            "opentopo refused: 0 of 0, 0 failed",
            "tuhu rate_limited: 0 of 0, 0 failed",
        )
    }

    private class MutableClock : Clock {
        var now: Instant = Instant.fromEpochMilliseconds(1_765_000_000_000)

        override fun now(): Instant = now
    }

    private companion object {
        const val AREA_ID = "area-1"
        val PROGRESS = OfflineDownloadProgress(
            mapOf(
                "tileset:turistautak" to OfflineLayerProgress(
                    completed = 96,
                    total = 100,
                    failed = 4,
                    downloadedBytes = 12_400_000,
                    isFinished = true,
                ),
            ),
        )
    }
}
