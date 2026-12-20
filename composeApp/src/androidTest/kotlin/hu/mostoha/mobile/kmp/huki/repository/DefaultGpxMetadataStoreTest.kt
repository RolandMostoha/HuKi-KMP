package hu.mostoha.mobile.kmp.huki.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import hu.mostoha.mobile.kmp.huki.TestContext.appContext
import hu.mostoha.mobile.kmp.huki.model.data.GpxLandscapeEntry
import hu.mostoha.mobile.kmp.huki.model.data.GpxMetadataEntry
import hu.mostoha.mobile.kmp.huki.util.toIsoOffsetString
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@MediumTest
class DefaultGpxMetadataStoreTest {

    private val gpxDir = File(appContext.filesDir, "gpx")
    private val metadataFile = File(gpxDir, "metadata.json")

    @Before
    @After
    fun cleanSandbox() {
        gpxDir.deleteRecursively()
    }

    @Test
    fun givenRecordedMark_whenReadByNewStore_thenMarkPersisted() {
        runTest {
            val openedAt = Instant.fromEpochSeconds(1_700_000_000)
            DefaultGpxMetadataStore(FakeCrashlyticsService).recordOpened(entry("track-1", openedAt))

            val metadata = DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata()

            metadata.gpxFiles shouldHaveSize 1
            metadata.gpxFiles.first().trackId shouldBe "track-1"
            metadata.gpxFiles.first().lastOpened shouldBe openedAt.toIsoOffsetString()
        }
    }

    @Test
    fun givenCorruptMetadata_whenGetMetadata_thenRebuildsEmpty() {
        runTest {
            gpxDir.mkdirs()
            metadataFile.writeText("{ not valid json")

            val metadata = DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata()

            metadata.gpxFiles shouldHaveSize 0
        }
    }

    @Test
    fun givenMissingMetadata_whenGetMetadata_thenReturnsEmpty() {
        runTest {
            DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata().gpxFiles shouldHaveSize 0
        }
    }

    @Test
    fun givenMultipleAttributes_whenRemove_thenStaleAttributesRemoved() {
        runTest {
            val store = DefaultGpxMetadataStore(FakeCrashlyticsService)
            store.recordOpened(entry("track-1", Instant.fromEpochSeconds(1_700_000_000)))
            store.recordOpened(entry("track-2", Instant.fromEpochSeconds(1_700_000_100)))

            store.remove(setOf("track-1"))

            val metadata = DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata()
            metadata.gpxFiles shouldHaveSize 1
            metadata.gpxFiles.first().trackId shouldBe "track-1"
        }
    }

    @Test
    fun givenMultipleAttributes_whenRemoveByTrackId_thenOnlyMatchingRemoved() {
        runTest {
            val store = DefaultGpxMetadataStore(FakeCrashlyticsService)
            store.recordOpened(entry("track-1", Instant.fromEpochSeconds(1_700_000_000)))
            store.recordOpened(entry("track-2", Instant.fromEpochSeconds(1_700_000_100)))

            store.removeByTrackId("track-1")

            val metadata = DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata()
            metadata.gpxFiles shouldHaveSize 1
            metadata.gpxFiles.first().trackId shouldBe "track-2"
        }
    }

    @Test
    fun givenRecordedEntry_whenRecordRenamed_thenFileNameUpdatedAndLastOpenedKept() {
        runTest {
            val openedAt = Instant.fromEpochSeconds(1_700_000_000)
            val store = DefaultGpxMetadataStore(FakeCrashlyticsService)
            store.recordOpened(entry("track-1", openedAt))
            store.recordOpened(entry("track-2", openedAt))

            store.recordRenamed("track-1", "Pilis tour.gpx")

            val metadata = DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata()
            val renamed = metadata.gpxFiles.first { it.trackId == "track-1" }
            renamed.fileName shouldBe "Pilis tour.gpx"
            renamed.lastOpened shouldBe openedAt.toIsoOffsetString()
            metadata.gpxFiles.first { it.trackId == "track-2" }.fileName shouldBe entry("track-2", openedAt).fileName
        }
    }

    @Test
    fun givenRecordedLandscapes_whenReadByNewStore_thenLandscapesPersistedWithOutsideOnes() {
        runTest {
            val landscapes = listOf(
                GpxLandscapeEntry(trackId = "track-1", landscapeId = "pilis_hegyseg"),
                GpxLandscapeEntry(trackId = "track-2", landscapeId = null),
            )
            DefaultGpxMetadataStore(FakeCrashlyticsService).recordLandscapes(landscapes)

            val metadata = DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata()

            metadata.landscapes shouldBe landscapes
        }
    }

    @Test
    fun givenRecordedLandscape_whenRecordedAgain_thenOverwritten() {
        runTest {
            val store = DefaultGpxMetadataStore(FakeCrashlyticsService)
            store.recordLandscapes(listOf(GpxLandscapeEntry(trackId = "track-1", landscapeId = "matra")))

            store.recordLandscapes(listOf(GpxLandscapeEntry(trackId = "track-1", landscapeId = "bukk")))

            store.getMetadata().landscapes shouldBe listOf(GpxLandscapeEntry(trackId = "track-1", landscapeId = "bukk"))
        }
    }

    @Test
    fun givenRecordedLandscapes_whenRemoveAndRemoveByTrackId_thenStaleLandscapesRemoved() {
        runTest {
            val store = DefaultGpxMetadataStore(FakeCrashlyticsService)
            store.recordLandscapes(
                listOf(
                    GpxLandscapeEntry(trackId = "track-1", landscapeId = "matra"),
                    GpxLandscapeEntry(trackId = "track-2", landscapeId = "bukk"),
                    GpxLandscapeEntry(trackId = "track-3", landscapeId = null),
                ),
            )

            store.remove(setOf("track-1", "track-2"))
            store.removeByTrackId("track-2")

            val metadata = DefaultGpxMetadataStore(FakeCrashlyticsService).getMetadata()
            metadata.landscapes shouldBe listOf(GpxLandscapeEntry(trackId = "track-1", landscapeId = "matra"))
        }
    }

    private fun entry(trackId: String, openedAt: Instant): GpxMetadataEntry =
        GpxMetadataEntry(
            trackId = trackId,
            lastOpened = openedAt.toIsoOffsetString(),
            lastModified = openedAt.toIsoOffsetString(),
            fileName = "$trackId.gpx",
            title = "Title of $trackId",
            distanceMeters = 1000.0,
            travelTimeSeconds = 3600,
            incline = 100,
            decline = 100,
        )
}
