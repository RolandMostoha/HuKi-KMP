package hu.mostoha.mobile.kmp.huki.repository

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.database.OfflineTileDao
import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaTileEntity
import hu.mostoha.mobile.kmp.huki.model.db.OfflineTileEntity
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.StoredTile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import kotlin.random.Random
import kotlin.time.Clock

/**
 * Tile files live at `<rootDirectory>/<layerKey>/<z>/<x>/<y>`, so Mapbox can read them through a `file://` URL.
 * A file is always written before its record, so a record never points at a missing file.
 */
class DefaultOfflineTileStore(
    private val dao: OfflineTileDao,
    private val fileSystem: FileSystem,
    private val rootDirectory: Path,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher,
) : OfflineTileStore {
    private val _changes =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val changes: Flow<Unit> = _changes.asSharedFlow()

    /**
     * Held while a tile has its file but not its record yet, so [deleteUnrecordedFiles] never sees that state.
     */
    private val saveMutex = Mutex()

    override fun tileUrlTemplate(layerKey: String): String {
        requireValidLayerKey(layerKey)
        return "file://" + rootDirectory.toString().encodeUrlPath() + "/$layerKey/{z}/{x}/{y}"
    }

    override suspend fun addAreaTiles(areaId: String, layerKey: String, tiles: Collection<MapTile>) {
        requireValidLayerKey(layerKey)
        dao.insertAreaTiles(tiles.map { OfflineAreaTileEntity(areaId, layerKey, it.z, it.x, it.y) })
    }

    override suspend fun areaTileCount(areaId: String, layerKey: String): Int = dao.countAreaTiles(areaId, layerKey)

    override suspend fun missingTiles(areaId: String, layerKey: String): List<MapTile> =
        dao.getMissingAreaTiles(areaId, layerKey).map { MapTile(it.z, it.x, it.y) }

    override suspend fun areaTileEtags(areaId: String, layerKey: String): Map<MapTile, String?> =
        dao.getAreaTileEtags(areaId, layerKey).associate { MapTile(it.z, it.x, it.y) to it.etag }

    override suspend fun saveTile(
        layerKey: String,
        tile: MapTile,
        bytes: ByteArray,
        isEmpty: Boolean,
        etag: String?,
    ) {
        requireValidLayerKey(layerKey)
        saveMutex.withLock {
            writeFile(layerKey, tile, bytes, isEmpty)
            dao.upsertTile(
                OfflineTileEntity(
                    layerKey = layerKey,
                    z = tile.z,
                    x = tile.x,
                    y = tile.y,
                    isEmpty = isEmpty,
                    sizeBytes = if (isEmpty) 0 else bytes.size.toLong(),
                    etag = etag,
                    downloadedAt = clock.now().toEpochMilliseconds(),
                ),
            )
        }
        _changes.tryEmit(Unit)
    }

    private suspend fun writeFile(
        layerKey: String,
        tile: MapTile,
        bytes: ByteArray,
        isEmpty: Boolean,
    ) = withContext(dispatcher) {
        val file = tilePath(layerKey, tile)
        if (isEmpty) {
            fileSystem.delete(file, mustExist = false)
        } else {
            val parent = requireNotNull(file.parent)
            fileSystem.createDirectories(parent)
            val temporary = parent / "${tile.y}.${Random.nextLong().toULong()}.tmp"
            fileSystem.write(temporary) { write(bytes) }
            fileSystem.atomicMove(temporary, file)
        }
    }

    override suspend fun storedTiles(): List<StoredTile> =
        dao.getAllTiles().map { StoredTile(it.layerKey, MapTile(it.z, it.x, it.y), it.isEmpty) }

    override suspend fun areaSizeBytes(areaId: String): Long = dao.getAreaTiles(areaId).sumOf { it.sizeBytes }

    override suspend fun areaLayerSizeBytes(areaId: String, layerKey: String): Long =
        dao.getAreaTiles(areaId).filter { it.layerKey == layerKey }.sumOf { it.sizeBytes }

    override suspend fun areaStoredTileCount(areaId: String): Int = dao.countStoredAreaTiles(areaId)

    override suspend fun totalSizeBytes(): Long = dao.getTotalSizeBytes()

    override suspend fun deleteTiles(layerKey: String, tiles: Collection<MapTile>) {
        requireValidLayerKey(layerKey)
        dao.deleteTiles(layerKey, tiles.map { Triple(it.z, it.x, it.y) })
        deleteFiles(layerKey, tiles)
        _changes.tryEmit(Unit)
    }

    override suspend fun deleteArea(areaId: String) {
        // Records go first: a file left behind by a failed delete is harmless and overwritten by a later download
        val orphans = dao.deleteArea(areaId)
        orphans.filterNot { it.isEmpty }.groupBy { it.layerKey }.forEach { (layerKey, entities) ->
            deleteFiles(layerKey, entities.map { MapTile(it.z, it.x, it.y) })
        }
        _changes.tryEmit(Unit)
    }

    override suspend fun deleteUnrecordedFiles() =
        saveMutex.withLock {
            val recorded = dao.getAllTiles()
                .filterNot { it.isEmpty }
                .mapTo(mutableSetOf()) { tilePath(it.layerKey, MapTile(it.z, it.x, it.y)) }
            withContext(dispatcher) {
                val unrecorded = tileFiles().filterNot { it in recorded }
                if (unrecorded.isEmpty()) return@withContext
                Logger.w { "Offline: deleting ${unrecorded.size} tile files without a record." }
                unrecorded.forEach { file ->
                    try {
                        fileSystem.delete(file, mustExist = false)
                    } catch (exception: IOException) {
                        Logger.w(exception) { "Offline: failed to delete tile file $file" }
                    }
                }
                deleteEmptyDirectories()
            }
        }

    private fun tileFiles(): List<Path> =
        fileSystem.listOrNull(rootDirectory).orEmpty()
            .flatMap { layerDirectory -> fileSystem.listOrNull(layerDirectory).orEmpty() }
            .flatMap { zDirectory -> fileSystem.listOrNull(zDirectory).orEmpty() }
            .flatMap { xDirectory -> fileSystem.listOrNull(xDirectory).orEmpty() }

    private suspend fun deleteFiles(layerKey: String, tiles: Collection<MapTile>) =
        withContext(dispatcher) {
            tiles.forEach { tile ->
                try {
                    fileSystem.delete(tilePath(layerKey, tile), mustExist = false)
                } catch (exception: IOException) {
                    Logger.w(exception) { "Offline: failed to delete tile $layerKey/${tile.z}/${tile.x}" }
                }
            }
            deleteEmptyDirectories()
        }

    /**
     * Every layer's folders, so folders an earlier delete left behind go too.
     */
    private fun deleteEmptyDirectories() {
        fileSystem.listOrNull(rootDirectory)?.forEach { layerDirectory ->
            fileSystem.listOrNull(layerDirectory)?.forEach { zDirectory ->
                fileSystem.listOrNull(zDirectory)?.forEach { xDirectory -> deleteIfEmpty(xDirectory) }
                deleteIfEmpty(zDirectory)
            }
            deleteIfEmpty(layerDirectory)
        }
    }

    private fun deleteIfEmpty(directory: Path) {
        try {
            if (fileSystem.listOrNull(directory)?.isEmpty() == true) fileSystem.delete(directory, mustExist = false)
        } catch (exception: IOException) {
            // A download wrote into it meanwhile
            Logger.d { "Offline: kept tile folder $directory: ${exception.message}" }
        }
    }

    private fun tilePath(layerKey: String, tile: MapTile): Path =
        rootDirectory / layerKey / tile.z.toString() / tile.x.toString() / tile.y.toString()

    private fun requireValidLayerKey(layerKey: String) {
        require(LAYER_KEY_REGEX.matches(layerKey)) { "Layer key must be [a-z0-9-]+, it is a folder and a URL part" }
    }

    private fun String.encodeUrlPath(): String =
        buildString {
            this@encodeUrlPath.encodeToByteArray().forEach { byte ->
                val char = byte.toInt().toChar()
                if (byte >= 0 && (char.isLetterOrDigit() || char in URL_PATH_SAFE)) {
                    append(char)
                } else {
                    append('%').append((byte.toInt() and BYTE_MASK).toString(HEX_RADIX).uppercase().padStart(2, '0'))
                }
            }
        }

    private companion object {
        val LAYER_KEY_REGEX = Regex("[a-z0-9-]+")
        const val URL_PATH_SAFE = "/-._~"
        const val BYTE_MASK = 0xFF
        const val HEX_RADIX = 16
    }
}
