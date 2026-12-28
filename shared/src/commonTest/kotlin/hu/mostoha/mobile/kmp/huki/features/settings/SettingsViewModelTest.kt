package hu.mostoha.mobile.kmp.huki.features.settings

import app.cash.turbine.test
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.analytics.Theme
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.model.domain.UserPreferences
import hu.mostoha.mobile.kmp.huki.repository.FakeOfflineRepository
import hu.mostoha.mobile.kmp.huki.repository.SettingsRepository
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val settingsRepository = mock<SettingsRepository>(MockMode.autoUnit) {
        every { settings } returns flowOf(UserPreferences.DEFAULTS)
    }
    private val offlineRepository = FakeOfflineRepository()
    private val analyticsService = FakeAnalyticsService()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = SettingsViewModel(settingsRepository, offlineRepository, analyticsService)

    @Test
    fun `Given default preferences - When observed - Then uiState is default`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiState.value shouldBe SettingsUiState.Default
        }
    }

    @Test
    fun `Given stored map zoom controls flag - When observed - Then uiState reflects the flag`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(mapZoomControlsVisible = true))
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiState.value.mapZoomControlsVisible shouldBe true
        }
    }

    @Test
    fun `Given default state - When MapZoomControlsToggled event - Then repository stores the flag`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(SettingsUiEvents.MapZoomControlsToggled(visible = true))
            advanceUntilIdle()

            verifySuspend { settingsRepository.setMapZoomControlsVisible(true) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsZoomControlsToggled)
        }
    }

    @Test
    fun `Given stored map rotation flag - When observed - Then uiState reflects the flag`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(mapRotationEnabled = false))
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiState.value.mapRotationEnabled shouldBe false
        }
    }

    @Test
    fun `Given default state - When MapRotationToggled event - Then repository stores the flag`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(SettingsUiEvents.MapRotationToggled(enabled = false))
            advanceUntilIdle()

            verifySuspend { settingsRepository.setMapRotationEnabled(false) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsMapRotationToggled)
        }
    }

    @Test
    fun `Given stored theme mode - When observed - Then uiState reflects the theme mode`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(themeMode = ThemeMode.DARK))
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiState.value.themeMode shouldBe ThemeMode.DARK
        }
    }

    @Test
    fun `Given default state - When ThemeModeSelected event - Then repository stores the theme mode`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(SettingsUiEvents.ThemeModeSelected(ThemeMode.LIGHT))
            advanceUntilIdle()

            verifySuspend { settingsRepository.setThemeMode(ThemeMode.LIGHT) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsThemeSelected(Theme.LIGHT))
        }
    }

    @Test
    fun `Given stored GPX distances flag - When observed - Then uiState reflects the flag`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(gpxDistancesVisible = false))
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiState.value.gpxDistancesVisible shouldBe false
        }
    }

    @Test
    fun `Given default state - When GpxDistancesToggled event - Then repository stores the flag`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(SettingsUiEvents.GpxDistancesToggled(visible = false))
            advanceUntilIdle()

            verifySuspend { settingsRepository.setGpxDistancesVisible(false) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsGpxDistancesToggled)
        }
    }

    @Test
    fun `Given stored GPX slope colors flag - When observed - Then uiState reflects the flag`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(gpxSlopeColorsVisible = false))
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiState.value.gpxSlopeColorsVisible shouldBe false
        }
    }

    @Test
    fun `Given default state - When GpxSlopeColorsToggled event - Then repository stores the flag`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(SettingsUiEvents.GpxSlopeColorsToggled(visible = false))
            advanceUntilIdle()

            verifySuspend { settingsRepository.setGpxSlopeColorsVisible(false) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsGpxSlopeColorsToggled)
        }
    }

    @Test
    fun `Given stored show on lock screen flag - When observed - Then uiState reflects the flag`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(showOnLockScreen = false))
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiState.value.showOnLockScreen shouldBe false
        }
    }

    @Test
    fun `Given default state - When ShowOnLockScreenToggled event - Then repository stores the flag`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(SettingsUiEvents.ShowOnLockScreenToggled(enabled = false))
            advanceUntilIdle()

            verifySuspend { settingsRepository.setShowOnLockScreen(false) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsShowOnLockScreenToggled(enabled = false))
        }
    }

    @Test
    fun `Given default state - When BackClicked event - Then NavigateBack effect is emitted`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiEffects.test {
                viewModel.onEvent(SettingsUiEvents.BackClicked)

                val actual = awaitItem()

                actual shouldBe SettingsUiEffects.NavigateBack
            }
        }
    }

    @Test
    fun `Given default state - When MapLabelScaleClicked event - Then NavigateToMapLabelScale effect is emitted`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiEffects.test {
                viewModel.onEvent(SettingsUiEvents.MapLabelScaleClicked)

                val actual = awaitItem()

                actual shouldBe SettingsUiEffects.NavigateToMapLabelScale
            }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsMapLabelScaleClicked)
        }
    }

    @Test
    fun `Given default state - When HikingLayerSettingsClicked event - Then NavigateToHikingLayerSettings effect is emitted`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.uiEffects.test {
                viewModel.onEvent(SettingsUiEvents.HikingLayerSettingsClicked)

                val actual = awaitItem()

                actual shouldBe SettingsUiEffects.NavigateToHikingLayerSettings
            }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsHikingLayerSettingsClicked)
        }
    }

    @Test
    fun `Given view model - When screen viewed - Then settings screen view is logged`() {
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(SettingsUiEvents.ScreenViewed)

            analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.SETTINGS))
        }
    }

    @Test
    fun `Given settings - When clear map cache confirmed - Then the map cache is cleared`() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onEvent(SettingsUiEvents.ClearMapCacheClicked)
            viewModel.uiState.value.isClearMapCachePending shouldBe true
            viewModel.onEvent(SettingsUiEvents.ClearMapCacheConfirmed)
            advanceUntilIdle()

            offlineRepository.clearMapCacheCount shouldBe 1
            viewModel.uiState.value.isClearMapCachePending shouldBe false
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.SettingsMapCacheCleared)
        }
    }

    @Test
    fun `Given a pending clear map cache - When dismissed - Then the cache stays`() {
        runTest {
            val viewModel = createViewModel()

            viewModel.onEvent(SettingsUiEvents.ClearMapCacheClicked)
            viewModel.onEvent(SettingsUiEvents.ClearMapCacheDismissed)
            advanceUntilIdle()

            offlineRepository.clearMapCacheCount shouldBe 0
            viewModel.uiState.value.isClearMapCachePending shouldBe false
        }
    }
}
