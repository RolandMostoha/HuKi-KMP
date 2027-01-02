package hu.mostoha.mobile.kmp.huki.features.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.logger.trimLongLists
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.MenuLink
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.repository.SupporterRepository
import hu.mostoha.mobile.kmp.huki.repository.supporterAnimal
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

class MenuViewModel(
    private val analyticsService: AnalyticsService,
    private val supporterRepository: SupporterRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MenuUiState.Default)
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    private val _menuUiEffects = Channel<MenuUiEffects>(Channel.BUFFERED)
    val menuUiEffects: Flow<MenuUiEffects> = _menuUiEffects.receiveAsFlow()

    init {
        initLogging()
        observeSupporter()
    }

    fun onEvent(event: MenuUiEvents) {
        Logger.d { "MenuEvent: $event" }
        when (event) {
            MenuUiEvents.ScreenViewed -> analyticsService.logScreenView(Screen.MENU)
            MenuUiEvents.BackClicked -> sendEffect(MenuUiEffects.NavigateBack)
            MenuUiEvents.SettingsClicked -> sendEffect(MenuUiEffects.NavigateToSettings)
            MenuUiEvents.RoutePlannerClicked -> openRoutePlanner()
            MenuUiEvents.RoundTripWizardClicked -> openRoundTripWizard()
            MenuUiEvents.AiRoutePlannerClicked -> openAiRoutePlanner()
            MenuUiEvents.DiscoverClicked -> sendEffect(MenuUiEffects.NavigateToDiscover)
            MenuUiEvents.PlaceHistoryClicked -> sendEffect(MenuUiEffects.NavigateToPlaceHistory)
            MenuUiEvents.GpxCollectionClicked -> sendEffect(MenuUiEffects.NavigateToGpxCollection)
            MenuUiEvents.OfflineAreasClicked -> sendEffect(MenuUiEffects.NavigateToOfflineAreas)
            is MenuUiEvents.GuideClicked -> openGuide(event)
            MenuUiEvents.EmailClicked -> openEmail()
            MenuUiEvents.LicencesClicked -> sendEffect(MenuUiEffects.NavigateToLicences)
            is MenuUiEvents.WebsiteClicked -> openWebsite(event)
            MenuUiEvents.SupportClicked -> sendEffect(MenuUiEffects.NavigateToSupport)
        }
    }

    private fun openRoutePlanner() {
        analyticsService.logEvent(AnalyticsEvent.MenuRoutePlanClicked)
        sendEffect(MenuUiEffects.NavigateToRoutePlanner)
    }

    private fun openRoundTripWizard() {
        analyticsService.logEvent(AnalyticsEvent.MenuRoundTripWizardClicked)
        sendEffect(MenuUiEffects.NavigateToRoundTripWizard)
    }

    private fun openAiRoutePlanner() {
        analyticsService.logEvent(AnalyticsEvent.MenuAiRoutePlannerClicked)
        sendEffect(MenuUiEffects.NavigateToAiRoutePlanner)
    }

    private fun openGuide(event: MenuUiEvents.GuideClicked) {
        val effect = when (event) {
            MenuUiEvents.GpxGuideClicked -> MenuUiEffects.NavigateToGpxGuide
            MenuUiEvents.OfflineGuideClicked -> MenuUiEffects.NavigateToOfflineGuide
            MenuUiEvents.TrailSymbolsGuideClicked -> MenuUiEffects.NavigateToTrailSymbolsGuide
            MenuUiEvents.QuickGuideClicked -> MenuUiEffects.NavigateToQuickGuide
        }
        sendEffect(effect)
    }

    private fun openEmail() {
        analyticsService.logEvent(AnalyticsEvent.MenuLinkClicked(MenuLink.EMAIL))
        sendEffect(MenuUiEffects.SendEmail(SharedRes.strings.menu_contact_email))
    }

    private fun openWebsite(event: MenuUiEvents.WebsiteClicked) {
        val (link, url) = when (event) {
            MenuUiEvents.FacebookClicked -> MenuLink.FACEBOOK to SharedRes.strings.menu_facebook_url
            MenuUiEvents.GithubClicked -> MenuLink.GITHUB to SharedRes.strings.menu_github_url
            MenuUiEvents.PrivacyPolicyClicked -> MenuLink.PRIVACY_POLICY to SharedRes.strings.menu_privacy_policy_url
        }
        analyticsService.logEvent(AnalyticsEvent.MenuLinkClicked(link))
        sendEffect(MenuUiEffects.OpenUrl(url))
    }

    private fun sendEffect(uiEffect: MenuUiEffects) {
        viewModelScope.launch {
            Logger.d { "UiEffect: ${uiEffect.toString().trimLongLists()}" }
            _menuUiEffects.send(uiEffect)
        }
    }

    private fun observeSupporter() {
        supporterRepository.supporterAnimal
            .onEach { animal -> _uiState.update { it.copy(supporterAnimal = animal) } }
            .launchIn(viewModelScope)
    }

    private fun initLogging() {
        uiState
            .onEach { Logger.d { "MenuState: ${it.toString().trimLongLists()}" } }
            .launchIn(viewModelScope)
    }
}
