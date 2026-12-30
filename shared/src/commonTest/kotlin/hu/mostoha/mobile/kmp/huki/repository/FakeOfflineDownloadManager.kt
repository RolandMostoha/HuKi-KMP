package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

class FakeOfflineDownloadManager(private val repository: OfflineRepository? = null) : OfflineDownloadManager {
    override val areas = MutableStateFlow<List<OfflineArea>>(emptyList())
    override val progress = MutableStateFlow<Map<String, OfflineDownloadProgress>>(emptyMap())
    val started = mutableListOf<Started>()
    val resumed = mutableListOf<String>()
    val resumedGeometries = mutableListOf<OfflineAreaGeometry?>()
    val cancelled = mutableListOf<String>()
    val paused = mutableListOf<String>()
    val shownPaused = mutableListOf<String>()
    val refreshed = mutableListOf<String>()

    override suspend fun start(
        kind: OfflineAreaKind,
        sourceReference: String,
        name: String,
        layers: List<OfflineLayer>,
        geometry: OfflineAreaGeometry,
    ): String {
        val id = "area-${started.size + 1}"
        started += Started(kind, sourceReference, name, layers, geometry)
        areas.update { it + area(id, sourceReference, layers, OfflineAreaStatus.DOWNLOADING, kind) }
        progress.update { it + (id to OfflineDownloadProgress(layers.associate { it.id to OfflineLayerProgress() })) }
        return id
    }

    override fun resume(areaId: String, geometry: OfflineAreaGeometry?) {
        resumed += areaId
        resumedGeometries += geometry
        progress.update { progress ->
            progress[areaId]?.let { progress + (areaId to it.copy(isPaused = false)) } ?: progress
        }
    }

    override suspend fun pause(areaId: String) {
        paused += areaId
        progress.update { progress ->
            progress[areaId]?.let { progress + (areaId to it.copy(isPaused = true)) } ?: progress
        }
    }

    override suspend fun showPaused(areaId: String) {
        shownPaused += areaId
        val area = areas.value.firstOrNull { it.id == areaId } ?: return
        val stored = area.layers.associate { it.id to OfflineLayerProgress(completed = 5, total = 10, downloadedBytes = 500) }
        progress.update { it + (areaId to OfflineDownloadProgress(stored, isPaused = true)) }
    }

    override fun refresh(areaId: String) {
        refreshed += areaId
    }

    override suspend fun cancel(areaId: String) {
        cancelled += areaId
        progress.update { it - areaId }
        areas.update { areas -> areas.filterNot { it.id == areaId } }
        repository?.deleteArea(areaId)
    }

    data class Started(
        val kind: OfflineAreaKind,
        val sourceReference: String,
        val name: String,
        val layers: List<OfflineLayer>,
        val geometry: OfflineAreaGeometry,
    )

    companion object {
        fun area(
            id: String,
            sourceReference: String,
            layers: List<OfflineLayer>,
            status: OfflineAreaStatus,
            kind: OfflineAreaKind = OfflineAreaKind.GPX,
        ) = OfflineArea(
            id = id,
            kind = kind,
            sourceReference = sourceReference,
            name = "Area",
            corridorRadius = OfflineArea.GPX_CORRIDOR_RADIUS,
            layers = layers,
            status = status,
            createdAt = Instant.fromEpochMilliseconds(0),
        )
    }
}
