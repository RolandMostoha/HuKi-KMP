package hu.mostoha.mobile.kmp.huki.repository

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxStoredPack
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileStoreUsage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import kotlin.time.Duration.Companion.milliseconds

/**
 * Reads Mapbox's internal tile store database, since its public API only reports each region on its own: every region
 * also lists the low zoom packs all regions share. The schema is Mapbox's own, check it on every Mapbox update
 * (`tools/docs/OFFLINE_MAPS.md`).
 *
 * Only ever opens a copy: Mapbox has its own SQLite, and two SQLite copies in one process on the same file drop each
 * other's locks, which crashes Mapbox (SIGBUS) and can corrupt its database.
 */
class DefaultMapboxTileStoreUsageReader(
    private val databasePath: Path,
    private val fileSystem: FileSystem,
    private val dispatcher: CoroutineDispatcher,
    private val driver: BundledSQLiteDriver = BundledSQLiteDriver(),
    private val snapshotDirectory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "mapbox_tile_store_snapshot",
) : MapboxTileStoreUsageReader {
    private val snapshotMutex = Mutex()

    override suspend fun usage(): MapboxTileStoreUsage =
        withContext(dispatcher) {
            if (!fileSystem.exists(databasePath)) return@withContext MapboxTileStoreUsage(bytes = 0, tilePacks = 0)

            withSnapshot { it.readUsage() }
        }

    override suspend fun storedPacks(regionIds: Collection<String>): List<MapboxStoredPack> =
        withContext(dispatcher) {
            if (regionIds.isEmpty() || !fileSystem.exists(databasePath)) return@withContext emptyList()

            withSnapshot { it.readStoredPacks(regionIds.toList()) }
        }

    private suspend fun <T> withSnapshot(read: (SQLiteConnection) -> T): T =
        snapshotMutex.withLock {
            try {
                driver.open(copyDatabase().toString()).use(read)
            } finally {
                fileSystem.deleteRecursively(snapshotDirectory, mustExist = false)
            }
        }

    /**
     * The write-ahead log holds the latest writes, and Mapbox moves them into the database file from time to time: a
     * copy is only consistent when that did not happen meanwhile.
     */
    private suspend fun copyDatabase(): Path {
        val snapshotPath = snapshotDirectory / databasePath.name
        repeat(MAX_COPY_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(COPY_RETRY_DELAY)
            fileSystem.deleteRecursively(snapshotDirectory, mustExist = false)
            fileSystem.createDirectories(snapshotDirectory)
            val before = fileSystem.metadata(databasePath)
            fileSystem.copy(databasePath, snapshotPath)
            val writeAheadLog = databasePath.writeAheadLog()
            if (fileSystem.exists(writeAheadLog)) fileSystem.copy(writeAheadLog, snapshotPath.writeAheadLog())
            val after = fileSystem.metadata(databasePath)
            if (before.size == after.size && before.lastModifiedAtMillis == after.lastModifiedAtMillis) {
                return snapshotPath
            }
        }
        throw IOException("Mapbox tile store: changed during every copy")
    }

    private fun Path.writeAheadLog(): Path = requireNotNull(parent) / "$name-wal"

    private fun SQLiteConnection.readStoredPacks(regionIds: List<String>): List<MapboxStoredPack> =
        prepare(storedPacksQuery(regionIds.size)).use { statement ->
            regionIds.forEachIndexed { index, id -> statement.bindText(index + 1, id) }
            buildList {
                while (statement.step()) {
                    val tile = MapTile(
                        z = statement.getInt(0) shr PACK_LEVEL_ZOOM_SHIFT,
                        x = statement.getInt(1),
                        y = statement.getInt(2),
                    )
                    add(MapboxStoredPack(tile, bytes = statement.getLong(PACK_BYTES_COLUMN)))
                }
            }
        }

    private fun SQLiteConnection.readUsage(): MapboxTileStoreUsage =
        prepare(USAGE_QUERY).use { statement ->
            check(statement.step()) { "Mapbox tile store: no usage row" }
            MapboxTileStoreUsage(
                bytes = statement.getLong(1) + statement.getLong(2),
                tilePacks = statement.getLong(0),
            )
        }

    companion object {
        /**
         * A pack's `level` keeps its zoom in the bits above the lowest 8.
         */
        private const val PACK_LEVEL_ZOOM_SHIFT = 8
        private const val PACK_BYTES_COLUMN = 3
        private const val MAX_COPY_ATTEMPTS = 5
        private val COPY_RETRY_DELAY = 50.milliseconds

        /**
         * Tiles and resources no group refers to are left from deleted regions, waiting for Mapbox to evict them.
         */
        private const val USAGE_QUERY = """
            SELECT
                (SELECT COUNT(*) FROM tiles WHERE id IN (SELECT tile_id FROM group_tiles)),
                (SELECT COALESCE(SUM(bytes), 0) FROM tiles WHERE id IN (SELECT tile_id FROM group_tiles)),
                (SELECT COALESCE(SUM(bytes), 0) FROM resources WHERE id IN (SELECT resource_id FROM group_resources))
        """

        private fun storedPacksQuery(regionCount: Int): String =
            """
            SELECT level, x, y, bytes FROM tiles
            WHERE bytes IS NOT NULL
                AND id IN (SELECT tile_id FROM group_tiles)
                AND variant_id IN (
                    SELECT DISTINCT tiles.variant_id FROM tiles
                    JOIN group_tiles ON group_tiles.tile_id = tiles.id
                    JOIN groups ON groups.id = group_tiles.group_id
                    WHERE groups.name IN (${List(regionCount) { "?" }.joinToString()})
                )
            """
    }
}
