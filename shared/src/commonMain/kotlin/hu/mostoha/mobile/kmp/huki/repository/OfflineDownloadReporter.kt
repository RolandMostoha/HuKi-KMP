package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineAnalyticsLayer
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOrigin
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOutcome
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLayerOutcome
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineAnalyticsLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineLayerOutcome
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.CrashlyticsService
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Reports how offline downloads end: one event per download and per layer, and a non-fatal when a tile server stops
 * one, since a refusal can turn into a block for every user. Analytics counts every stop: the non-fatal comes once per
 * server and outcome in a process, retries of a blocked server would only repeat it.
 *
 * A download's duration runs from its first start in this process, pauses (offline, in the background) included.
 */
class OfflineDownloadReporter(
    private val analyticsService: AnalyticsService,
    private val crashlyticsService: CrashlyticsService,
    private val clock: Clock,
) {
    private val startedAt = mutableMapOf<String, Instant>()
    private val reportedServerStops = mutableSetOf<Pair<OfflineAnalyticsLayer, OfflineLayerOutcome>>()

    fun started(areaId: String) {
        startedAt.getOrPut(areaId) { clock.now() }
    }

    fun finished(areaId: String, origin: OfflineDownloadOrigin, progress: OfflineDownloadProgress) {
        val outcome = if (progress.isComplete) OfflineDownloadOutcome.COMPLETE else OfflineDownloadOutcome.INCOMPLETE
        logDownload(areaId, outcome, origin, progress)
        progress.layers.forEach { (layerId, layer) ->
            val analyticsLayer = layerId.toOfflineAnalyticsLayer()
            val layerOutcome = layer.toOfflineLayerOutcome()
            analyticsService.logEvent(
                AnalyticsEvent.OfflineLayerFinished(analyticsLayer, layerOutcome, layer.completed, layer.failed),
            )
            val summary = "${analyticsLayer.value} ${layerOutcome.value}: " +
                "${layer.completed} of ${layer.total}, ${layer.failed} failed"
            crashlyticsService.log("offline: $summary")
            val isServerStop = layer.error == OfflineDownloadError.REFUSED ||
                layer.error == OfflineDownloadError.RATE_LIMITED
            if (isServerStop && reportedServerStops.add(analyticsLayer to layerOutcome)) {
                crashlyticsService.recordException(OfflineTileServerException(summary))
            }
        }
    }

    fun cancelled(areaId: String, origin: OfflineDownloadOrigin, progress: OfflineDownloadProgress?) {
        // A download that finished just before the cancel is already reported
        if (areaId !in startedAt) return
        logDownload(areaId, OfflineDownloadOutcome.CANCELLED, origin, progress)
    }

    /**
     * A download that failed outside its layers, e.g. its area could not be stored.
     */
    fun failed(
        areaId: String,
        origin: OfflineDownloadOrigin,
        progress: OfflineDownloadProgress?,
        cause: Throwable,
    ) {
        crashlyticsService.recordException(cause)
        logDownload(areaId, OfflineDownloadOutcome.INCOMPLETE, origin, progress)
    }

    private fun logDownload(
        areaId: String,
        outcome: OfflineDownloadOutcome,
        origin: OfflineDownloadOrigin,
        progress: OfflineDownloadProgress?,
    ) {
        val duration = startedAt.remove(areaId)?.let { clock.now() - it }
        analyticsService.logEvent(
            AnalyticsEvent.OfflineDownloadFinished(
                outcome = outcome,
                origin = origin,
                sizeMegabytes = (progress?.downloadedBytes ?: 0L) / BYTES_PER_MEGABYTE,
                durationSeconds = duration?.inWholeSeconds ?: 0L,
                failedTiles = progress?.layers?.values?.sumOf { it.failed } ?: 0L,
            ),
        )
    }

    private companion object {
        const val BYTES_PER_MEGABYTE = 1_000_000L
    }
}

/**
 * A tile server refused or rate limited an offline download.
 */
class OfflineTileServerException(message: String) : Exception(message)
