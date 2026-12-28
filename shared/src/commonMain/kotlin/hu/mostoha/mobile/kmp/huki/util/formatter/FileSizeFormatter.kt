package hu.mostoha.mobile.kmp.huki.util.formatter

import kotlin.math.round
import kotlin.math.roundToLong

object FileSizeFormatter {

    private const val KILOBYTE = 1024.0
    private const val MEGABYTE = KILOBYTE * 1024
    private const val GIGABYTE = MEGABYTE * 1024
    private const val WHOLE_THRESHOLD = 100.0
    private const val TWO_DIGIT_STEP = 10.0

    /**
     * One decimal below 100 of a unit, e.g. `850 KB`, `12.4 MB`, `230 MB`, `1.2 GB`.
     */
    fun formatSize(bytes: Long): String =
        when {
            bytes >= GIGABYTE -> "${format(bytes / GIGABYTE)} GB"
            bytes >= MEGABYTE -> "${format(bytes / MEGABYTE)} MB"
            else -> "${(bytes / KILOBYTE).roundToLong()} KB"
        }

    /**
     * Rounded to two digits, as an estimate is only an average, e.g. `~850 KB`, `~8.5 MB`, `~150 MB`.
     */
    fun formatEstimate(bytes: Long): String {
        val unit = when {
            bytes >= GIGABYTE -> GIGABYTE
            bytes >= MEGABYTE -> MEGABYTE
            else -> KILOBYTE
        }
        val value = bytes / unit
        val step = when {
            value >= WHOLE_THRESHOLD -> TWO_DIGIT_STEP
            value >= TWO_DIGIT_STEP || unit == KILOBYTE -> 1.0
            else -> 1 / TWO_DIGIT_STEP
        }
        return "~${formatSize((round(value / step) * step * unit).roundToLong())}"
    }

    /**
     * The unit once when both share it, e.g. `6 / 18 MB`, `850 KB / 1.2 MB`.
     */
    fun formatSizeProgress(bytes: Long, totalBytes: Long): String {
        val size = formatSize(bytes)
        val total = formatSize(totalBytes)
        val isSameUnit = size.substringAfter(' ') == total.substringAfter(' ')
        return "${if (isSameUnit) size.substringBefore(' ') else size} / $total"
    }

    private fun format(value: Double): String {
        if (value >= WHOLE_THRESHOLD) return value.roundToLong().toString()

        val rounded = round(value * 10) / 10
        return if (rounded % 1.0 == 0.0) rounded.roundToLong().toString() else rounded.toString()
    }
}
