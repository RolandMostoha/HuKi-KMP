package hu.mostoha.mobile.kmp.huki.features.licences

import app.cash.turbine.test
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.domain.Licence
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LicencesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val analyticsService = FakeAnalyticsService()

    private lateinit var viewModel: LicencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = LicencesViewModel(analyticsService)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Given a website licence - When LicenceClicked - Then its url opens and the click is logged`() {
        runTest {
            viewModel.licencesUiEffects.test {
                viewModel.onEvent(LicencesUiEvents.LicenceClicked(Licence.FREEMAP))

                val actual = awaitItem()

                actual shouldBe LicencesUiEffects.OpenUrl("https://www.freemap.sk/")
                analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.LicenceClicked(Licence.FREEMAP))
            }
        }
    }

    @Test
    fun `Given LocationIQ - When LicenceClicked - Then the LocationIQ page opens`() {
        runTest {
            viewModel.licencesUiEffects.test {
                viewModel.onEvent(LicencesUiEvents.LicenceClicked(Licence.LOCATION_IQ))

                val actual = awaitItem()

                actual shouldBe LicencesUiEffects.NavigateToLocationIq
                analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.LicenceClicked(Licence.LOCATION_IQ))
            }
        }
    }

    @Test
    fun `When ScreenViewed - Then the Licences screen view is logged`() {
        viewModel.onEvent(LicencesUiEvents.ScreenViewed)

        analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.LICENCES))
    }
}
