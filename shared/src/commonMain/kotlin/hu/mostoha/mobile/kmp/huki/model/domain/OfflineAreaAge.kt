package hu.mostoha.mobile.kmp.huki.model.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/**
 * How stale an offline area's tiles are since its last full download: trails, markings and closures change by season.
 */
enum class OfflineAreaAge {
    FRESH,
    AGING,
    OLD,
    ;

    companion object {
        val AGING_AFTER = 90.days
        val OLD_AFTER = 180.days

        fun of(age: Duration): OfflineAreaAge =
            when {
                age > OLD_AFTER -> OLD
                age > AGING_AFTER -> AGING
                else -> FRESH
            }
    }
}
