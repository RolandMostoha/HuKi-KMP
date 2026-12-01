package hu.mostoha.mobile.kmp.huki.features.licences

import hu.mostoha.mobile.kmp.huki.features.main.UiEffect

sealed interface LicencesUiEffects : UiEffect {
    data class OpenUrl(val url: String) : LicencesUiEffects
    data object NavigateToLocationIq : LicencesUiEffects
}
