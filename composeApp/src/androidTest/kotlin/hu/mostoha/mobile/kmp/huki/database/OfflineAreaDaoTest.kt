package hu.mostoha.mobile.kmp.huki.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import hu.mostoha.mobile.kmp.huki.TestContext.appContext
import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaEntity
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@MediumTest
class OfflineAreaDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<HukiDatabase>(appContext)
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.offlineAreaDao()

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun givenTwoAreas_whenObservingAll_thenNewestIsFirst() {
        runTest {
            dao.upsert(area("old", createdAt = 1))
            dao.upsert(area("new", createdAt = 2))

            val actual = dao.observeAll().first().map { it.id }

            actual shouldBe listOf("new", "old")
        }
    }

    @Test
    fun givenArea_whenUpdatingStatus_thenOnlyTheStatusChanges() {
        runTest {
            dao.upsert(area("a"))

            dao.updateStatus("a", "COMPLETE")

            dao.getById("a") shouldBe area("a").copy(status = "COMPLETE")
        }
    }

    @Test
    fun givenArea_whenUpdatingDownloaded_thenTheStatusAndDownloadDateChange() {
        runTest {
            dao.upsert(area("a"))

            dao.updateDownloaded("a", "COMPLETE", downloadedAt = 5)

            dao.getById("a") shouldBe area("a").copy(status = "COMPLETE", downloadedAt = 5)
        }
    }

    @Test
    fun givenArea_whenUpdatingName_thenOnlyTheNameChanges() {
        runTest {
            dao.upsert(area("a"))

            dao.updateName("a", "Pilis loop")

            dao.getById("a") shouldBe area("a").copy(name = "Pilis loop")
        }
    }

    @Test
    fun givenAreas_whenUpdatingSource_thenOnlyTheGpxAreasOfTheSourceChange() {
        runTest {
            val automatic = area("automatic").copy(sourceReference = "external/a.gpx", name = "a.gpx")
            val named = area("named").copy(sourceReference = "external/a.gpx", name = "Pilis loop")
            val other = area("other").copy(sourceReference = "routeplanner/a.gpx", name = "a.gpx")
            val manual = area("manual").copy(kind = "MANUAL", sourceReference = "external/a.gpx", name = "a.gpx")
            listOf(automatic, named, other, manual).forEach { dao.upsert(it) }

            dao.updateSource("GPX", "external/a.gpx", "external/b.gpx", listOf("a.gpx", "a"), "b")

            dao.getAll().toSet() shouldBe setOf(
                automatic.copy(sourceReference = "external/b.gpx", name = "b"),
                named.copy(sourceReference = "external/b.gpx"),
                other,
                manual,
            )
        }
    }

    @Test
    fun givenArea_whenDeleting_thenItIsGone() {
        runTest {
            dao.upsert(area("a"))

            dao.delete("a")

            dao.observeAll().first().shouldBeEmpty()
        }
    }

    private fun area(id: String, createdAt: Long = 1) =
        OfflineAreaEntity(
            id = id,
            kind = "GPX",
            sourceReference = "file:///gpx/$id.gpx",
            name = id,
            corridorRadiusMeters = 1500.0,
            layerIds = "mapbox:OUTDOORS,raster:turistautak",
            status = "INCOMPLETE",
            createdAt = createdAt,
        )
}
