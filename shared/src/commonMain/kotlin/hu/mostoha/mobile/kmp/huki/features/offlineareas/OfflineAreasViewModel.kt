package hu.mostoha.mobile.kmp.huki.features.offlineareas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.logger.trimLongLists
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaAge
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineStorage
import hu.mostoha.mobile.kmp.huki.repository.GpxRepository
import hu.mostoha.mobile.kmp.huki.repository.OfflineDownloadManager
import hu.mostoha.mobile.kmp.huki.repository.OfflineRepository
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.DeviceStorageService
import hu.mostoha.mobile.kmp.huki.service.logScreenView
import hu.mostoha.mobile.kmp.huki.util.gpxOfflineSourceReference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class OfflineAreasViewModel(
    private val offlineRepository: OfflineRepository,
    private val offlineDownloadManager: OfflineDownloadManager,
    private val gpxRepository: GpxRepository,
    private val deviceStorageService: DeviceStorageService,
    private val analyticsService: AnalyticsService,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OfflineAreasUiState.Default)
    val uiState: StateFlow<OfflineAreasUiState> = _uiState.asStateFlow()

    private val _uiEffects = Channel<OfflineAreasUiEffects>(Channel.BUFFERED)
    val uiEffects: Flow<OfflineAreasUiEffects> = _uiEffects.receiveAsFlow()

    init {
        initLogging()
        observeAreas()
    }

    fun onEvent(event: OfflineAreasUiEvents) {
        Logger.d { "OfflineAreasEvent: $event" }
        when (event) {
            OfflineAreasUiEvents.ScreenViewed -> analyticsService.logScreenView(Screen.OFFLINE_AREAS)
            OfflineAreasUiEvents.BackClicked -> sendEffect(OfflineAreasUiEffects.NavigateBack)
            OfflineAreasUiEvents.AddClicked -> sendEffect(OfflineAreasUiEffects.DrawArea)
            OfflineAreasUiEvents.GuideClicked -> sendEffect(OfflineAreasUiEffects.NavigateToOfflineGuide)
            is OfflineAreasUiEvents.OpenClicked -> openArea(event.area)
            is OfflineAreasUiEvents.DeleteClicked -> _uiState.update { it.copy(pendingDelete = event.area) }
            OfflineAreasUiEvents.DeleteDismissed -> _uiState.update { it.copy(pendingDelete = null) }
            OfflineAreasUiEvents.DeleteConfirmed -> deletePendingArea()
            is OfflineAreasUiEvents.RefreshClicked -> _uiState.update { it.copy(pendingRefresh = event.area) }
            OfflineAreasUiEvents.RefreshDismissed -> _uiState.update { it.copy(pendingRefresh = null) }
            OfflineAreasUiEvents.RefreshConfirmed -> refreshPendingArea()
            is OfflineAreasUiEvents.RenameClicked -> _uiState.update { it.copy(pendingRename = event.area) }
            OfflineAreasUiEvents.RenameDismissed -> _uiState.update { it.copy(pendingRename = null) }
            is OfflineAreasUiEvents.RenameConfirmed -> renamePendingArea(event.name)
            OfflineAreasUiEvents.DeleteAllClicked -> _uiState.update { it.copy(isDeleteAllPending = true) }
            OfflineAreasUiEvents.DeleteAllDismissed -> _uiState.update { it.copy(isDeleteAllPending = false) }
            OfflineAreasUiEvents.DeleteAllConfirmed -> deleteAllAreas()
        }
    }

    private fun openArea(area: OfflineAreaItem) {
        val effect = when (area.kind) {
            OfflineAreaKind.GPX -> area.gpxFileUri?.let { OfflineAreasUiEffects.OpenArea(it) }
            OfflineAreaKind.MANUAL -> OfflineAreasUiEffects.OpenManualArea(area.name, area.sourceReference)
        } ?: return
        analyticsService.logEvent(AnalyticsEvent.OfflineAreaOpened)
        sendEffect(effect)
    }

    private fun deletePendingArea() {
        val area = _uiState.value.pendingDelete ?: return
        analyticsService.logEvent(AnalyticsEvent.OfflineAreaDeleted)
        _uiState.update { it.copy(pendingDelete = null) }
        viewModelScope.launch {
            // Leaving the screen mid-way must not leave the area listed without its tiles
            withContext(NonCancellable) { offlineDownloadManager.cancel(area.id) }
        }
    }

    private fun refreshPendingArea() {
        val area = _uiState.value.pendingRefresh ?: return
        analyticsService.logEvent(AnalyticsEvent.OfflineAreaRefreshed)
        _uiState.update { it.copy(pendingRefresh = null) }
        offlineDownloadManager.refresh(area.id)
    }

    private fun renamePendingArea(name: String) {
        val area = _uiState.value.pendingRename ?: return
        val trimmedName = name.trim()
        _uiState.update { it.copy(pendingRename = null) }
        if (!OfflineAreaItem.isValidName(trimmedName) || trimmedName == area.name) return
        analyticsService.logEvent(AnalyticsEvent.OfflineAreaRenamed)
        viewModelScope.launch { offlineRepository.renameArea(area.id, trimmedName) }
    }

    private fun deleteAllAreas() {
        _uiState.update { it.copy(isDeleteAllPending = false) }
        val areaIds = _uiState.value.areas.map { it.id }
        if (areaIds.isEmpty()) return
        analyticsService.logEvent(AnalyticsEvent.OfflineAreasAllDeleted)
        viewModelScope.launch {
            // Leaving the screen mid-way must not leave half of the areas behind
            withContext(NonCancellable) {
                areaIds.forEach { areaId ->
                    runCatching { offlineDownloadManager.cancel(areaId) }
                        .onFailure { Logger.e(it) { "Offline: failed to delete area $areaId." } }
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeAreas() {
        offlineRepository.areas
            .mapLatest { areas ->
                val storage = offlineRepository.storage()
                val gpxFileUris = gpxRepository.getGpxFiles()
                    .associate { gpxOfflineSourceReference(it.fileUri) to it.fileUri }
                areas.map { it.toItem(storage, gpxFileUris) } to storage.toUiModel()
            }
            .onEach { (areas, storage) ->
                _uiState.update { it.copy(isLoading = false, areas = areas, storage = storage) }
            }
            .launchIn(viewModelScope)
    }

    private fun OfflineArea.toItem(storage: OfflineStorage, gpxFileUris: Map<String, String>): OfflineAreaItem {
        val lastDownloadedAt = downloadedAt ?: createdAt
        return OfflineAreaItem(
            id = id,
            name = name,
            kind = kind,
            status = status,
            sizeBytes = storage.areas[id]?.sizeBytes ?: 0,
            rasterTiles = storage.areas[id]?.rasterTiles ?: 0,
            mapboxTilePacks = storage.areas[id]?.mapboxTilePacks ?: 0,
            downloadedAt = lastDownloadedAt.toLocalDateTime(TimeZone.currentSystemDefault()).date,
            age = OfflineAreaAge.of(clock.now() - lastDownloadedAt),
            gpxFileUri = if (kind == OfflineAreaKind.GPX) gpxFileUris[sourceReference] else null,
            sourceReference = sourceReference,
        )
    }

    private fun OfflineStorage.toUiModel(): OfflineStorageUiModel? {
        val usedBytes = usedBytes ?: return null
        val mapboxTilePacks = mapboxTilePacks ?: return null
        return OfflineStorageUiModel(
            usedBytes = usedBytes,
            availableBytes = deviceStorageService.availableBytes(),
            mapboxTilePacks = mapboxTilePacks,
            mapboxTilePackLimit = OfflineStorage.MAPBOX_TILE_PACK_LIMIT,
        )
    }

    private fun sendEffect(uiEffect: OfflineAreasUiEffects) {
        viewModelScope.launch {
            Logger.d { "UiEffect: ${uiEffect.toString().trimLongLists()}" }
            _uiEffects.send(uiEffect)
        }
    }

    private fun initLogging() {
        uiState
            .onEach { Logger.d { "OfflineAreasState: ${it.toString().trimLongLists()}" } }
            .launchIn(viewModelScope)
    }
}
