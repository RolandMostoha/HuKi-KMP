package hu.mostoha.mobile.kmp.huki.util.formatter

import dev.icerock.moko.resources.desc.ResourceFormatted
import dev.icerock.moko.resources.desc.StringDesc
import hu.mostoha.mobile.huki.shared.SharedRes
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

object RemainingTimeFormatter {

    /**
     * Formats the time left of a download, e.g. "About 3 min left", in seconds under a minute.
     */
    fun format(remaining: Duration): StringDesc {
        val time = if (remaining < 1.minutes) {
            StringDesc.ResourceFormatted(
                SharedRes.strings.offline_download_seconds,
                remaining.inWholeSeconds.coerceAtLeast(1),
            )
        } else {
            TravelTimeFormatter.formatTravelTime(remaining)
        }
        return StringDesc.ResourceFormatted(SharedRes.strings.offline_download_time_left, time)
    }
}
