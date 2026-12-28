package hu.mostoha.mobile.kmp.huki.features.settings

import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode

sealed interface SettingsUiEvents {
    data object ScreenViewed : SettingsUiEvents
    data object BackClicked : SettingsUiEvents
    data class MapZoomControlsToggled(val visible: Boolean) : SettingsUiEvents
    data class MapRotationToggled(val enabled: Boolean) : SettingsUiEvents
    data object MapLabelScaleClicked : SettingsUiEvents
    data object HikingLayerSettingsClicked : SettingsUiEvents
    data class ThemeModeSelected(val themeMode: ThemeMode) : SettingsUiEvents
    data class GpxDistancesToggled(val visible: Boolean) : SettingsUiEvents
    data class GpxSlopeColorsToggled(val visible: Boolean) : SettingsUiEvents
    data class ShowOnLockScreenToggled(val enabled: Boolean) : SettingsUiEvents
    data object ClearMapCacheClicked : SettingsUiEvents
    data object ClearMapCacheConfirmed : SettingsUiEvents
    data object ClearMapCacheDismissed : SettingsUiEvents
}
