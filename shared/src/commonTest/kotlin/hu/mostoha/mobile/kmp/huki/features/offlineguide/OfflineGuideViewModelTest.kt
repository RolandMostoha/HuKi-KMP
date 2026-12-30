package hu.mostoha.mobile.kmp.huki.features.offlineguide

import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OfflineGuideViewModelTest {

    private val analyticsService = FakeAnalyticsService()

    @Test
    fun `Given view model - When screen viewed - Then offline guide screen view is logged`() {
        val viewModel = OfflineGuideViewModel(analyticsService)

        viewModel.onEvent(OfflineGuideUiEvents.ScreenViewed)

        analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.OFFLINE_GUIDE))
    }

    @Test
    fun `Given view model - When created - Then no screen view is logged`() {
        OfflineGuideViewModel(analyticsService)

        analyticsService.screenViews shouldBe emptyList()
    }
}
