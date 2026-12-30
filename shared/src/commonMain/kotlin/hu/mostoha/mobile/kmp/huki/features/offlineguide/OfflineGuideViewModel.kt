package hu.mostoha.mobile.kmp.huki.features.offlineguide

import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.logScreenView

class OfflineGuideViewModel(private val analyticsService: AnalyticsService) : ViewModel() {
    fun onEvent(event: OfflineGuideUiEvents) {
        Logger.d { "OfflineGuideEvent: $event" }
        when (event) {
            OfflineGuideUiEvents.ScreenViewed -> analyticsService.logScreenView(Screen.OFFLINE_GUIDE)
        }
    }
}
