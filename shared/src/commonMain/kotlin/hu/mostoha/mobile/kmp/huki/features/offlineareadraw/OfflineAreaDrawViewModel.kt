package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLimitHit
import hu.mostoha.mobile.kmp.huki.repository.MapCameraStore
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.util.AppLaunchConfig
import hu.mostoha.mobile.kmp.huki.util.areaSquareKilometers
import hu.mostoha.mobile.kmp.huki.util.rectangleBounds
import hu.mostoha.mobile.kmp.huki.util.screenPointsToMeters
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Draws an offline area: a rectangle fixed around the map's center, the map moves under it.
 */
class OfflineAreaDrawViewModel(
    private val mapCameraStore: MapCameraStore,
    private val analyticsService: AnalyticsService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OfflineAreaDrawUiState.Default)
    val uiState: StateFlow<OfflineAreaDrawUiState> = _uiState.asStateFlow()

    private val frameSidePoints = MutableStateFlow<Double?>(null)
    private var areaJob: Job? = null
    private var isTooLargeReported = false

    fun onEvent(event: OfflineAreaDrawUiEvents) {
        Logger.d { "OfflineAreaDrawEvent: $event" }
        when (event) {
            OfflineAreaDrawUiEvents.Opened -> open()
            is OfflineAreaDrawUiEvents.FrameMeasured -> frameSidePoints.value = event.sidePoints
            is OfflineAreaDrawUiEvents.FrameChanged -> _uiState.update { it.copy(frame = event.frame.coerced()) }
            is OfflineAreaDrawUiEvents.MaxAreaChanged -> changeMaxArea(event.squareKilometers)
            OfflineAreaDrawUiEvents.Dismissed -> stopObservingArea()
        }
    }

    private fun open() {
        _uiState.update {
            OfflineAreaDrawUiState(
                frame = AppLaunchConfig.screenshotScene?.offlineAreaFrame ?: OfflineAreaFrame(),
                maxAreaSquareKilometers = it.maxAreaSquareKilometers,
            )
        }
        isTooLargeReported = false
        observeArea()
    }

    private fun changeMaxArea(squareKilometers: Double) {
        _uiState.update { it.copy(maxAreaSquareKilometers = squareKilometers) }
        reportTooLarge()
    }

    private fun stopObservingArea() {
        areaJob?.cancel()
        areaJob = null
    }

    private fun observeArea() {
        areaJob?.cancel()
        areaJob = viewModelScope.launch {
            combine(
                mapCameraStore.cameraPositions,
                frameSidePoints.filterNotNull(),
                _uiState.map { it.frame }.distinctUntilChanged(),
            ) { camera, sidePoints, frame ->
                val meters = { edge: Float ->
                    screenPointsToMeters(sidePoints * edge, camera.location.latitude, camera.zoom)
                }
                rectangleBounds(
                    center = camera.location,
                    westMeters = meters(frame.left),
                    northMeters = meters(frame.top),
                    eastMeters = meters(frame.right),
                    southMeters = meters(frame.bottom),
                )
            }
                .distinctUntilChanged()
                .collect { bounds ->
                    _uiState.update { it.copy(bounds = bounds, areaSquareKilometers = bounds.areaSquareKilometers()) }
                    reportTooLarge()
                }
        }
    }

    /**
     * Once per drawing: resizing crosses the limit again and again.
     */
    private fun reportTooLarge() {
        if (isTooLargeReported || !_uiState.value.isTooLarge) return
        isTooLargeReported = true
        analyticsService.logEvent(AnalyticsEvent.OfflineLimitReached(OfflineLimitHit.AREA_TOO_LARGE))
    }
}
