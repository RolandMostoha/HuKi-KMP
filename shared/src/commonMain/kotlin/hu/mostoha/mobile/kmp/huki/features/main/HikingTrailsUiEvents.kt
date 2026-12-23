package hu.mostoha.mobile.kmp.huki.features.main

sealed interface HikingTrailsUiEvents : MainUiEvents {
    /**
     * The `routes` property of the tapped hiking layer line.
     */
    data class HikingTrailClicked(val routesJson: String) : HikingTrailsUiEvents

    data class HikingTrailRouteClicked(val routeId: Long) : HikingTrailsUiEvents

    data object HikingTrailSymbolClicked : HikingTrailsUiEvents

    /**
     * Unlike a swipe dismiss, closing drops the selected route's highlight too.
     */
    data object HikingTrailsCloseClicked : HikingTrailsUiEvents
}
