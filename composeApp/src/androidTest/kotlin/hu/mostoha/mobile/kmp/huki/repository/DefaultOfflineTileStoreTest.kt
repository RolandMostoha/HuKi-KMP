package hu.mostoha.mobile.kmp.huki.repository

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import hu.mostoha.mobile.kmp.huki.TestContext.appContext
import hu.mostoha.mobile.kmp.huki.database.HukiDatabase
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.StoredTile
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Clock

@RunWith(AndroidJUnit4::class)
@MediumTest
class DefaultOfflineTileStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<HukiDatabase>(appContext)
        .setDriver(BundledSQLiteDriver())
        .build()
    private val root: Path = appContext.cacheDir.resolve("offline_tiles_test").absolutePath.toPath()
    private val fileSystem = FileSystem.SYSTEM
    private val store = DefaultOfflineTileStore(
        dao = database.offlineTileDao(),
        fileSystem = fileSystem,
        rootDirectory = root,
        clock = Clock.System,
        dispatcher = Dispatchers.IO,
    )

    @After
    fun cleanUp() {
        database.close()
        fileSystem.deleteRecursively(root)
    }

    @Test
    fun givenTile_whenSaving_thenTheBytesAreWrittenToTheLayerTilePath() {
        runTest {
            store.saveTile(LAYER, TILE, BYTES, isEmpty = false, etag = "abc")

            fileSystem.read(root / LAYER / "14" / "9056" / "5739") { readByteArray() } shouldBe BYTES
            store.storedTiles() shouldContainExactly listOf(StoredTile(LAYER, TILE, isEmpty = false))
        }
    }

    @Test
    fun givenEmptyTile_whenSaving_thenOnlyTheRecordIsKept() {
        runTest {
            store.saveTile(LAYER, TILE, BYTES, isEmpty = true, etag = null)

            fileSystem.exists(root / LAYER / "14" / "9056" / "5739") shouldBe false
            store.storedTiles() shouldContainExactly listOf(StoredTile(LAYER, TILE, isEmpty = true))
        }
    }

    @Test
    fun givenAreaWithSavedTile_whenGettingMissingTilesAndSize_thenTheRestAndTheFileSizeAreReturned() {
        runTest {
            val other = MapTile(14, 9057, 5739)
            store.addAreaTiles(AREA, LAYER, listOf(TILE, other))
            store.saveTile(LAYER, TILE, BYTES, isEmpty = false, etag = null)

            store.missingTiles(AREA, LAYER) shouldBe listOf(other)
            store.areaSizeBytes(AREA) shouldBe BYTES.size.toLong()
        }
    }

    @Test
    fun givenTileSharedByTwoAreas_whenDeletingOneArea_thenTheSharedFileStays() {
        runTest {
            val own = MapTile(14, 9057, 5739)
            store.addAreaTiles(AREA, LAYER, listOf(TILE, own))
            store.addAreaTiles("other-area", LAYER, listOf(TILE))
            store.saveTile(LAYER, TILE, BYTES, isEmpty = false, etag = null)
            store.saveTile(LAYER, own, BYTES, isEmpty = false, etag = null)

            store.deleteArea(AREA)

            fileSystem.exists(root / LAYER / "14" / "9056" / "5739") shouldBe true
            fileSystem.exists(root / LAYER / "14" / "9057" / "5739") shouldBe false
            store.storedTiles() shouldContainExactly listOf(StoredTile(LAYER, TILE, isEmpty = false))
        }
    }

    @Test
    fun givenAreaWithTheOnlyTilesOfALayerAndAnEmptyFolder_whenDeletingTheArea_thenNoEmptyFoldersStay() {
        runTest {
            store.addAreaTiles(AREA, LAYER, listOf(TILE))
            store.addAreaTiles("other-area", "opentopo", listOf(TILE))
            store.saveTile(LAYER, TILE, BYTES, isEmpty = false, etag = null)
            store.saveTile("opentopo", TILE, BYTES, isEmpty = false, etag = null)
            fileSystem.createDirectories(root / LAYER / "9" / "282")

            store.deleteArea(AREA)

            fileSystem.exists(root / LAYER) shouldBe false
            fileSystem.exists(root / "opentopo" / "14" / "9056" / "5739") shouldBe true
        }
    }

    @Test
    fun givenFilesWithoutARecord_whenDeletingUnrecordedFiles_thenOnlyTheStoredTileStays() {
        runTest {
            store.saveTile(LAYER, TILE, BYTES, isEmpty = false, etag = null)
            val unrecorded = listOf(
                root / LAYER / "14" / "9056" / "5740",
                root / LAYER / "14" / "9056" / "5739.123.tmp",
                root / "opentopo" / "14" / "9056" / "5739",
            )
            unrecorded.forEach { file ->
                fileSystem.createDirectories(requireNotNull(file.parent))
                fileSystem.write(file) { write(BYTES) }
            }

            store.deleteUnrecordedFiles()

            unrecorded.filter { fileSystem.exists(it) } shouldBe emptyList()
            fileSystem.exists(root / "opentopo") shouldBe false
            fileSystem.read(root / LAYER / "14" / "9056" / "5739") { readByteArray() } shouldBe BYTES
        }
    }

    @Test
    fun givenTilesBeingSaved_whenDeletingUnrecordedFiles_thenEverySavedTileKeepsItsFile() {
        runTest {
            val tiles = (0 until 200).map { MapTile(14, 9056, it) }

            withContext(Dispatchers.IO) {
                tiles.forEach { launch { store.saveTile(LAYER, it, BYTES, isEmpty = false, etag = null) } }
                repeat(20) { launch { store.deleteUnrecordedFiles() } }
            }

            tiles.filterNot { fileSystem.exists(root / LAYER / "14" / "9056" / it.y.toString()) } shouldBe emptyList()
            store.storedTiles().size shouldBe tiles.size
        }
    }

    @Test
    fun givenStoredTile_whenDeletingTiles_thenItsFileAndRecordGoButTheAreaStillNeedsIt() {
        runTest {
            store.addAreaTiles(AREA, LAYER, listOf(TILE))
            store.saveTile(LAYER, TILE, BYTES, isEmpty = false, etag = null)

            store.deleteTiles(LAYER, listOf(TILE))

            fileSystem.exists(root / LAYER / "14" / "9056" / "5739") shouldBe false
            store.storedTiles() shouldBe emptyList()
            store.missingTiles(AREA, LAYER) shouldBe listOf(TILE)
        }
    }

    @Test
    fun givenRootWithSpace_whenGettingTileUrlTemplate_thenThePathIsPercentEncoded() {
        val spaced = DefaultOfflineTileStore(
            dao = database.offlineTileDao(),
            fileSystem = fileSystem,
            rootDirectory = "/var/Library/Application Support/offline_tiles".toPath(),
            clock = Clock.System,
            dispatcher = Dispatchers.IO,
        )

        val template = spaced.tileUrlTemplate(LAYER)

        template shouldBe "file:///var/Library/Application%20Support/offline_tiles/turistautak/{z}/{x}/{y}"
    }

    @Test
    fun givenLayerKeyWithUrlCharacters_whenGettingTileUrlTemplate_thenItIsRejected() {
        shouldThrow<IllegalArgumentException> {
            store.tileUrlTemplate("freemap-hiking@2x")
        }
    }

    companion object {
        private const val LAYER = "turistautak"
        private const val AREA = "area"
        private val TILE = MapTile(14, 9056, 5739)
        private val BYTES = byteArrayOf(1, 2, 3, 4, 5)
    }
}
