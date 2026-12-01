package hu.mostoha.mobile.kmp.huki.features.licences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.domain.Licence
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.logScreenView
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class LicencesViewModel(private val analyticsService: AnalyticsService) : ViewModel() {
    private val _licencesUiEffects = Channel<LicencesUiEffects>(Channel.BUFFERED)
    val licencesUiEffects: Flow<LicencesUiEffects> = _licencesUiEffects.receiveAsFlow()

    fun onEvent(event: LicencesUiEvents) {
        Logger.d { "LicencesEvent: $event" }
        when (event) {
            LicencesUiEvents.ScreenViewed -> analyticsService.logScreenView(Screen.LICENCES)
            is LicencesUiEvents.LicenceClicked -> openLicence(event.licence)
        }
    }

    private fun openLicence(licence: Licence) {
        analyticsService.logEvent(AnalyticsEvent.LicenceClicked(licence))
        val effect = if (licence == Licence.LOCATION_IQ) {
            LicencesUiEffects.NavigateToLocationIq
        } else {
            LicencesUiEffects.OpenUrl(licence.url)
        }
        viewModelScope.launch { _licencesUiEffects.send(effect) }
    }
}
