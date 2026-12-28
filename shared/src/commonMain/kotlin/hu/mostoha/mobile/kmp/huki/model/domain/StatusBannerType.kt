package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * Colours a status banner's icon with the matching status colour; [NEUTRAL] keeps it white.
 */
enum class StatusBannerType {
    NEUTRAL,
    WARNING,
    SUCCESS,
    INFO,
    ERROR,
}
