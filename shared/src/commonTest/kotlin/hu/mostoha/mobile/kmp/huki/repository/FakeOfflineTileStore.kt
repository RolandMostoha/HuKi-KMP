package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.StoredTile
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeOfflineTileStore : OfflineTileStore {
    val areaTiles = mutableMapOf<String, MutableSet<Pair<String, MapTile>>>()
    val savedTiles = mutableMapOf<Pair<String, MapTile>, SavedTile>()
    var deleteUnrecordedFilesCount = 0
    override val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun tileUrlTemplate(layerKey: String): String = "file:///tiles/$layerKey/{z}/{x}/{y}"

    override suspend fun addAreaTiles(areaId: String, layerKey: String, tiles: Collection<MapTile>) {
        areaTiles.getOrPut(areaId) { mutableSetOf() } += tiles.map { layerKey to it }
    }

    override suspend fun areaTileCount(areaId: String, layerKey: String): Int = areaTiles[areaId].orEmpty().count { it.first == layerKey }

    override suspend fun missingTiles(areaId: String, layerKey: String): List<MapTile> = areaTiles[areaId].orEmpty().filter { it.first == layerKey && it !in savedTiles }.map { it.second }

    override suspend fun areaTileEtags(areaId: String, layerKey: String): Map<MapTile, String?> = areaTiles[areaId].orEmpty().filter { it.first == layerKey }.associate { it.second to savedTiles[it]?.etag }

    override suspend fun saveTile(
        layerKey: String,
        tile: MapTile,
        bytes: ByteArray,
        isEmpty: Boolean,
        etag: String?,
    ) {
        savedTiles[layerKey to tile] = SavedTile(bytes.size, isEmpty, etag)
    }

    override suspend fun storedTiles(): List<StoredTile> = savedTiles.map { (key, saved) -> StoredTile(key.first, key.second, saved.isEmpty) }

    override suspend fun areaStoredTileCount(areaId: String): Int = areaTiles[areaId].orEmpty().count { it in savedTiles }

    override suspend fun areaLayerSizeBytes(areaId: String, layerKey: String): Long = areaTiles[areaId].orEmpty().filter { it.first == layerKey }.sumOf { savedTiles[it]?.size?.toLong() ?: 0L }

    override suspend fun areaSizeBytes(areaId: String): Long = areaTiles[areaId].orEmpty().sumOf { savedTiles[it]?.size?.toLong() ?: 0L }

    override suspend fun totalSizeBytes(): Long = savedTiles.values.sumOf { it.size.toLong() }

    override suspend fun deleteTiles(layerKey: String, tiles: Collection<MapTile>) {
        tiles.forEach { savedTiles.remove(layerKey to it) }
    }

    override suspend fun deleteUnrecordedFiles() {
        deleteUnrecordedFilesCount++
    }

    override suspend fun deleteArea(areaId: String) {
        val removed = areaTiles.remove(areaId).orEmpty()
        val stillUsed = areaTiles.values.flatten().toSet()
        (removed - stillUsed).forEach { savedTiles.remove(it) }
    }

    data class SavedTile(
        val size: Int,
        val isEmpty: Boolean,
        val etag: String?,
    )
}
