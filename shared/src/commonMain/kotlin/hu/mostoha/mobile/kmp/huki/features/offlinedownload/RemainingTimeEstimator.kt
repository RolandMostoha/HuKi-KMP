package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The time left of a download: its layers download side by side at their own pace, so it ends with the slowest one.
 * Each layer's pace is its average since this estimator first saw it, so a sheet opened on a running download starts
 * measuring from there.
 */
class RemainingTimeEstimator(private val clock: Clock) {

    private var downloadId: String? = null
    private val baselines = mutableMapOf<String, Baseline>()

    /**
     * The slowest of the unfinished layers, by layer id. Null until every one ran long enough for a steady pace.
     */
    fun remaining(downloadId: String, unfinishedLayers: Map<String, Float>): Duration? {
        if (downloadId != this.downloadId) reset()
        this.downloadId = downloadId
        val now = clock.now()
        val estimates = unfinishedLayers.map { (layerId, fraction) ->
            val start = baselines[layerId]?.takeIf { fraction >= it.fraction }
                ?: Baseline(now, fraction).also { baselines[layerId] = it }
            val elapsed = now - start.time
            val progress = fraction - start.fraction
            if (elapsed < MIN_ELAPSED ||
                progress < MIN_PROGRESS
            ) {
                null
            } else {
                elapsed * ((1f - fraction) / progress).toDouble()
            }
        }
        return if (estimates.any { it == null }) null else estimates.filterNotNull().maxOrNull()
    }

    /**
     * Forgets the pace, e.g. when a download stopped: the time it was stopped must not slow its pace.
     */
    fun reset() {
        downloadId = null
        baselines.clear()
    }

    private data class Baseline(
        val time: Instant,
        val fraction: Float,
    )

    private companion object {
        val MIN_ELAPSED = 3.seconds
        const val MIN_PROGRESS = 0.02f
    }
}
