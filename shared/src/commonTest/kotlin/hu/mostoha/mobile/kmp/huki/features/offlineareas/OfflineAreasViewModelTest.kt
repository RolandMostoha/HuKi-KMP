package hu.mostoha.mobile.kmp.huki.features.offlineareas

import app.cash.turbine.test
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaAge
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaUsage
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineStorage
import hu.mostoha.mobile.kmp.huki.repository.FakeOfflineDownloadManager
import hu.mostoha.mobile.kmp.huki.repository.FakeOfflineRepository
import hu.mostoha.mobile.kmp.huki.repository.GpxRepository
import hu.mostoha.mobile.kmp.huki.service.DeviceStorageService
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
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
class OfflineAreasViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val gpxRepository = mock<GpxRepository>()
    private val analyticsService = FakeAnalyticsService()
    private lateinit var downloadManager: FakeOfflineDownloadManager
    private val deviceStorageService = object : DeviceStorageService {
        override fun availableBytes(): Long = AVAILABLE_BYTES
    }
    private val clock = object : Clock {
        override fun now(): Instant = NOW
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        everySuspend { gpxRepository.getGpxFiles() } returns listOf(GPX_FILE)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(repository: FakeOfflineRepository): OfflineAreasViewModel {
        downloadManager = FakeOfflineDownloadManager(repository)
        val viewModel = OfflineAreasViewModel(
            repository,
            downloadManager,
            gpxRepository,
            deviceStorageService,
            analyticsService,
            clock,
        )
        testDispatcher.scheduler.runCurrent()
        return viewModel
    }

    @Test
    fun `Given stored areas - When view model init - Then the areas carry their sizes last download dates and the storage summary`() {
        runTest {
            val repository = FakeOfflineRepository(listOf(GPX_AREA, ORPHAN_AREA), STORAGE)

            val actual = createViewModel(repository).uiState.value

            actual.isLoading shouldBe false
            actual.areas shouldBe listOf(
                OfflineAreaItem(
                    id = GPX_AREA.id,
                    name = GPX_AREA.name,
                    kind = OfflineAreaKind.GPX,
                    status = OfflineAreaStatus.COMPLETE,
                    sizeBytes = 60_000_000,
                    rasterTiles = 1_200,
                    mapboxTilePacks = 30,
                    downloadedAt = DOWNLOADED_AT.toLocalDateTime(TimeZone.currentSystemDefault()).date,
                    age = OfflineAreaAge.FRESH,
                    gpxFileUri = GPX_FILE.fileUri,
                    sourceReference = GPX_AREA.sourceReference,
                ),
                OfflineAreaItem(
                    id = ORPHAN_AREA.id,
                    name = ORPHAN_AREA.name,
                    kind = OfflineAreaKind.GPX,
                    status = OfflineAreaStatus.COMPLETE,
                    sizeBytes = 0,
                    rasterTiles = 0,
                    mapboxTilePacks = 0,
                    downloadedAt = CREATED_AT.toLocalDateTime(TimeZone.currentSystemDefault()).date,
                    age = OfflineAreaAge.FRESH,
                    gpxFileUri = null,
                    sourceReference = ORPHAN_AREA.sourceReference,
                ),
            )
            actual.storage shouldBe OfflineStorageUiModel(
                usedBytes = 100_000_000,
                availableBytes = AVAILABLE_BYTES,
                mapboxTilePacks = 75,
                mapboxTilePackLimit = OfflineStorage.MAPBOX_TILE_PACK_LIMIT,
            )
        }
    }

    @Test
    fun `Given storage without totals - When view model init - Then the areas show without the storage summary`() {
        runTest {
            val repository = FakeOfflineRepository(listOf(GPX_AREA), STORAGE.copy(usedBytes = null, mapboxTilePacks = null))

            val actual = createViewModel(repository).uiState.value

            actual.areas.single().sizeBytes shouldBe 60_000_000
            actual.storage shouldBe null
        }
    }

    @Test
    fun `Given a storage summary - When fractions are read - Then they are shares of free space and pack limit`() {
        val storage = OfflineStorageUiModel(
            usedBytes = 100,
            availableBytes = 300,
            mapboxTilePacks = 75,
            mapboxTilePackLimit = 750,
        )

        storage.usedFraction shouldBe 0.25f
        storage.mapboxTilePackFraction shouldBe 0.1f
    }

    @Test
    fun `Given an area with its gpx - When open clicked - Then the area opens`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(listOf(GPX_AREA), STORAGE))

            viewModel.uiEffects.test {
                viewModel.onEvent(OfflineAreasUiEvents.OpenClicked(viewModel.uiState.value.areas.first()))
                testDispatcher.scheduler.runCurrent()

                awaitItem() shouldBe OfflineAreasUiEffects.OpenArea(GPX_FILE.fileUri)
                analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineAreaOpened)
            }
        }
    }

    @Test
    fun `Given a drawn area - When open clicked - Then the area opens with its bounds`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(listOf(MANUAL_AREA), STORAGE))

            viewModel.uiEffects.test {
                viewModel.onEvent(OfflineAreasUiEvents.OpenClicked(viewModel.uiState.value.areas.first()))
                testDispatcher.scheduler.runCurrent()

                awaitItem() shouldBe OfflineAreasUiEffects.OpenManualArea(MANUAL_AREA.name, MANUAL_AREA.sourceReference)
            }
        }
    }

    @Test
    fun `Given the areas screen - When add clicked - Then drawing an area opens`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(emptyList(), STORAGE))

            viewModel.uiEffects.test {
                viewModel.onEvent(OfflineAreasUiEvents.AddClicked)
                testDispatcher.scheduler.runCurrent()

                awaitItem() shouldBe OfflineAreasUiEffects.DrawArea
            }
        }
    }

    @Test
    fun `Given the areas screen - When guide clicked - Then the offline guide opens`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(emptyList(), STORAGE))

            viewModel.uiEffects.test {
                viewModel.onEvent(OfflineAreasUiEvents.GuideClicked)
                testDispatcher.scheduler.runCurrent()

                awaitItem() shouldBe OfflineAreasUiEffects.NavigateToOfflineGuide
            }
        }
    }

    @Test
    fun `Given a pending delete - When delete confirmed - Then the area is deleted and gone from the list`() {
        runTest {
            val repository = FakeOfflineRepository(listOf(GPX_AREA), STORAGE)
            val viewModel = createViewModel(repository)

            viewModel.onEvent(OfflineAreasUiEvents.DeleteClicked(viewModel.uiState.value.areas.first()))
            viewModel.onEvent(OfflineAreasUiEvents.DeleteConfirmed)
            testDispatcher.scheduler.runCurrent()

            downloadManager.cancelled shouldBe listOf(GPX_AREA.id)
            repository.deletedAreaIds shouldBe listOf(GPX_AREA.id)
            viewModel.uiState.value.areas.shouldBeEmpty()
            viewModel.uiState.value.pendingDelete shouldBe null
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineAreaDeleted)
        }
    }

    @Test
    fun `Given a pending delete - When delete dismissed - Then nothing is deleted`() {
        runTest {
            val repository = FakeOfflineRepository(listOf(GPX_AREA), STORAGE)
            val viewModel = createViewModel(repository)

            viewModel.onEvent(OfflineAreasUiEvents.DeleteClicked(viewModel.uiState.value.areas.first()))
            viewModel.onEvent(OfflineAreasUiEvents.DeleteDismissed)
            testDispatcher.scheduler.runCurrent()

            repository.deletedAreaIds.shouldBeEmpty()
            viewModel.uiState.value.pendingDelete shouldBe null
        }
    }

    @Test
    fun `Given a pending refresh - When refresh confirmed - Then the area downloads again`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(listOf(GPX_AREA), STORAGE))

            viewModel.onEvent(OfflineAreasUiEvents.RefreshClicked(viewModel.uiState.value.areas.first()))
            viewModel.onEvent(OfflineAreasUiEvents.RefreshConfirmed)

            downloadManager.refreshed shouldBe listOf(GPX_AREA.id)
            viewModel.uiState.value.pendingRefresh shouldBe null
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineAreaRefreshed)
        }
    }

    @Test
    fun `Given a pending refresh - When refresh dismissed - Then nothing downloads`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(listOf(GPX_AREA), STORAGE))

            viewModel.onEvent(OfflineAreasUiEvents.RefreshClicked(viewModel.uiState.value.areas.first()))
            viewModel.onEvent(OfflineAreasUiEvents.RefreshDismissed)

            downloadManager.refreshed.shouldBeEmpty()
            viewModel.uiState.value.pendingRefresh shouldBe null
        }
    }

    @Test
    fun `Given a pending rename - When rename confirmed - Then the area shows the trimmed name`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(listOf(GPX_AREA), STORAGE))

            viewModel.onEvent(OfflineAreasUiEvents.RenameClicked(viewModel.uiState.value.areas.first()))
            viewModel.onEvent(OfflineAreasUiEvents.RenameConfirmed("  Pilis loop  "))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.areas.single().name shouldBe "Pilis loop"
            viewModel.uiState.value.pendingRename shouldBe null
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineAreaRenamed)
        }
    }

    @Test
    fun `Given a pending rename - When a blank name is confirmed - Then the name stays`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(listOf(GPX_AREA), STORAGE))

            viewModel.onEvent(OfflineAreasUiEvents.RenameClicked(viewModel.uiState.value.areas.first()))
            viewModel.onEvent(OfflineAreasUiEvents.RenameConfirmed("   "))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.areas.single().name shouldBe GPX_AREA.name
            viewModel.uiState.value.pendingRename shouldBe null
            analyticsService.loggedEvents.shouldBeEmpty()
        }
    }

    @Test
    fun `Given a pending rename - When rename dismissed - Then the name stays`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(listOf(GPX_AREA), STORAGE))

            viewModel.onEvent(OfflineAreasUiEvents.RenameClicked(viewModel.uiState.value.areas.first()))
            viewModel.onEvent(OfflineAreasUiEvents.RenameDismissed)
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.areas.single().name shouldBe GPX_AREA.name
            viewModel.uiState.value.pendingRename shouldBe null
        }
    }

    @Test
    fun `Given areas by status - When refresh is read - Then only complete areas can refresh`() {
        runTest {
            val areas = OfflineAreaStatus.entries.map { status -> GPX_AREA.copy(id = status.name, status = status) }
            val viewModel = createViewModel(FakeOfflineRepository(areas, STORAGE))

            val actual = viewModel.uiState.value.areas.associate { it.status to it.canRefresh }

            actual shouldBe OfflineAreaStatus.entries.associateWith { it == OfflineAreaStatus.COMPLETE }
        }
    }

    @Test
    fun `Given stored areas - When delete all confirmed - Then every area is deleted`() {
        runTest {
            val repository = FakeOfflineRepository(listOf(GPX_AREA, MANUAL_AREA), STORAGE)
            val viewModel = createViewModel(repository)

            viewModel.onEvent(OfflineAreasUiEvents.DeleteAllClicked)
            viewModel.onEvent(OfflineAreasUiEvents.DeleteAllConfirmed)
            testDispatcher.scheduler.runCurrent()

            repository.deletedAreaIds shouldBe listOf(GPX_AREA.id, MANUAL_AREA.id)
            viewModel.uiState.value.areas.shouldBeEmpty()
            viewModel.uiState.value.isDeleteAllPending shouldBe false
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineAreasAllDeleted)
        }
    }

    @Test
    fun `Given an area failing to delete - When delete all confirmed - Then the other areas are still deleted`() {
        runTest {
            val repository = FakeOfflineRepository(listOf(GPX_AREA, MANUAL_AREA), STORAGE).apply {
                failingAreaIds += GPX_AREA.id
            }
            val viewModel = createViewModel(repository)

            viewModel.onEvent(OfflineAreasUiEvents.DeleteAllClicked)
            viewModel.onEvent(OfflineAreasUiEvents.DeleteAllConfirmed)
            testDispatcher.scheduler.runCurrent()

            repository.deletedAreaIds shouldBe listOf(MANUAL_AREA.id)
            viewModel.uiState.value.areas.map { it.id } shouldBe listOf(GPX_AREA.id)
        }
    }

    @Test
    fun `Given a pending delete all - When dismissed - Then nothing is deleted`() {
        runTest {
            val repository = FakeOfflineRepository(listOf(GPX_AREA), STORAGE)
            val viewModel = createViewModel(repository)

            viewModel.onEvent(OfflineAreasUiEvents.DeleteAllClicked)
            viewModel.onEvent(OfflineAreasUiEvents.DeleteAllDismissed)
            testDispatcher.scheduler.runCurrent()

            repository.deletedAreaIds.shouldBeEmpty()
            viewModel.uiState.value.isDeleteAllPending shouldBe false
        }
    }

    @Test
    fun `Given an area last downloaded four months ago - When view model init - Then it is aging`() {
        runTest {
            val area = GPX_AREA.copy(downloadedAt = NOW - 120.days)

            val actual = createViewModel(FakeOfflineRepository(listOf(area), STORAGE)).uiState.value

            actual.areas.single().age shouldBe OfflineAreaAge.AGING
        }
    }

    @Test
    fun `Given an area last downloaded long ago - When view model init - Then it is old`() {
        runTest {
            val area = GPX_AREA.copy(downloadedAt = NOW - 200.days)

            val actual = createViewModel(FakeOfflineRepository(listOf(area), STORAGE)).uiState.value

            actual.areas.single().age shouldBe OfflineAreaAge.OLD
        }
    }

    @Test
    fun `Given no areas - When the state is read - Then delete all is unavailable`() {
        runTest {
            val viewModel = createViewModel(FakeOfflineRepository(emptyList(), STORAGE))

            viewModel.uiState.value.canDeleteAll shouldBe false
        }
    }

    companion object {
        private const val AVAILABLE_BYTES = 21_400_000_000L
        private val CREATED_AT = Instant.fromEpochMilliseconds(1_765_000_000_000)
        private val DOWNLOADED_AT = CREATED_AT + 40.days
        private val NOW = DOWNLOADED_AT + 10.days
        private val LAYERS = listOf(
            OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS),
            OfflineLayer.Raster(downloadableRasterLayers().first { it.layerKey == "freemap-hiking" }),
        )
        private val GPX_FILE = GpxFileItem(
            fileName = "okt_15.gpx",
            fileUri = "/data/container/external/okt_15.gpx",
            trackId = "okt_15",
            title = "OKT-15",
            totalDistance = 21.kilometers,
            travelTime = 6.hours,
            incline = 600,
            decline = 600,
            lastModified = CREATED_AT,
            lastOpened = null,
            origin = GpxOrigin.EXTERNAL,
        )
        private val GPX_AREA = OfflineArea(
            id = "area-1",
            kind = OfflineAreaKind.GPX,
            sourceReference = "external/okt_15.gpx",
            name = "OKT-15",
            corridorRadius = OfflineArea.GPX_CORRIDOR_RADIUS,
            layers = LAYERS,
            status = OfflineAreaStatus.COMPLETE,
            createdAt = CREATED_AT,
            downloadedAt = DOWNLOADED_AT,
        )
        private val MANUAL_AREA = GPX_AREA.copy(
            id = "area-3",
            kind = OfflineAreaKind.MANUAL,
            sourceReference = "manual:47700000,18900000,47750000,18970000",
            name = "Pilisszentkereszt",
        )
        private val ORPHAN_AREA = GPX_AREA.copy(
            id = "area-2",
            sourceReference = "external/deleted.gpx",
            name = "Deleted",
            downloadedAt = null,
        )
        private val STORAGE = OfflineStorage(
            areas = mapOf(GPX_AREA.id to OfflineAreaUsage(sizeBytes = 60_000_000, rasterTiles = 1_200, mapboxTilePacks = 30)),
            usedBytes = 100_000_000,
            mapboxTilePacks = 75,
        )
    }
}
