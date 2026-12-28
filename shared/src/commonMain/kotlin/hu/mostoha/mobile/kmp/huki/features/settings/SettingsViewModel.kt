package hu.mostoha.mobile.kmp.huki.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.logger.trimLongLists
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.model.mapper.toTheme
import hu.mostoha.mobile.kmp.huki.repository.OfflineRepository
import hu.mostoha.mobile.kmp.huki.repository.SettingsRepository
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.logScreenView
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val offlineRepository: OfflineRepository,
    private val analyticsService: AnalyticsService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState.Default)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _uiEffects = Channel<SettingsUiEffects>(Channel.BUFFERED)
    val uiEffects: Flow<SettingsUiEffects> = _uiEffects.receiveAsFlow()

    init {
        initLogging()
        observeSettings()
    }

    fun onEvent(event: SettingsUiEvents) {
        Logger.d { "SettingsEvent: $event" }
        when (event) {
            SettingsUiEvents.ScreenViewed -> analyticsService.logScreenView(Screen.SETTINGS)
            SettingsUiEvents.BackClicked -> sendEffect(SettingsUiEffects.NavigateBack)
            is SettingsUiEvents.MapZoomControlsToggled -> toggleMapZoomControls(event.visible)
            is SettingsUiEvents.MapRotationToggled -> toggleMapRotation(event.enabled)
            SettingsUiEvents.MapLabelScaleClicked -> openMapLabelScale()
            SettingsUiEvents.HikingLayerSettingsClicked -> openHikingLayerSettings()
            is SettingsUiEvents.ThemeModeSelected -> selectThemeMode(event.themeMode)
            is SettingsUiEvents.GpxDistancesToggled -> toggleGpxDistances(event.visible)
            is SettingsUiEvents.GpxSlopeColorsToggled -> toggleGpxSlopeColors(event.visible)
            is SettingsUiEvents.ShowOnLockScreenToggled -> toggleShowOnLockScreen(event.enabled)
            SettingsUiEvents.ClearMapCacheClicked -> _uiState.update { it.copy(isClearMapCachePending = true) }
            SettingsUiEvents.ClearMapCacheDismissed -> _uiState.update { it.copy(isClearMapCachePending = false) }
            SettingsUiEvents.ClearMapCacheConfirmed -> clearMapCache()
        }
    }

    private fun toggleMapZoomControls(visible: Boolean) {
        analyticsService.logEvent(AnalyticsEvent.SettingsZoomControlsToggled)
        viewModelScope.launch {
            settingsRepository.setMapZoomControlsVisible(visible)
        }
    }

    private fun toggleMapRotation(enabled: Boolean) {
        analyticsService.logEvent(AnalyticsEvent.SettingsMapRotationToggled)
        viewModelScope.launch {
            settingsRepository.setMapRotationEnabled(enabled)
        }
    }

    private fun openMapLabelScale() {
        analyticsService.logEvent(AnalyticsEvent.SettingsMapLabelScaleClicked)
        sendEffect(SettingsUiEffects.NavigateToMapLabelScale)
    }

    private fun openHikingLayerSettings() {
        analyticsService.logEvent(AnalyticsEvent.SettingsHikingLayerSettingsClicked)
        sendEffect(SettingsUiEffects.NavigateToHikingLayerSettings)
    }

    private fun selectThemeMode(themeMode: ThemeMode) {
        analyticsService.logEvent(AnalyticsEvent.SettingsThemeSelected(themeMode.toTheme()))
        viewModelScope.launch {
            settingsRepository.setThemeMode(themeMode)
        }
    }

    private fun toggleGpxDistances(visible: Boolean) {
        analyticsService.logEvent(AnalyticsEvent.SettingsGpxDistancesToggled)
        viewModelScope.launch {
            settingsRepository.setGpxDistancesVisible(visible)
        }
    }

    private fun toggleGpxSlopeColors(visible: Boolean) {
        analyticsService.logEvent(AnalyticsEvent.SettingsGpxSlopeColorsToggled)
        viewModelScope.launch {
            settingsRepository.setGpxSlopeColorsVisible(visible)
        }
    }

    private fun toggleShowOnLockScreen(enabled: Boolean) {
        analyticsService.logEvent(AnalyticsEvent.SettingsShowOnLockScreenToggled(enabled))
        viewModelScope.launch {
            settingsRepository.setShowOnLockScreen(enabled)
        }
    }

    private fun clearMapCache() {
        _uiState.update { it.copy(isClearMapCachePending = false) }
        analyticsService.logEvent(AnalyticsEvent.SettingsMapCacheCleared)
        viewModelScope.launch {
            try {
                offlineRepository.clearMapCache()
            } catch (exception: IllegalStateException) {
                Logger.e(exception) { "Settings: failed to clear the map cache." }
            }
        }
    }

    private fun observeSettings() {
        settingsRepository.settings
            .onEach { settings ->
                _uiState.update {
                    it.copy(
                        mapZoomControlsVisible = settings.mapZoomControlsVisible,
                        mapRotationEnabled = settings.mapRotationEnabled,
                        themeMode = settings.themeMode,
                        gpxDistancesVisible = settings.gpxDistancesVisible,
                        gpxSlopeColorsVisible = settings.gpxSlopeColorsVisible,
                        showOnLockScreen = settings.showOnLockScreen,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    private fun sendEffect(uiEffect: SettingsUiEffects) {
        viewModelScope.launch {
            Logger.d { "UiEffect: ${uiEffect.toString().trimLongLists()}" }
            _uiEffects.send(uiEffect)
        }
    }

    private fun initLogging() {
        uiState
            .onEach { Logger.d { "SettingsState: ${it.toString().trimLongLists()}" } }
            .launchIn(viewModelScope)
    }
}
