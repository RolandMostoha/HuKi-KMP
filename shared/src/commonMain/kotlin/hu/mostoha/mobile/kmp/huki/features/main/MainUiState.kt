package hu.mostoha.mobile.kmp.huki.features.main

import hu.mostoha.mobile.kmp.huki.features.map.LandscapesUiState
import hu.mostoha.mobile.kmp.huki.features.map.MapUiState
import hu.mostoha.mobile.kmp.huki.features.map.OktUiState
import hu.mostoha.mobile.kmp.huki.model.domain.Alert
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationState
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationStatus
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerHint
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.model.domain.SupportAnimal
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.model.domain.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

data class MainUiState(
    val mapUiState: MapUiState = MapUiState.Default,
    val myLocationState: MyLocationState = MyLocationState.Default,
    val sheet: Sheet? = null,
    val isGpxLoading: Boolean = false,
    val isOktLoading: Boolean = false,
    val isMyLocationLoading: Boolean = false,
    val mapZoomControlsAlwaysVisible: Boolean = UserPreferences.DEFAULTS.mapZoomControlsVisible,
    val themeMode: ThemeMode = UserPreferences.DEFAULTS.themeMode,
    val alert: Alert? = null,
    val supporterAnimal: SupportAnimal? = null,
    val routePlannerHint: RoutePlannerHint? = null,
    /**
     * Kept after the menu closes, so its exit animation still shows the rows.
     */
    val gpxLayerMenuFiles: List<GpxFileItem> = emptyList(),
    val isGpxLayerMenuExpanded: Boolean = false,
    val unfinishedDownloads: UnfinishedDownloadsBanner? = null,
) {
    val isGpxLayerMenuVisible: Boolean
        get() = isGpxLayerMenuExpanded && gpxLayerMenuFiles.isNotEmpty() && sheet is Sheet.Layers

    val visibleRoutePlannerHint: RoutePlannerHint?
        get() = routePlannerHint.takeIf { sheet is Sheet.RoutePlanner }

    val isRoutePlannerLongPressHintVisible: Boolean
        get() = visibleRoutePlannerHint == RoutePlannerHint.LONG_PRESS

    val isFeatureOpen: Boolean
        get() = sheet != null ||
            mapUiState.gpxDetails != null ||
            mapUiState.routePlan != null ||
            mapUiState.okt != null ||
            mapUiState.landscapes != null

    val isSearchBarVisible: Boolean
        get() = !mapUiState.isGpxShown &&
            mapUiState.okt == null &&
            mapUiState.landscapes == null &&
            myLocationState.myLocationStatus != MyLocationStatus.FollowingLiveCompass

    val isZoomControlsVisible: Boolean
        get() = mapZoomControlsAlwaysVisible ||
            mapUiState.isGpxShown ||
            myLocationState.myLocationStatus == MyLocationStatus.FollowingLiveCompass

    companion object {
        val Default = MainUiState()
    }
}

/**
 * Convenience function for updating nested UI states.
 */
fun MutableStateFlow<MainUiState>.updateMapUiState(reducer: (MapUiState) -> MapUiState) {
    this.update { uiState ->
        uiState.copy(
            mapUiState = reducer(uiState.mapUiState),
        )
    }
}

/**
 * Convenience function for updating nested UI states, a no-op while OKT is not shown.
 */
fun MutableStateFlow<MainUiState>.updateOktUiState(reducer: (OktUiState) -> OktUiState) {
    updateMapUiState { mapUiState ->
        mapUiState.copy(okt = mapUiState.okt?.let(reducer))
    }
}

/**
 * Convenience function for updating nested UI states, a no-op while Landscapes are not shown.
 */
fun MutableStateFlow<MainUiState>.updateLandscapesUiState(reducer: (LandscapesUiState) -> LandscapesUiState) {
    updateMapUiState { mapUiState ->
        mapUiState.copy(landscapes = mapUiState.landscapes?.let(reducer))
    }
}

/**
 * Convenience function for updating nested UI states.
 */
fun MutableStateFlow<MainUiState>.updateMyLocationState(reducer: (MyLocationState) -> MyLocationState) {
    this.update { uiState ->
        uiState.copy(
            myLocationState = reducer(uiState.myLocationState),
        )
    }
}
