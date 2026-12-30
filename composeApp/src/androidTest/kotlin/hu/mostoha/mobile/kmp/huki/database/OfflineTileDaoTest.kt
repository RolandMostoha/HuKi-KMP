package hu.mostoha.mobile.kmp.huki.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import hu.mostoha.mobile.kmp.huki.TestContext.appContext
import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaTileEntity
import hu.mostoha.mobile.kmp.huki.model.db.OfflineTileEntity
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@MediumTest
class OfflineTileDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<HukiDatabase>(appContext)
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.offlineTileDao()

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun givenAreaWithOneStoredTile_whenGettingMissingTiles_thenOnlyTheUnstoredTilesAreReturned() {
        runTest {
            dao.insertAreaTiles(listOf(areaTile(AREA_A, x = 1), areaTile(AREA_A, x = 2), areaTile(AREA_A, x = 3)))
            dao.upsertTile(tile(x = 2))

            val missing = dao.getMissingAreaTiles(AREA_A, LAYER)

            missing.map { it.x } shouldContainExactlyInAnyOrder listOf(1, 3)
        }
    }

    @Test
    fun givenAreaWithStoredAndMissingTiles_whenGettingEtags_thenEveryAreaTileComesWithItsStoredEtag() {
        runTest {
            dao.insertAreaTiles(listOf(areaTile(AREA_A, x = 1), areaTile(AREA_A, x = 2), areaTile(AREA_B, x = 3)))
            dao.upsertTile(tile(x = 1).copy(etag = "\"v1\""))
            dao.upsertTile(tile(x = 2).copy(layerKey = "tuhu", etag = "\"other\""))

            val etags = dao.getAreaTileEtags(AREA_A, LAYER)

            etags.associate { it.x to it.etag } shouldBe mapOf(1 to "\"v1\"", 2 to null)
        }
    }

    @Test
    fun givenStoredTileOfAnotherLayer_whenGettingMissingTiles_thenItDoesNotCount() {
        runTest {
            dao.insertAreaTiles(listOf(areaTile(AREA_A, x = 1)))
            dao.upsertTile(tile(x = 1).copy(layerKey = "tuhu"))

            val missing = dao.getMissingAreaTiles(AREA_A, LAYER)

            missing.map { it.x } shouldBe listOf(1)
        }
    }

    @Test
    fun givenTileSharedByTwoAreas_whenDeletingOneArea_thenOnlyItsOwnTileIsDeleted() {
        runTest {
            dao.insertAreaTiles(listOf(areaTile(AREA_A, x = 1), areaTile(AREA_A, x = 2), areaTile(AREA_B, x = 2)))
            dao.upsertTile(tile(x = 1))
            dao.upsertTile(tile(x = 2))

            val deleted = dao.deleteArea(AREA_A)

            deleted.map { it.x } shouldBe listOf(1)
            dao.getAllTiles().map { it.x } shouldBe listOf(2)
            dao.getAreaTiles(AREA_B).map { it.x } shouldBe listOf(2)
        }
    }

    @Test
    fun givenLastAreaOfTiles_whenDeletingIt_thenNoTileIsLeft() {
        runTest {
            dao.insertAreaTiles(listOf(areaTile(AREA_A, x = 1)))
            dao.upsertTile(tile(x = 1))

            dao.deleteArea(AREA_A)

            dao.getAllTiles().shouldBeEmpty()
            dao.getAreaTiles(AREA_A).shouldBeEmpty()
        }
    }

    @Test
    fun givenSameAreaTileTwice_whenInserting_thenTheDuplicateIsIgnored() {
        runTest {
            dao.insertAreaTiles(listOf(areaTile(AREA_A, x = 1)))
            dao.insertAreaTiles(listOf(areaTile(AREA_A, x = 1)))
            dao.upsertTile(tile(x = 1))

            dao.getAreaTiles(AREA_A).size shouldBe 1
        }
    }

    private fun areaTile(areaId: String, x: Int) = OfflineAreaTileEntity(areaId, LAYER, z = 14, x = x, y = 5)

    private fun tile(x: Int) =
        OfflineTileEntity(
            layerKey = LAYER,
            z = 14,
            x = x,
            y = 5,
            isEmpty = false,
            sizeBytes = 100,
            etag = null,
            downloadedAt = 0,
        )

    companion object {
        private const val LAYER = "turistautak"
        private const val AREA_A = "area-a"
        private const val AREA_B = "area-b"
    }
}
