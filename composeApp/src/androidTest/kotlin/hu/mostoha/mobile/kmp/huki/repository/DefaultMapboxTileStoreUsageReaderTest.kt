package hu.mostoha.mobile.kmp.huki.repository

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import hu.mostoha.mobile.kmp.huki.TestContext.appContext
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxStoredPack
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileStoreUsage
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
@MediumTest
class DefaultMapboxTileStoreUsageReaderTest {

    private val fileSystem = FileSystem.SYSTEM
    private val directory: Path = appContext.cacheDir.resolve("mapbox_tile_store_test").absolutePath.toPath()
    private val databasePath = directory / "metadata.db"
    private val reader = DefaultMapboxTileStoreUsageReader(databasePath, fileSystem, Dispatchers.IO)

    @After
    fun cleanUp() {
        fileSystem.deleteRecursively(directory)
    }

    @Test
    fun givenNoTileStore_whenUsage_thenNothingIsUsed() =
        runTest {
            val actual = reader.usage()

            actual shouldBe MapboxTileStoreUsage(bytes = 0, tilePacks = 0)
        }

    @Test
    fun givenRegionsSharingPacks_whenUsage_thenSharedPacksCountOnceAndOrphansNot() =
        runTest {
            createTileStore(
                // Packs 1-2 shared by both regions, 3 of region 2 only, 4 left from a deleted region
                "INSERT INTO tiles (id, bytes) VALUES (1, 100), (2, 200), (3, 30), (4, 4000)",
                "INSERT INTO group_tiles (group_id, tile_id) VALUES (1, 1), (1, 2), (2, 1), (2, 2), (2, 3)",
                "INSERT INTO resources (id, bytes) VALUES (1, 5), (2, 7000)",
                "INSERT INTO group_resources (group_id, resource_id) VALUES (3, 1)",
            )

            val actual = reader.usage()

            actual shouldBe MapboxTileStoreUsage(bytes = 335, tilePacks = 3)
        }

    @Test
    fun givenPacksOfSeveralStyles_whenStoredPacks_thenOnlyTheRegionTilesetsDownloadedPacksAreListed() =
        runTest {
            createTileStore(
                "INSERT INTO groups (id, name) VALUES (1, 'outdoors-area'), (2, 'satellite-area'), (3, 'other-area')",
                // Variant 1 used by the outdoors area, also stored for the other area; variant 2 is satellite only
                "INSERT INTO tiles (id, variant_id, level, x, y, bytes) VALUES " +
                    "(1, 1, 5, 0, 0, 100), (2, 1, 1540, 35, 22, 200), (3, 1, 2819, 1131, 714, 30), " +
                    "(4, 2, 5, 0, 0, 999), (5, 1, 2819, 1132, 714, NULL), (6, 1, 2819, 1, 1, 7)",
                "INSERT INTO group_tiles (group_id, tile_id) VALUES (1, 1), (1, 2), (3, 3), (2, 4), (1, 5)",
            )

            val actual = reader.storedPacks(listOf("outdoors-area"))

            actual shouldBe listOf(
                MapboxStoredPack(MapTile(0, 0, 0), bytes = 100),
                MapboxStoredPack(MapTile(6, 35, 22), bytes = 200),
                MapboxStoredPack(MapTile(11, 1131, 714), bytes = 30),
            )
        }

    @Test
    fun givenBrieflyLockedTileStore_whenStoredPacks_thenItWaitsForTheLock() =
        runTest {
            createTileStore(
                "INSERT INTO groups (id, name) VALUES (1, 'area')",
                "INSERT INTO tiles (id, variant_id, level, x, y, bytes) VALUES (1, 1, 5, 0, 0, 100)",
                "INSERT INTO group_tiles (group_id, tile_id) VALUES (1, 1)",
            )
            val lockingConnection = BundledSQLiteDriver().open(databasePath.toString())
            lockingConnection.execSQL("BEGIN EXCLUSIVE")
            val unlock = launch(Dispatchers.IO) {
                delay(LOCK_DURATION)
                lockingConnection.execSQL("COMMIT")
                lockingConnection.close()
            }

            val actual = reader.storedPacks(listOf("area"))

            unlock.join()
            actual shouldBe listOf(MapboxStoredPack(MapTile(0, 0, 0), bytes = 100))
        }

    private fun createTileStore(vararg inserts: String) {
        fileSystem.createDirectories(directory)
        BundledSQLiteDriver().open(databasePath.toString()).use { connection ->
            connection.execSQL(
                "CREATE TABLE tiles (id INTEGER PRIMARY KEY, variant_id INTEGER, level INTEGER, x INTEGER, y INTEGER, bytes INTEGER)",
            )
            connection.execSQL("CREATE TABLE groups (id INTEGER PRIMARY KEY, name TEXT)")
            connection.execSQL("CREATE TABLE resources (id INTEGER PRIMARY KEY, bytes INTEGER)")
            connection.execSQL("CREATE TABLE group_tiles (group_id INTEGER, tile_id INTEGER)")
            connection.execSQL("CREATE TABLE group_resources (group_id INTEGER, resource_id INTEGER)")
            inserts.forEach { connection.execSQL(it) }
        }
    }

    private companion object {
        val LOCK_DURATION = 500.milliseconds
    }
}
