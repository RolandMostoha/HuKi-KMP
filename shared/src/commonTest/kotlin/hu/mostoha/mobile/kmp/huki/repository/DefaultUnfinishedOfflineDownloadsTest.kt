package hu.mostoha.mobile.kmp.huki.repository

import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.util.manualOfflineSourceReference
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DefaultUnfinishedOfflineDownloadsTest {

    private val downloadManager = FakeOfflineDownloadManager()
    private val gpxRepository = mock<GpxRepository> {
        everySuspend { getGpxFiles() } returns emptyList()
    }
    private val dataStore = FakeDataStore()
    private val unfinished = DefaultUnfinishedOfflineDownloads(downloadManager, gpxRepository, dataStore)

    @Test
    fun `Given unfinished area - When taken twice - Then it is offered only once`() {
        runTest {
            downloadManager.areas.value = listOf(INCOMPLETE_GPX_AREA)

            val first = unfinished.takeUnoffered()
            val second = unfinished.takeUnoffered()

            first shouldBe listOf(INCOMPLETE_GPX_AREA)
            second.shouldBeEmpty()
        }
    }

    @Test
    fun `Given complete area and one downloaded in this session - When taken - Then neither is offered`() {
        runTest {
            downloadManager.areas.value = listOf(COMPLETE_AREA, INCOMPLETE_GPX_AREA)
            downloadManager.progress.value = mapOf(INCOMPLETE_GPX_AREA.id to OfflineDownloadProgress(emptyMap()))

            val actual = unfinished.takeUnoffered()

            actual.shouldBeEmpty()
        }
    }

    @Test
    fun `Given unfinished areas and a deleted one - When shown paused - Then the stored ones wait without downloading`() {
        runTest {
            downloadManager.areas.value = listOf(INCOMPLETE_GPX_AREA, INCOMPLETE_MANUAL_AREA)

            val actual = unfinished.showPaused(listOf(INCOMPLETE_GPX_AREA.id, INCOMPLETE_MANUAL_AREA.id, "deleted"))

            actual shouldBe listOf(INCOMPLETE_GPX_AREA, INCOMPLETE_MANUAL_AREA)
            downloadManager.shownPaused shouldBe listOf(INCOMPLETE_GPX_AREA.id, INCOMPLETE_MANUAL_AREA.id)
            downloadManager.resumed.shouldBeEmpty()
        }
    }

    private companion object {
        val BOUNDS = OfflineAreaBounds(south = 47.6, west = 18.8, north = 47.7, east = 18.9)
        val INCOMPLETE_GPX_AREA = FakeOfflineDownloadManager.area(
            id = "gpx",
            sourceReference = "gpx/pilis.gpx",
            layers = emptyList(),
            status = OfflineAreaStatus.INCOMPLETE,
        )
        val INCOMPLETE_MANUAL_AREA = FakeOfflineDownloadManager.area(
            id = "manual",
            sourceReference = manualOfflineSourceReference(BOUNDS),
            layers = emptyList(),
            status = OfflineAreaStatus.INCOMPLETE,
            kind = OfflineAreaKind.MANUAL,
        )
        val COMPLETE_AREA = FakeOfflineDownloadManager.area(
            id = "complete",
            sourceReference = "gpx/done.gpx",
            layers = emptyList(),
            status = OfflineAreaStatus.COMPLETE,
        )
    }
}
