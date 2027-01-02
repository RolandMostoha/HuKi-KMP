package hu.mostoha.mobile.kmp.huki.features.menu

sealed interface MenuUiEvents {
    data object ScreenViewed : MenuUiEvents
    data object BackClicked : MenuUiEvents
    data object SettingsClicked : MenuUiEvents
    data object RoutePlannerClicked : MenuUiEvents
    data object RoundTripWizardClicked : MenuUiEvents
    data object AiRoutePlannerClicked : MenuUiEvents
    data object DiscoverClicked : MenuUiEvents
    data object PlaceHistoryClicked : MenuUiEvents
    data object GpxCollectionClicked : MenuUiEvents
    data object OfflineAreasClicked : MenuUiEvents
    data object EmailClicked : MenuUiEvents
    data object LicencesClicked : MenuUiEvents

    sealed interface GuideClicked : MenuUiEvents
    data object GpxGuideClicked : GuideClicked
    data object OfflineGuideClicked : GuideClicked
    data object TrailSymbolsGuideClicked : GuideClicked
    data object QuickGuideClicked : GuideClicked

    sealed interface WebsiteClicked : MenuUiEvents
    data object PrivacyPolicyClicked : WebsiteClicked
    data object FacebookClicked : WebsiteClicked
    data object GithubClicked : WebsiteClicked
    data object SupportClicked : MenuUiEvents
}
