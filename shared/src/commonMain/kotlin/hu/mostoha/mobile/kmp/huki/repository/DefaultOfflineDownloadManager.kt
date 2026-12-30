package hu.mostoha.mobile.kmp.huki.repository

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOrigin
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineDownloadOrigin
import hu.mostoha.mobile.kmp.huki.service.AppForegroundMonitor
import hu.mostoha.mobile.kmp.huki.service.NetworkMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * [scope] must be single threaded (the main thread): it guards the running jobs.
 *
 * Offline every tile request fails only after its retries: a lost connection stops the downloads instead, and they
 * start again once the device is back online. Leaving the app stops them the same way once the platform gives no more
 * background time, and they continue when the app is back.
 */
class DefaultOfflineDownloadManager(
    private val repository: OfflineRepository,
    private val networkMonitor: NetworkMonitor,
    private val foregroundMonitor: AppForegroundMonitor,
    private val reporter: OfflineDownloadReporter,
    private val scope: CoroutineScope,
    private val workDispatcher: CoroutineDispatcher,
) : OfflineDownloadManager {
    private val downloads = mutableMapOf<String, RunningDownload>()

    /**
     * The downloads stopped by a lost connection or by leaving the app, by area id.
     */
    private val pausedRequests = mutableMapOf<String, DownloadRequest>()

    /**
     * The downloads the user paused, by area id: unlike [pausedRequests] they wait for [resume].
     */
    private val userPausedRequests = mutableMapOf<String, DownloadRequest>()
    private var isOnline = true
    private var isInForeground = true

    private val canRun: Boolean
        get() = isOnline && isInForeground

    private val _progress = MutableStateFlow<Map<String, OfflineDownloadProgress>>(emptyMap())
    override val progress: StateFlow<Map<String, OfflineDownloadProgress>> = _progress.asStateFlow()

    override val areas: Flow<List<OfflineArea>> = repository.areas

    init {
        scope.launch {
            networkMonitor.isOnline.collect { isOnline ->
                this@DefaultOfflineDownloadManager.isOnline = isOnline
                updateRunning()
            }
        }
        scope.launch {
            foregroundMonitor.canRunWork.collect { canRunWork ->
                isInForeground = canRunWork
                updateRunning()
            }
        }
        scope.launch { deleteLeftovers() }
    }

    private suspend fun deleteLeftovers() {
        try {
            withContext(workDispatcher) { repository.deleteLeftovers() }
        } catch (exception: CancellationException) {
            throw exception
        } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
            Logger.e(exception) { "Offline: failed to delete the maps without an area." }
        }
    }

    override suspend fun start(
        kind: OfflineAreaKind,
        sourceReference: String,
        name: String,
        layers: List<OfflineLayer>,
        geometry: OfflineAreaGeometry,
    ): String {
        val area = repository.createArea(kind, sourceReference, name, layers)
        launchDownload(area.id, DownloadRequest(geometry))
        return area.id
    }

    override fun resume(areaId: String, geometry: OfflineAreaGeometry?) {
        val request = userPausedRequests.remove(areaId) ?: DownloadRequest(geometry)
        updatePaused(areaId, isPaused = false)
        launchDownload(areaId, request)
    }

    override suspend fun pause(areaId: String) {
        val request = downloads[areaId]?.request ?: pausedRequests.remove(areaId) ?: return
        downloads.remove(areaId)?.job?.cancelAndJoin()
        updateWorkRunning()
        userPausedRequests[areaId] = request
        updatePaused(areaId, isPaused = true)
    }

    override suspend fun showPaused(areaId: String) {
        if (areaId in _progress.value) return
        val stored = withContext(workDispatcher) { repository.storedProgress(areaId) } ?: return
        // A download started meanwhile keeps its own progress
        _progress.update { progress ->
            if (areaId in progress) progress else progress + (areaId to stored.copy(isPaused = true))
        }
    }

    override fun refresh(areaId: String) {
        launchDownload(areaId, DownloadRequest(geometry = null, isRefresh = true))
    }

    override suspend fun cancel(areaId: String) {
        val request = downloads[areaId]?.request ?: pausedRequests[areaId] ?: userPausedRequests[areaId]
        pausedRequests.remove(areaId)
        userPausedRequests.remove(areaId)
        downloads.remove(areaId)?.job?.cancelAndJoin()
        updateWorkRunning()
        // Reported once the job is stopped: it could still finish and report itself while the origin is read
        if (request != null) reporter.cancelled(areaId, origin(areaId, request), _progress.value[areaId])
        _progress.update { it - areaId }
        repository.deleteArea(areaId)
    }

    private suspend fun updateRunning() {
        if (canRun) resumePaused() else pauseRunning()
    }

    private fun launchDownload(areaId: String, request: DownloadRequest) {
        if (downloads[areaId]?.job?.isActive == true) return
        reporter.started(areaId)
        if (!canRun) {
            pausedRequests[areaId] = request
            return
        }

        pausedRequests.remove(areaId)
        // A refresh downloads every tile again, so it counts its bytes from zero
        val previous = if (request.isRefresh) null else _progress.value[areaId]
        val job = scope.launch(start = CoroutineStart.LAZY) {
            var lastProgress: OfflineDownloadProgress? = null
            try {
                repository.download(areaId, request.geometry, request.isRefresh)
                    .flowOn(workDispatcher)
                    .conflate()
                    .collect { runProgress ->
                        val progress = previous?.let { runProgress.continuing(it) } ?: runProgress
                        lastProgress = progress
                        _progress.update { it + (areaId to progress) }
                    }
                lastProgress?.takeIf { it.isFinished }?.let { reporter.finished(areaId, origin(areaId, request), it) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
                Logger.e(exception) { "Offline: download failed." }
                reporter.failed(areaId, origin(areaId, request), lastProgress, exception)
            } finally {
                if (downloads[areaId]?.job == coroutineContext[Job]) {
                    downloads.remove(areaId)
                    updateWorkRunning()
                }
            }
        }
        downloads[areaId] = RunningDownload(job, request)
        updateWorkRunning()
        job.start()
    }

    /**
     * Offline the progress shows the stop; leaving the app keeps it, the download continues on return.
     */
    private suspend fun pauseRunning() {
        downloads.toMap().forEach { (areaId, download) ->
            // Paused or cancelled by the user while an earlier one stopped
            if (downloads[areaId] !== download) return@forEach
            downloads.remove(areaId)
            // Before the job stops: a pause or cancel meanwhile must find the request
            pausedRequests[areaId] = download.request
            download.job.cancelAndJoin()
            // Not for one the user paused or cancelled meanwhile: it would lose its paused state
            if (!isOnline && areaId in pausedRequests) {
                _progress.update { progress ->
                    progress[areaId]?.let { progress + (areaId to it.stoppedOffline()) } ?: progress
                }
            }
        }
        updateWorkRunning()
    }

    private fun updatePaused(areaId: String, isPaused: Boolean) {
        _progress.update { progress ->
            progress[areaId]?.let { progress + (areaId to it.copy(isPaused = isPaused)) } ?: progress
        }
    }

    private fun resumePaused() {
        pausedRequests.toMap().forEach { (areaId, request) -> launchDownload(areaId, request) }
    }

    private suspend fun origin(areaId: String, request: DownloadRequest): OfflineDownloadOrigin {
        if (request.isRefresh) return OfflineDownloadOrigin.REFRESH
        val kind = repository.areas.first().firstOrNull { it.id == areaId }?.kind
        return kind?.toOfflineDownloadOrigin() ?: OfflineDownloadOrigin.GPX
    }

    private fun updateWorkRunning() {
        foregroundMonitor.setWorkRunning(downloads.isNotEmpty())
    }

    private class RunningDownload(
        val job: Job,
        val request: DownloadRequest,
    )

    /**
     * A paused refresh starts over as a refresh: the tiles it already fetched answer "not modified" then.
     */
    private data class DownloadRequest(
        val geometry: OfflineAreaGeometry?,
        val isRefresh: Boolean = false,
    )
}

/**
 * A raster layer counts the bytes of one run, so a continued download adds the earlier ones. A Mapbox layer counts
 * every byte it stored, but from zero again in each run: its size stays until the count passes it.
 */
private fun OfflineDownloadProgress.continuing(previous: OfflineDownloadProgress): OfflineDownloadProgress =
    copy(
        layers = layers.mapValues { (layerId, layer) ->
            val previousBytes = previous.layers[layerId]?.downloadedBytes ?: 0L
            layer.copy(
                downloadedBytes = if (layerId.startsWith(OfflineLayer.RASTER_ID_PREFIX)) {
                    previousBytes + layer.downloadedBytes
                } else {
                    maxOf(previousBytes, layer.downloadedBytes)
                },
            )
        },
    )

private fun OfflineDownloadProgress.stoppedOffline() =
    OfflineDownloadProgress(
        layers.mapValues { (_, layer) ->
            if (layer.isFinished) layer else layer.copy(isFinished = true, error = OfflineDownloadError.NO_CONNECTION)
        },
    )
