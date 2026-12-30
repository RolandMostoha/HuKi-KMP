package hu.mostoha.mobile.kmp.huki.features.offlineareas

import hu.mostoha.mobile.kmp.huki.features.main.UiEffect

sealed interface OfflineAreasUiEffects : UiEffect {
    data object NavigateBack : OfflineAreasUiEffects
    data class OpenArea(val gpxFileUri: String) : OfflineAreasUiEffects
    data class OpenManualArea(
        val name: String,
        val sourceReference: String,
    ) : OfflineAreasUiEffects
    data object DrawArea : OfflineAreasUiEffects
    data object NavigateToOfflineGuide : OfflineAreasUiEffects
}
