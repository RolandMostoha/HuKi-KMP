package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

class FakeOfflineRepository(
    areas: List<OfflineArea> = emptyList(),
    var storage: OfflineStorage = OfflineStorage(emptyMap(), usedBytes = 0, mapboxTilePacks = 0),
) : OfflineRepository {
    override val areas = MutableStateFlow(areas)
    val deletedAreaIds = mutableListOf<String>()
    val failingAreaIds = mutableSetOf<String>()
    val followedRenames = mutableListOf<Pair<String, String>>()
    var clearMapCacheCount = 0

    override suspend fun createArea(
        kind: OfflineAreaKind,
        sourceReference: String,
        name: String,
        layers: List<OfflineLayer>,
    ): OfflineArea = error("Not used")

    override fun download(
        areaId: String,
        geometry: OfflineAreaGeometry?,
        refresh: Boolean,
    ): Flow<OfflineDownloadProgress> = emptyFlow()

    override suspend fun storedProgress(areaId: String): OfflineDownloadProgress? = null

    override suspend fun storage(): OfflineStorage = storage

    override suspend fun renameArea(areaId: String, name: String) {
        areas.value = areas.value.map { if (it.id == areaId) it.copy(name = name) else it }
    }

    override suspend fun followRenamedGpx(file: GpxFileItem, renamedFileUri: String) {
        followedRenames += file.fileUri to renamedFileUri
    }

    override suspend fun deleteArea(areaId: String) {
        if (areaId in failingAreaIds) throw IllegalStateException("Delete failed")
        deletedAreaIds += areaId
        areas.value = areas.value.filterNot { it.id == areaId }
    }

    override suspend fun deleteLeftovers() = Unit

    override suspend fun clearMapCache() {
        clearMapCacheCount++
    }
}
