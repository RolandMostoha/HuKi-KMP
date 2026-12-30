package hu.mostoha.mobile.kmp.huki.features.offlineguide

sealed interface OfflineGuideUiEvents {
    data object ScreenViewed : OfflineGuideUiEvents
}
