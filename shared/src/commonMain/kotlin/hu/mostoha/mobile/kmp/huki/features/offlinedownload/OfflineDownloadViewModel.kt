package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.logger.trimLongLists
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLimitHit
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineSourceReference
import hu.mostoha.mobile.kmp.huki.repository.MapboxTileStoreUsageReader
import hu.mostoha.mobile.kmp.huki.repository.OfflineAreaNameResolver
import hu.mostoha.mobile.kmp.huki.repository.OfflineDownloadManager
import hu.mostoha.mobile.kmp.huki.repository.OfflineSizeEstimator
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.DeviceStorageService
import hu.mostoha.mobile.kmp.huki.service.NetworkMonitor
import hu.mostoha.mobile.kmp.huki.util.areaSquareKilometers
import hu.mostoha.mobile.kmp.huki.util.averageRasterTileBytes
import hu.mostoha.mobile.kmp.huki.util.gpxOfflineSourceReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The download sheet of an [OfflineDownloadSource]. Downloads run in [OfflineDownloadManager], so closing the sheet
 * doesn't stop them and opening it again shows the running one.
 */
class OfflineDownloadViewModel(
    private val downloadManager: OfflineDownloadManager,
    private val sizeEstimator: OfflineSizeEstimator,
    private val nameResolver: OfflineAreaNameResolver,
    private val deviceStorageService: DeviceStorageService,
    private val mapboxTileStoreUsageReader: MapboxTileStoreUsageReader,
    private val analyticsService: AnalyticsService,
    networkMonitor: NetworkMonitor,
    clock: Clock,
) : ViewModel() {

    private val selection = MutableStateFlow<Selection?>(null)
    private val layersById = offlineLayersById()
    private var estimateJob: Job? = null
    private var startJob: Job? = null
    private val remainingTimeEstimator = RemainingTimeEstimator(clock)

    /**
     * Each limit is reported once per opening: a drawn area crosses it again and again while it is resized.
     */
    private val reportedLimits = mutableSetOf<OfflineLimitHit>()

    private val isOnline = networkMonitor.isOnline.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val uiState: StateFlow<OfflineDownloadUiState> =
        combine(selection, downloadManager.areas, downloadManager.progress, isOnline) {
                selection,
                areas,
                progress,
                isOnline,
            ->
            selection?.toUiState(areas, progress)
                ?.copy(
                    kind = selection.source.toOfflineAreaKind(),
                    isOffline = !isOnline,
                    availableBytes = selection.availableBytes,
                    usedTilePacks = selection.usedTilePacks,
                    trackAreaSquareKilometers = selection.trackAreaSquareKilometers,
                    sourceReference = selection.source.toOfflineSourceReference(),
                )
                ?: OfflineDownloadUiState.Default
        }.stateIn(viewModelScope, SharingStarted.Eagerly, OfflineDownloadUiState.Default)

    private val _uiEffects = Channel<OfflineDownloadUiEffects>(Channel.BUFFERED)
    val uiEffects: Flow<OfflineDownloadUiEffects> = _uiEffects.receiveAsFlow()

    init {
        initLogging()
        reportLimits()
    }

    fun onEvent(event: OfflineDownloadUiEvents) {
        Logger.d { "OfflineDownloadEvent: $event" }
        when (event) {
            is OfflineDownloadUiEvents.Opened -> open(event)
            is OfflineDownloadUiEvents.AreaChanged -> changeArea(event.bounds)
            is OfflineDownloadUiEvents.LayerToggled -> toggleLayer(event.id)
            OfflineDownloadUiEvents.DownloadClicked -> startDownload()
            OfflineDownloadUiEvents.PauseClicked -> pauseDownload()
            OfflineDownloadUiEvents.ResumeClicked -> resumeDownload()
            OfflineDownloadUiEvents.CancelClicked -> showCancelConfirm(isShown = true)
            OfflineDownloadUiEvents.CancelConfirmed -> cancelDownload()
            OfflineDownloadUiEvents.CancelDismissed -> showCancelConfirm(isShown = false)
            OfflineDownloadUiEvents.RetryClicked -> retryDownload()
            OfflineDownloadUiEvents.DoneClicked -> sendEffect(OfflineDownloadUiEffects.Dismiss)
            OfflineDownloadUiEvents.AreaClosed -> closeArea()
        }
    }

    private fun open(event: OfflineDownloadUiEvents.Opened) {
        reportedLimits.clear()
        val options = offlineLayerOptions(event.baseLayer, event.visibleOverlays)
        val current = selection.value
        var needsEstimate = true
        if (current?.source?.toOfflineSourceReference() == event.source.toOfflineSourceReference()) {
            // The same track keeps its state, unless the layers on the map changed since
            reportLimit(uiState.value.toLimitHit())
            val availableBytes = deviceStorageService.availableBytes()
            if (current.options.map { it.id } == options.map { it.id }) {
                selection.update { it?.copy(availableBytes = availableBytes) }
                // Never estimated when it opened on an area, which can be deleted since
                needsEstimate = current.options.any {
                    !it.isOnlineOnly && it.estimate is OfflineSizeEstimate.Loading
                }
                if (estimateJob?.isActive == true) return
            } else {
                selection.update { it?.copy(options = options, availableBytes = availableBytes) }
            }
        } else {
            selection.value = Selection(
                source = event.source,
                options = options,
                isDrawn = event.isDrawn,
                availableBytes = deviceStorageService.availableBytes(),
            )
        }
        viewModelScope.launch {
            val hasArea = !event.isDrawn && downloadManager.areas.first().any { it.matches(event.source) }
            if (hasArea) return@launch
            // Areas deleted since free their packs, and the ones this estimate reused have to be downloaded again
            val hasUsageChanged = uiState.value.step == OfflineDownloadStep.SELECT_LAYERS &&
                usedTilePacks() != selection.value?.usedTilePacks
            if (needsEstimate || hasUsageChanged) estimateSizes()
        }
    }

    /**
     * A hand-drawn area follows the map until its download starts, keeping the selected layers.
     */
    private fun changeArea(bounds: OfflineAreaBounds) {
        val current = selection.value ?: return
        val source = current.source as? OfflineDownloadSource.Manual ?: return
        if (current.areaId != null || current.isStarting || source.bounds == bounds) return
        selection.update { it?.copy(source = source.copy(bounds = bounds)) }
        estimateSizes(debounce = AREA_ESTIMATE_DEBOUNCE)
    }

    /**
     * Estimates every layer at once, each shown when ready.
     */
    private fun estimateSizes(debounce: Duration = Duration.ZERO) {
        if (selection.value == null) return
        estimateJob?.cancel()
        selection.update { selection ->
            selection?.copy(
                options = selection.options.map {
                    it.copy(estimate = OfflineSizeEstimate.Loading)
                },
            )
        }
        if (isDrawnAreaOutOfLimits()) return
        estimateJob = viewModelScope.launch {
            delay(debounce)
            val current = selection.value ?: return@launch
            measureTrackArea(current)
            val usedTilePacks = async { usedTilePacks() }
            current.options.forEach { option ->
                val layer = layersById[option.id]?.layer ?: return@forEach
                launch {
                    val estimate = estimate(layer, current.source)
                    if (layer is OfflineLayer.Mapbox) {
                        // Before the packs it adds: the limit needs both
                        val usedPacks = usedTilePacks.await()
                        selection.update { it?.copy(usedTilePacks = usedPacks) }
                    }
                    updateEstimates { id -> if (id == option.id) estimate else null }
                }
            }
        }
    }

    /**
     * Before the estimates: the download is enabled once both are known.
     */
    private suspend fun measureTrackArea(current: Selection) {
        if (current.source !is OfflineDownloadSource.Gpx || current.trackAreaSquareKilometers != null) return
        val area = sizeEstimator.areaSquareKilometers(current.source.toOfflineAreaGeometry())
        selection.update { it?.copy(trackAreaSquareKilometers = area) }
    }

    /**
     * The drawing shows why: nothing is estimated or downloaded until the area or its layers change.
     */
    private fun isDrawnAreaOutOfLimits(): Boolean {
        val current = selection.value?.takeIf { it.isDrawn } ?: return false
        val area = (current.source as? OfflineDownloadSource.Manual)?.bounds?.areaSquareKilometers() ?: return false
        val maxArea = OfflineDownloadUiState(options = current.options).maxAreaSquareKilometers
        return area < OfflineLimits.MIN_AREA_SQUARE_KILOMETERS || area > maxArea
    }

    /**
     * Null when Mapbox's tile store can't be read: then Mapbox itself stops a download over the limit.
     */
    private suspend fun usedTilePacks(): Long? =
        try {
            mapboxTileStoreUsageReader.usage().tilePacks
        } catch (exception: CancellationException) {
            throw exception
        } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
            Logger.e(exception) { "Offline: failed to read the used Mapbox packs." }
            null
        }

    private suspend fun estimate(layer: OfflineLayer, source: OfflineDownloadSource): OfflineSizeEstimate =
        try {
            val result = sizeEstimator.estimate(layer, source.toOfflineAreaGeometry())
            OfflineSizeEstimate.Ready(mapOf(result.unit to result.count), result.sizeBytes)
        } catch (exception: CancellationException) {
            throw exception
        } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
            Logger.w(exception) { "Offline: size estimate failed for ${layer.id}." }
            OfflineSizeEstimate.Unavailable
        }

    /**
     * [estimate] returns the new estimate of an option id, null to keep its current one.
     */
    private fun updateEstimates(estimate: (id: String) -> OfflineSizeEstimate?) {
        selection.update { selection ->
            selection?.copy(
                options = selection.options.map { option ->
                    estimate(option.id)?.let { option.copy(estimate = it) } ?: option
                },
            )
        }
    }

    private fun toggleLayer(id: String) {
        selection.update { selection ->
            selection?.copy(
                options = selection.options.map { option ->
                    if (option.id == id &&
                        !option.isOnlineOnly
                    ) {
                        option.copy(isSelected = !option.isSelected)
                    } else {
                        option
                    }
                },
            )
        }
        estimateOnceWithinLimits()
    }

    /**
     * Deselecting a raster layer can make a drawn area downloadable that was too large to estimate.
     */
    private fun estimateOnceWithinLimits() {
        val current = selection.value?.takeIf { it.isDrawn && it.areaId == null } ?: return
        val isWaiting = current.options.any { !it.isOnlineOnly && it.estimate is OfflineSizeEstimate.Loading }
        if (isWaiting && estimateJob?.isActive != true) estimateSizes()
    }

    private fun reportLimits() {
        uiState
            .map { it.toLimitHit() }
            .distinctUntilChanged()
            .onEach { limit -> reportLimit(limit) }
            .launchIn(viewModelScope)
    }

    private fun reportLimit(limit: OfflineLimitHit?) {
        if (limit != null && reportedLimits.add(limit)) {
            analyticsService.logEvent(AnalyticsEvent.OfflineLimitReached(limit))
        }
    }

    /**
     * A drawn area over the area limit is reported by the drawing: its tiles are over the limit too.
     */
    private fun OfflineDownloadUiState.toLimitHit(): OfflineLimitHit? {
        if (step != OfflineDownloadStep.SELECT_LAYERS) return null
        return when (downloadLimit) {
            OfflineDownloadLimit.TRACK_AREA_TOO_LARGE -> OfflineLimitHit.TRACK_AREA_TOO_LARGE
            OfflineDownloadLimit.NOT_ENOUGH_STORAGE -> OfflineLimitHit.STORAGE
            OfflineDownloadLimit.TOO_MANY_PACKS, OfflineDownloadLimit.NOT_ENOUGH_PACKS -> OfflineLimitHit.PACKS
            OfflineDownloadLimit.TOO_MANY_TILES -> when (val source = selection.value?.source) {
                is OfflineDownloadSource.Manual -> OfflineLimitHit.TILES_AREA.takeIf {
                    source.bounds.areaSquareKilometers() <= maxAreaSquareKilometers
                }
                else -> OfflineLimitHit.TILES_GPX
            }
            null -> null
        }
    }

    private fun startDownload() {
        val current = selection.value ?: return
        if (current.isStarting || !isOnline.value || !uiState.value.isDownloadEnabled) return
        if (isDrawnAreaOutOfLimits()) return

        val layers = current.options.filter { it.isSelected }.mapNotNull { layersById[it.id]?.layer }
        if (layers.isEmpty()) return

        selection.update { it?.copy(isStarting = true) }
        sendEffect(OfflineDownloadUiEffects.Started(current.source))
        startJob = viewModelScope.launch {
            val source = current.source.named()
            // Closing the panel drops the download while it is being named, not once its area is created
            withContext(NonCancellable) {
                val areaId = downloadManager.start(
                    kind = source.toOfflineAreaKind(),
                    sourceReference = source.toOfflineSourceReference(),
                    name = source.name.orEmpty(),
                    layers = layers,
                    geometry = source.toOfflineAreaGeometry(),
                )
                selection.update { it?.copy(source = source, areaId = areaId, isStarting = false) }
            }
        }
    }

    /**
     * A started download keeps going in the background.
     */
    private fun closeArea() {
        if (selection.value?.source !is OfflineDownloadSource.Manual) return
        startJob?.cancel()
        estimateJob?.cancel()
        selection.value = null
    }

    private suspend fun OfflineDownloadSource.named(): OfflineDownloadSource =
        when (this) {
            is OfflineDownloadSource.Gpx -> this
            is OfflineDownloadSource.Manual -> if (name != null) this else copy(name = nameResolver.name(bounds.center))
        }

    private fun pauseDownload() {
        val areaId = uiState.value.areaId ?: return
        analyticsService.logEvent(AnalyticsEvent.OfflineDownloadPaused)
        viewModelScope.launch { withContext(NonCancellable) { downloadManager.pause(areaId) } }
    }

    private fun resumeDownload() {
        val areaId = uiState.value.areaId ?: return
        if (!isOnline.value) return
        analyticsService.logEvent(AnalyticsEvent.OfflineDownloadResumed)
        downloadManager.resume(areaId, selection.value?.source?.toOfflineAreaGeometry())
    }

    private fun showCancelConfirm(isShown: Boolean) {
        selection.update { it?.copy(isCancelConfirmShown = isShown) }
    }

    /**
     * Deletes everything the download stored and closes the sheet, unless it finished while the user confirmed.
     */
    private fun cancelDownload() {
        showCancelConfirm(isShown = false)
        val state = uiState.value
        val areaId = state.areaId ?: return
        if (state.step != OfflineDownloadStep.DOWNLOADING) return
        selection.update { it?.copy(areaId = null, cancelledAreaIds = it.cancelledAreaIds + areaId) }
        sendEffect(OfflineDownloadUiEffects.Dismiss)
        viewModelScope.launch {
            // The sheet closes right away, which can clear this view model before the area is deleted
            withContext(NonCancellable) { downloadManager.cancel(areaId) }
            // The cancelled area's tiles are deleted: they count again
            estimateSizes()
        }
    }

    private fun retryDownload() {
        val source = selection.value?.source ?: return
        if (!isOnline.value) return
        uiState.value.areaId?.let { downloadManager.resume(it, source.toOfflineAreaGeometry()) }
    }

    private fun Selection.toUiState(
        areas: List<OfflineArea>,
        progress: Map<String, OfflineDownloadProgress>,
    ): OfflineDownloadUiState {
        val area = areas.firstOrNull { it.id == areaId } ?: areas.firstOrNull {
            !isDrawn && it.matches(source) && it.id !in cancelledAreaIds
        }
        val areaId = areaId ?: area?.id
        val areaProgress = areaId?.let { progress[it] }
        return when {
            areaId == null || (area == null && areaProgress == null) -> OfflineDownloadUiState(
                step = OfflineDownloadStep.SELECT_LAYERS,
                options = options,
                isStarting = isStarting,
            )
            areaProgress != null -> OfflineDownloadUiState(
                areaId = areaId,
                step = if (areaProgress.isFinished) OfflineDownloadStep.DONE else OfflineDownloadStep.DOWNLOADING,
                options = options,
                layerDownloads = areaProgress.layers.mapNotNull { (id, layer) ->
                    layersById[id]?.toLayerDownload(layer, options.estimatedBytes(id))
                },
                fraction = areaProgress.fraction,
                downloadedBytes = areaProgress.downloadedBytes,
                isComplete = areaProgress.isComplete,
                isPaused = areaProgress.isPaused && !areaProgress.isFinished,
                isCancelConfirmShown = isCancelConfirmShown && !areaProgress.isFinished,
                remainingTime = if (areaProgress.isFinished || areaProgress.isPaused) {
                    remainingTimeEstimator.reset()
                    null
                } else {
                    remainingTimeEstimator.remaining(
                        downloadId = areaId,
                        unfinishedLayers = areaProgress.layers
                            .filterValues { !it.isFinished }
                            .mapValues { (_, layer) -> layer.fraction },
                    )
                },
            )
            else -> area.toDoneUiState(options)
        }
    }

    /**
     * Downloaded before this app session: only its status is known, a stopped download continues on retry.
     */
    private fun OfflineArea?.toDoneUiState(options: List<OfflineLayerOption>): OfflineDownloadUiState {
        val isComplete = this?.status == OfflineAreaStatus.COMPLETE
        val fraction = if (isComplete) 1f else 0f
        return OfflineDownloadUiState(
            areaId = this?.id,
            step = OfflineDownloadStep.DONE,
            options = options,
            layerDownloads = this?.layers.orEmpty().mapNotNull { layer ->
                layersById[layer.id]?.let { info ->
                    OfflineLayerDownload(
                        id = layer.id,
                        title = info.title,
                        image = info.image,
                        unit = info.unit,
                        fraction = fraction,
                        isComplete = isComplete,
                        hasFailed = !isComplete,
                    )
                }
            },
            fraction = fraction,
            isComplete = isComplete,
        )
    }

    private fun sendEffect(uiEffect: OfflineDownloadUiEffects) {
        viewModelScope.launch {
            Logger.d { "UiEffect: $uiEffect" }
            _uiEffects.send(uiEffect)
        }
    }

    private fun initLogging() {
        uiState
            .onEach { Logger.d { "OfflineDownloadState: ${it.toString().trimLongLists()}" } }
            .launchIn(viewModelScope)
    }

    private companion object {
        val AREA_ESTIMATE_DEBOUNCE = 250.milliseconds
    }

    private data class Selection(
        val source: OfflineDownloadSource,
        val options: List<OfflineLayerOption>,
        val areaId: String? = null,
        val isStarting: Boolean = false,
        val isDrawn: Boolean = false,
        val availableBytes: Long? = null,
        val usedTilePacks: Long? = null,
        val trackAreaSquareKilometers: Double? = null,
        val isCancelConfirmShown: Boolean = false,
        /**
         * Still listed until their deletion finishes.
         */
        val cancelledAreaIds: Set<String> = emptySet(),
    )
}

private fun OfflineLayerInfo.toLayerDownload(progress: OfflineLayerProgress, estimatedBytes: Long?) =
    OfflineLayerDownload(
        id = layer.id,
        title = title,
        image = image,
        unit = unit,
        fraction = progress.fraction,
        completedCount = progress.completed,
        totalCount = progress.total,
        downloadedBytes = progress.downloadedBytes,
        expectedBytes = when {
            progress.isComplete -> progress.downloadedBytes
            estimatedBytes == null -> null
            else -> progress.downloadedBytes + layer.remainingBytes(progress, estimatedBytes)
        },
        isComplete = progress.isComplete,
        hasFailed = progress.isFinished && !progress.isComplete,
        failure = progress.error,
    )

/**
 * What an unfinished layer still downloads. The estimate is only an average and leaves out the packs other areas store,
 * so the downloaded size can pass it long before the end.
 */
private fun OfflineLayer.remainingBytes(progress: OfflineLayerProgress, estimatedBytes: Long): Long =
    when {
        progress.total == 0L -> maxOf(estimatedBytes - progress.downloadedBytes, 0L)
        this is OfflineLayer.Raster -> (progress.total - progress.completed) * averageRasterTileBytes(layer.layerKey)
        progress.downloadedBytes < estimatedBytes -> estimatedBytes - progress.downloadedBytes
        else -> (estimatedBytes * (1.0 - progress.fraction)).toLong()
    }

private fun List<OfflineLayerOption>.estimatedBytes(id: String): Long? =
    (firstOrNull { it.id == id }?.estimate as? OfflineSizeEstimate.Ready)?.sizeBytes

private fun OfflineArea.matches(source: OfflineDownloadSource): Boolean {
    val reference = when (kind) {
        OfflineAreaKind.GPX -> gpxOfflineSourceReference(sourceReference)
        OfflineAreaKind.MANUAL -> sourceReference
    }
    return kind == source.toOfflineAreaKind() && reference == source.toOfflineSourceReference()
}
