package hu.mostoha.mobile.kmp.huki.features.gpxcollection

import app.cash.turbine.test
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.returnsBy
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxShareSource
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.domain.GpxCollectionSortMode
import hu.mostoha.mobile.kmp.huki.model.domain.GpxDistanceRange
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileDay
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileHeader
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.repository.FakeOfflineRepository
import hu.mostoha.mobile.kmp.huki.repository.GpxRepository
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import hu.mostoha.mobile.kmp.huki.service.FakeCrashlyticsService
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class GpxCollectionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val gpxRepository = mock<GpxRepository>()
    private val offlineRepository = FakeOfflineRepository()
    private val analyticsService = FakeAnalyticsService()
    private val crashlyticsService = FakeCrashlyticsService()

    private val now = Clock.System.now()
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): GpxCollectionViewModel {
        val viewModel = GpxCollectionViewModel(
            gpxRepository,
            offlineRepository,
            analyticsService,
            crashlyticsService,
            clock,
        )
        testDispatcher.scheduler.runCurrent()
        return viewModel
    }

    private fun gpxFileItem(fileName: String, lastModified: Instant, lastOpened: Instant? = null): GpxFileItem =
        GpxFileItem(
            fileName = fileName,
            fileUri = "uri/$fileName",
            trackId = "track-$fileName",
            title = "Title of $fileName",
            totalDistance = 10.kilometers,
            travelTime = 2.hours,
            incline = 100,
            decline = 100,
            lastModified = lastModified,
            lastOpened = lastOpened,
            origin = GpxOrigin.EXTERNAL,
        )

    @Test
    fun `Given no gpx files - When view model init - Then uiState is empty and not loading`() {
        everySuspend { gpxRepository.getGpxFiles() } returns emptyList()

        runTest {
            val viewModel = createViewModel()

            val uiState = viewModel.uiState.value

            uiState.isLoading shouldBe false
            uiState.fileCount shouldBe 0
            uiState.sections shouldBe emptyList()
        }
    }

    @Test
    fun `Given gpx files from different days - When view model init - Then sections are grouped by date descending`() {
        val todayFile = gpxFileItem("today.gpx", now)
        val yesterdayFile = gpxFileItem("yesterday.gpx", now.minus(1.days))
        val olderFile = gpxFileItem("older.gpx", now.minus(5.days))

        everySuspend { gpxRepository.getGpxFiles() } returns listOf(olderFile, todayFile, yesterdayFile)

        runTest {
            val viewModel = createViewModel()

            val uiState = viewModel.uiState.value
            val olderLabel = olderFile.lastModified
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
                .toString()
                .replace('-', '.')

            uiState.fileCount shouldBe 3
            uiState.sortMode shouldBe GpxCollectionSortMode.DATE
            uiState.sections.map { it.header } shouldBe listOf(
                GpxFileHeader.Day(GpxFileDay.Today),
                GpxFileHeader.Day(GpxFileDay.Yesterday),
                GpxFileHeader.Day(GpxFileDay.Date(olderLabel)),
            )
            uiState.sections.map { section -> section.items.map { it.file } } shouldBe listOf(
                listOf(todayFile),
                listOf(yesterdayFile),
                listOf(olderFile),
            )
        }
    }

    @Test
    fun `Given files on the same day - When view model init - Then files are sorted by last modified descending`() {
        val earlier = gpxFileItem("earlier.gpx", now.minus(3.hours))
        val later = gpxFileItem("later.gpx", now)

        everySuspend { gpxRepository.getGpxFiles() } returns listOf(earlier, later)

        runTest {
            val viewModel = createViewModel()

            val todaySection = viewModel.uiState.value.sections.single()

            todaySection.header shouldBe GpxFileHeader.Day(GpxFileDay.Today)
            todaySection.items.map { it.file } shouldBe listOf(later, earlier)
        }
    }

    @Test
    fun `Given files - When SortModeSelected event - Then sections are regrouped and analytics is logged`() {
        val short = gpxFileItem("short.gpx", now).copy(totalDistance = 3.kilometers)
        val long = gpxFileItem("long.gpx", now).copy(totalDistance = 25.kilometers)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(short, long)

        runTest {
            val viewModel = createViewModel()

            viewModel.onEvent(GpxCollectionUiEvents.SortModeSelected(GpxCollectionSortMode.DISTANCE))

            val uiState = viewModel.uiState.value
            uiState.sortMode shouldBe GpxCollectionSortMode.DISTANCE
            uiState.sections.map { it.header } shouldBe listOf(
                GpxFileHeader.Distance(GpxDistanceRange.OVER_20),
                GpxFileHeader.Distance(GpxDistanceRange.UNDER_5),
            )
            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.GpxCollectionSorted(GpxCollectionSortMode.DISTANCE),
            )
        }
    }

    @Test
    fun `Given the date sort mode - When SortModeSelected event with the same mode - Then nothing is logged`() {
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(gpxFileItem("today.gpx", now))

        runTest {
            val viewModel = createViewModel()

            viewModel.onEvent(GpxCollectionUiEvents.SortModeSelected(GpxCollectionSortMode.DATE))

            analyticsService.loggedEvents shouldBe emptyList()
        }
    }

    @Test
    fun `Given the distance sort mode - When a file is deleted - Then the refreshed list keeps the sort mode`() {
        val file = gpxFileItem("today.gpx", now)
        var files = listOf(file, gpxFileItem("other.gpx", now))
        everySuspend { gpxRepository.getGpxFiles() } returnsBy { files }
        everySuspend { gpxRepository.deleteGpxFile("uri/today.gpx", "track-today.gpx") } returns Unit

        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(GpxCollectionUiEvents.SortModeSelected(GpxCollectionSortMode.DISTANCE))
            viewModel.onEvent(GpxCollectionUiEvents.DeleteClicked(file))
            files = files.drop(1)

            viewModel.onEvent(GpxCollectionUiEvents.DeleteConfirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            val uiState = viewModel.uiState.value
            uiState.sortMode shouldBe GpxCollectionSortMode.DISTANCE
            uiState.sections.single().header shouldBe GpxFileHeader.Distance(GpxDistanceRange.FROM_10_TO_20)
        }
    }

    @Test
    fun `Given a file - When DeleteClicked event - Then pendingDelete is set`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()

            viewModel.onEvent(GpxCollectionUiEvents.DeleteClicked(file))

            viewModel.uiState.value.pendingDelete shouldBe file
        }
    }

    @Test
    fun `Given pending delete - When DeleteDismissed event - Then pendingDelete is cleared`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(GpxCollectionUiEvents.DeleteClicked(file))

            viewModel.onEvent(GpxCollectionUiEvents.DeleteDismissed)

            viewModel.uiState.value.pendingDelete shouldBe null
        }
    }

    @Test
    fun `Given pending delete - When DeleteConfirmed event - Then file is deleted and list refreshes`() {
        val file = gpxFileItem("today.gpx", now)
        var files = listOf(file)
        everySuspend { gpxRepository.getGpxFiles() } returnsBy { files }
        everySuspend { gpxRepository.deleteGpxFile("uri/today.gpx", "track-today.gpx") } returns Unit

        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(GpxCollectionUiEvents.DeleteClicked(file))
            files = emptyList()

            viewModel.onEvent(GpxCollectionUiEvents.DeleteConfirmed)
            testDispatcher.scheduler.advanceUntilIdle()

            // Keyed on the uri and trackId, since a file name can repeat across origins.
            verifySuspend { gpxRepository.deleteGpxFile("uri/today.gpx", "track-today.gpx") }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxDeleted)
            val uiState = viewModel.uiState.value
            uiState.pendingDelete shouldBe null
            uiState.fileCount shouldBe 0
            uiState.sections shouldBe emptyList()
        }
    }

    @Test
    fun `Given a file - When RenameClicked event - Then pendingRename is set`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()

            viewModel.onEvent(GpxCollectionUiEvents.RenameClicked(file))

            viewModel.uiState.value.pendingRename shouldBe file
        }
    }

    @Test
    fun `Given pending rename - When RenameDismissed event - Then pendingRename is cleared`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(GpxCollectionUiEvents.RenameClicked(file))

            viewModel.onEvent(GpxCollectionUiEvents.RenameDismissed)

            viewModel.uiState.value.pendingRename shouldBe null
        }
    }

    @Test
    fun `Given pending rename - When RenameConfirmed event - Then file is renamed with gpx extension and list refreshes`() {
        val file = gpxFileItem("today.gpx", now)
        val renamed = file.copy(fileName = "Pilis tour.gpx", fileUri = "uri/Pilis tour.gpx")
        var files = listOf(file)
        everySuspend { gpxRepository.getGpxFiles() } returnsBy { files }
        everySuspend {
            gpxRepository.renameGpxFile("uri/today.gpx", "track-today.gpx", "Pilis tour.gpx")
        } returns "uri/Pilis tour.gpx"

        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(GpxCollectionUiEvents.RenameClicked(file))
            files = listOf(renamed)

            viewModel.onEvent(GpxCollectionUiEvents.RenameConfirmed(" Pilis tour "))
            testDispatcher.scheduler.advanceUntilIdle()

            verifySuspend { gpxRepository.renameGpxFile("uri/today.gpx", "track-today.gpx", "Pilis tour.gpx") }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxRenamed)
            val uiState = viewModel.uiState.value
            uiState.pendingRename shouldBe null
            uiState.sections.single().items.single().file shouldBe renamed
            offlineRepository.followedRenames shouldBe listOf("uri/today.gpx" to "uri/Pilis tour.gpx")
        }
    }

    @Test
    fun `Given a slow rescan - When RenameConfirmed event - Then the renamed file is shown before the rescan ends`() {
        val file = gpxFileItem("today.gpx", now)
        var rescanGate: CompletableDeferred<Unit>? = null
        everySuspend { gpxRepository.getGpxFiles() } calls {
            rescanGate?.await()
            listOf(file.copy(fileName = "Pilis tour.gpx", fileUri = "uri/Pilis tour.gpx"))
        }
        everySuspend { gpxRepository.renameGpxFile(any(), any(), any()) } returns "uri/Pilis tour.gpx"

        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(GpxCollectionUiEvents.RenameClicked(file))
            rescanGate = CompletableDeferred()

            viewModel.onEvent(GpxCollectionUiEvents.RenameConfirmed("Pilis tour"))
            testDispatcher.scheduler.runCurrent()

            val shownFile = viewModel.uiState.value.sections.single().items.single().file
            shownFile.fileName shouldBe "Pilis tour.gpx"
            shownFile.fileUri shouldBe "uri/Pilis tour.gpx"
            rescanGate?.complete(Unit)
        }
    }

    @Test
    fun `Given pending rename - When RenameConfirmed with an unchanged or blank name - Then nothing is renamed`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()
            listOf("today", "today.gpx", "  ", "///").forEach { name ->
                viewModel.onEvent(GpxCollectionUiEvents.RenameClicked(file))

                viewModel.onEvent(GpxCollectionUiEvents.RenameConfirmed(name))
                testDispatcher.scheduler.advanceUntilIdle()

                viewModel.uiState.value.pendingRename shouldBe null
            }

            verifySuspend(VerifyMode.not) { gpxRepository.renameGpxFile(any(), any(), any()) }
            analyticsService.loggedEvents shouldBe emptyList()
        }
    }

    @Test
    fun `Given rename fails - When RenameConfirmed event - Then the exception is recorded and the list kept`() {
        val file = gpxFileItem("today.gpx", now)
        val exception = IllegalStateException("not a sandbox file")
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)
        everySuspend { gpxRepository.renameGpxFile(any(), any(), any()) } throws exception

        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(GpxCollectionUiEvents.RenameClicked(file))

            viewModel.onEvent(GpxCollectionUiEvents.RenameConfirmed("other"))
            testDispatcher.scheduler.advanceUntilIdle()

            crashlyticsService.recordedExceptions shouldBe listOf(exception)
            viewModel.uiState.value.sections.single().items.single().file shouldBe file
        }
    }

    @Test
    fun `Given default state - When BackClicked event - Then NavigateBack effect is emitted`() {
        everySuspend { gpxRepository.getGpxFiles() } returns emptyList()

        runTest {
            val viewModel = createViewModel()

            viewModel.uiEffects.test {
                viewModel.onEvent(GpxCollectionUiEvents.BackClicked)

                awaitItem() shouldBe GpxCollectionUiEffects.NavigateBack
            }
        }
    }

    @Test
    fun `Given a file - When FileClicked event - Then OpenGpx effect with file uri is emitted`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()

            viewModel.uiEffects.test {
                viewModel.onEvent(GpxCollectionUiEvents.FileClicked(file))

                awaitItem() shouldBe GpxCollectionUiEffects.OpenGpx(file.fileUri)
            }
        }
    }

    @Test
    fun `Given a file - When ShareClicked event - Then ShareGpx effect is emitted and analytics is logged`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()

            viewModel.uiEffects.test {
                viewModel.onEvent(GpxCollectionUiEvents.ShareClicked(file))

                awaitItem() shouldBe GpxCollectionUiEffects.ShareGpx(
                    fileUri = file.fileUri,
                    fileName = file.fileName,
                )
                analyticsService.loggedEvents shouldBe listOf(
                    AnalyticsEvent.GpxShared(GpxShareSource.COLLECTION),
                )
            }
        }
    }

    @Test
    fun `Given a replannable file - When ReplanClicked event - Then OpenRoutePlanner effect is emitted and analytics is logged`() {
        val file = gpxFileItem("today.gpx", now).copy(isReplannable = true)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()

            viewModel.uiEffects.test {
                viewModel.onEvent(GpxCollectionUiEvents.ReplanClicked(file))

                awaitItem() shouldBe GpxCollectionUiEffects.OpenRoutePlanner(file.fileUri)
                analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxReplanClicked)
            }
        }
    }

    @Test
    fun `Given a not replannable file - When ReplanClicked event - Then no effect is emitted`() {
        val file = gpxFileItem("today.gpx", now)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(file)

        runTest {
            val viewModel = createViewModel()

            viewModel.uiEffects.test {
                viewModel.onEvent(GpxCollectionUiEvents.ReplanClicked(file))
                testDispatcher.scheduler.runCurrent()

                expectNoEvents()
                analyticsService.loggedEvents shouldBe emptyList()
            }
        }
    }

    @Test
    fun `Given default state - When HelpClicked event - Then NavigateToTutorial effect is emitted`() {
        everySuspend { gpxRepository.getGpxFiles() } returns emptyList()

        runTest {
            val viewModel = createViewModel()

            viewModel.uiEffects.test {
                viewModel.onEvent(GpxCollectionUiEvents.HelpClicked)

                awaitItem() shouldBe GpxCollectionUiEffects.NavigateToTutorial
                analyticsService.loggedEvents shouldBe emptyList()
            }
        }
    }

    @Test
    fun `Given view model - When screen viewed - Then gpx history screen view is logged`() {
        everySuspend { gpxRepository.getGpxFiles() } returns emptyList()

        runTest {
            val viewModel = createViewModel()

            viewModel.onEvent(GpxCollectionUiEvents.ScreenViewed)

            analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.GPX_HISTORY))
        }
    }
}
