package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.StoredTile
import kotlinx.coroutines.flow.Flow

interface OfflineTileStore {
    /**
     * Emits after tiles were saved or deleted.
     */
    val changes: Flow<Unit>

    /**
     * The tile URL of a `file://` raster source drawing the stored tiles of [layerKey].
     */
    fun tileUrlTemplate(layerKey: String): String

    suspend fun addAreaTiles(areaId: String, layerKey: String, tiles: Collection<MapTile>)

    suspend fun areaTileCount(areaId: String, layerKey: String): Int

    /**
     * The tiles of the area not stored yet: what a new or resumed download still has to fetch.
     */
    suspend fun missingTiles(areaId: String, layerKey: String): List<MapTile>

    /**
     * Every tile of the area with the ETag of its stored copy, null when it has none: what a refresh fetches again.
     */
    suspend fun areaTileEtags(areaId: String, layerKey: String): Map<MapTile, String?>

    /**
     * Saves a downloaded tile. An empty (fully transparent) tile gets no file, only its record.
     */
    suspend fun saveTile(
        layerKey: String,
        tile: MapTile,
        bytes: ByteArray,
        isEmpty: Boolean,
        etag: String?,
    )

    suspend fun storedTiles(): List<StoredTile>

    /**
     * Total size of the area's stored tile files.
     */
    suspend fun areaSizeBytes(areaId: String): Long

    /**
     * Total size of the area's stored tile files of one layer.
     */
    suspend fun areaLayerSizeBytes(areaId: String, layerKey: String): Long

    /**
     * The number of the area's tiles already stored.
     */
    suspend fun areaStoredTileCount(areaId: String): Int

    /**
     * Total size of every stored tile file, each counted once.
     */
    suspend fun totalSizeBytes(): Long

    /**
     * Deletes stored tiles, keeping them in their areas: a later download fetches them again.
     */
    suspend fun deleteTiles(layerKey: String, tiles: Collection<MapTile>)

    /**
     * Deletes the area and every tile file no other area needs.
     */
    suspend fun deleteArea(areaId: String)

    /**
     * Deletes the files in the tile folder that no stored tile's record points at.
     */
    suspend fun deleteUnrecordedFiles()
}
