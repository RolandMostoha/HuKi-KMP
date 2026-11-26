package hu.mostoha.mobile.kmp.huki.features.menu

import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.kmp.huki.features.main.UiEffect

sealed interface MenuUiEffects : UiEffect {
    data object NavigateBack : MenuUiEffects
    data object NavigateToSettings : MenuUiEffects
    data object NavigateToRoutePlanner : MenuUiEffects
    data object NavigateToRoundTripWizard : MenuUiEffects
    data object NavigateToAiRoutePlanner : MenuUiEffects
    data object NavigateToDiscover : MenuUiEffects
    data object NavigateToPlaceHistory : MenuUiEffects
    data object NavigateToGpxCollection : MenuUiEffects
    data object NavigateToOfflineAreas : MenuUiEffects
    data object NavigateToGpxGuide : MenuUiEffects
    data object NavigateToOfflineGuide : MenuUiEffects
    data object NavigateToTrailSymbolsGuide : MenuUiEffects
    data object NavigateToQuickGuide : MenuUiEffects
    data object NavigateToLicences : MenuUiEffects
    data object NavigateToSupport : MenuUiEffects
    data class OpenUrl(val urlRes: StringResource) : MenuUiEffects
    data class SendEmail(val emailRes: StringResource) : MenuUiEffects
}
