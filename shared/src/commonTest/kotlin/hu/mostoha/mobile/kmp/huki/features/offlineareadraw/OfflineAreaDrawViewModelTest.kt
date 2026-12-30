package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLimitHit
import hu.mostoha.mobile.kmp.huki.model.domain.CameraPosition
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.repository.DefaultMapCameraStore
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import hu.mostoha.mobile.kmp.huki.util.AppLaunchConfig
import hu.mostoha.mobile.kmp.huki.util.ScreenshotScene
import io.kotest.matchers.doubles.plusOrMinus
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
class OfflineAreaDrawViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mapCameraStore = DefaultMapCameraStore()
    private val analyticsService = FakeAnalyticsService()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        AppLaunchConfig.screenshotScene = null
    }

    private fun openedViewModel(zoom: Double = ZOOM): OfflineAreaDrawViewModel {
        mapCameraStore.update(CameraPosition(CENTER, zoom, bearing = 0.0, pitch = 0.0))
        val viewModel = OfflineAreaDrawViewModel(mapCameraStore, analyticsService)
        viewModel.onEvent(OfflineAreaDrawUiEvents.Opened)
        viewModel.onEvent(OfflineAreaDrawUiEvents.FrameMeasured(FRAME_SIDE_POINTS))
        testDispatcher.scheduler.runCurrent()
        return viewModel
    }

    @Test
    fun `Given a measured frame - When the camera settles - Then the area is the square around the camera's center`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            val actual = viewModel.uiState.value

            actual.areaSquareKilometers!! shouldBe (28.4 plusOrMinus 0.5)
            actual.bounds!!.center.latitude shouldBe (CENTER.latitude plusOrMinus 1e-9)
            actual.bounds.center.longitude shouldBe (CENTER.longitude plusOrMinus 1e-9)
        }
    }

    @Test
    fun `Given the offline maps screenshot scene - When the drawing opens - Then the scene's frame is drawn`() {
        runTest(testDispatcher) {
            val scene = ScreenshotScene.OFFLINE_MAPS
            AppLaunchConfig.screenshotScene = scene

            val viewModel = openedViewModel()

            viewModel.uiState.value.frame shouldBe scene.offlineAreaFrame
        }
    }

    @Test
    fun `Given the area - When the map moves - Then the area follows the camera`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            mapCameraStore.update(CameraPosition(MOVED_CENTER, ZOOM, bearing = 0.0, pitch = 0.0))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.bounds!!.center.latitude shouldBe (MOVED_CENTER.latitude plusOrMinus 1e-9)
        }
    }

    @Test
    fun `Given the default frame - When a corner scales it - Then the area grows by the scale's square`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            val before = viewModel.uiState.value.areaSquareKilometers!!

            viewModel.onEvent(OfflineAreaDrawUiEvents.FrameChanged(OfflineAreaFrame().scaled(1.1f)))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.areaSquareKilometers!! shouldBe (before * 1.21 plusOrMinus 0.05)
        }
    }

    @Test
    fun `Given the default frame - When the right edge is dragged out - Then only the east bound moves`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            val before = viewModel.uiState.value.bounds!!

            viewModel.onEvent(
                OfflineAreaDrawUiEvents.FrameChanged(OfflineAreaFrame().withEdge(OfflineAreaEdge.RIGHT, 0.5f)),
            )
            testDispatcher.scheduler.runCurrent()

            val actual = viewModel.uiState.value.bounds!!
            actual.west shouldBe (before.west plusOrMinus 1e-9)
            actual.north shouldBe (before.north plusOrMinus 1e-9)
            actual.south shouldBe (before.south plusOrMinus 1e-9)
            (actual.east > before.east) shouldBe true
        }
    }

    @Test
    fun `Given the area - When a frame past the limits arrives - Then its edges stay within them`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineAreaDrawUiEvents.FrameChanged(OfflineAreaFrame(0.01f, 0.9f, 0.3f, 0.3f)))

            viewModel.uiState.value.frame shouldBe OfflineAreaFrame(
                OfflineAreaFrame.MIN_EDGE,
                OfflineAreaFrame.MAX_EDGE,
                0.3f,
                0.3f,
            )
        }
    }

    @Test
    fun `Given the map zoomed out - When the area exceeds the limit - Then it is too large`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(zoom = 8.0)

            val actual = viewModel.uiState.value

            actual.isTooLarge shouldBe true
        }
    }

    @Test
    fun `Given an area over the limit - When it is resized and stays over it - Then the limit is reported once`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(zoom = 8.0)

            viewModel.onEvent(OfflineAreaDrawUiEvents.FrameChanged(OfflineAreaFrame().scaled(1.1f)))
            testDispatcher.scheduler.runCurrent()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineLimitReached(OfflineLimitHit.AREA_TOO_LARGE))
        }
    }

    @Test
    fun `Given an area within the limit - When a layer lowers and lifts the limit - Then it is too large only meanwhile`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(zoom = 9.0)
            val area = viewModel.uiState.value.areaSquareKilometers!!

            viewModel.onEvent(OfflineAreaDrawUiEvents.MaxAreaChanged(area + 1))
            viewModel.uiState.value.isTooLarge shouldBe false
            viewModel.onEvent(OfflineAreaDrawUiEvents.MaxAreaChanged(area - 1))
            viewModel.uiState.value.isTooLarge shouldBe true
            viewModel.onEvent(OfflineAreaDrawUiEvents.MaxAreaChanged(area + 1))
            viewModel.uiState.value.isTooLarge shouldBe false
        }
    }

    @Test
    fun `Given a limit set before opening - When opened - Then it is kept`() {
        runTest(testDispatcher) {
            val viewModel = OfflineAreaDrawViewModel(mapCameraStore, analyticsService)

            viewModel.onEvent(OfflineAreaDrawUiEvents.MaxAreaChanged(300.0))
            viewModel.onEvent(OfflineAreaDrawUiEvents.Opened)

            viewModel.uiState.value.maxAreaSquareKilometers shouldBe 300.0
        }
    }

    @Test
    fun `Given an area within the limits - When drawn - Then no limit is reported`() {
        runTest(testDispatcher) {
            openedViewModel()

            analyticsService.loggedEvents shouldBe emptyList()
        }
    }

    @Test
    fun `Given the map zoomed in - When the area is below the limit - Then it is too small`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(zoom = 15.0)

            val actual = viewModel.uiState.value

            actual.isTooSmall shouldBe true
        }
    }

    @Test
    fun `Given the drawing - When dismissed - Then the camera no longer moves the area`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            val before = viewModel.uiState.value.bounds

            viewModel.onEvent(OfflineAreaDrawUiEvents.Dismissed)
            mapCameraStore.update(CameraPosition(MOVED_CENTER, ZOOM, bearing = 0.0, pitch = 0.0))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.bounds shouldBe before
        }
    }

    companion object {
        private const val ZOOM = 11.3
        private const val FRAME_SIDE_POINTS = 300.0
        private val CENTER = Location(47.7, 18.9)
        private val MOVED_CENTER = Location(47.75, 18.95)
    }
}
