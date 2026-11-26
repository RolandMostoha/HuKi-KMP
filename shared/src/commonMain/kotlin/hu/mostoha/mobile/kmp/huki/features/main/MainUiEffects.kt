package hu.mostoha.mobile.kmp.huki.features.main

import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant
import hu.mostoha.mobile.kmp.huki.model.domain.Location

interface UiEffect

sealed interface MainUiEffects : UiEffect {
    data object NavigateToAppSettings : MainUiEffects
    data object ShowGpxFilePicker : MainUiEffects
    data class OpenMapsNavigation(val location: Location) : MainUiEffects
    data class RoutePlannerLocationPicked(val location: Location) : MainUiEffects
    data class RoutePlannerStopDragged(
        val from: Location,
        val to: Location,
    ) : MainUiEffects
    data class RoutePlannerMarkerClicked(val location: Location) : MainUiEffects
    data object RoutePlannerStopDeselected : MainUiEffects

    data class OpenUrl(val url: String) : MainUiEffects
    data class OpenAiAssistant(
        val assistant: AiAssistant,
        val prompt: String,
    ) : MainUiEffects
    data class CopyAiRoutePrompt(val prompt: String) : MainUiEffects
    data object NavigateToDestinations : MainUiEffects
    data object NavigateToGpxGuide : MainUiEffects
    data object NavigateToGpxCollection : MainUiEffects
    data object NavigateToOfflineAreas : MainUiEffects
    data class ShareGpxFile(
        val fileUri: String,
        val fileName: String,
    ) : MainUiEffects
}
