package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import app.cash.turbine.test
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLimitHit
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.GpxDetails
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit.PACKS
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit.TILES
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerEstimate
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineStorage
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.network.LocationIqAddress
import hu.mostoha.mobile.kmp.huki.model.network.LocationIqPlace
import hu.mostoha.mobile.kmp.huki.model.network.NetworkResult
import hu.mostoha.mobile.kmp.huki.repository.FakeMapboxTileStoreUsageReader
import hu.mostoha.mobile.kmp.huki.repository.FakeOfflineDownloadManager
import hu.mostoha.mobile.kmp.huki.repository.FakeOfflineSizeEstimator
import hu.mostoha.mobile.kmp.huki.repository.GeocodingRepository
import hu.mostoha.mobile.kmp.huki.repository.OfflineAreaNameResolver
import hu.mostoha.mobile.kmp.huki.service.DeviceStorageService
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import hu.mostoha.mobile.kmp.huki.service.FakeNetworkMonitor
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineDownloadViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val downloadManager = FakeOfflineDownloadManager()
    private val networkMonitor = FakeNetworkMonitor()
    private val analyticsService = FakeAnalyticsService()
    private val geocodingRepository = mock<GeocodingRepository>()
    private var availableBytes: Long? = null
    private val deviceStorageService = object : DeviceStorageService {
        override fun availableBytes(): Long? = availableBytes
    }
    private val usageReader = FakeMapboxTileStoreUsageReader()
    private var sizeEstimator = FakeOfflineSizeEstimator(
        mapOf(
            OUTDOORS_ID to Result.success(OUTDOORS_ESTIMATE),
            FREEMAP_ID to Result.success(FREEMAP_ESTIMATE),
        ),
    )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Given no area for the track - When opened - Then only the layers on the map are listed and selected`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            val actual = viewModel.uiState.value

            actual.step shouldBe OfflineDownloadStep.SELECT_LAYERS
            actual.options.map { it.title } shouldBe listOf(
                SharedRes.strings.layers_base_outdoors_title,
                SharedRes.strings.layers_overlay_freemap_title,
            )
            actual.options.map { it.kind } shouldBe listOf(OfflineLayerKind.BASE_MAP, OfflineLayerKind.OVERLAY)
            actual.options.all { it.isSelected } shouldBe true
        }
    }

    @Test
    fun `Given online only base layer - When opened - Then it is listed as online only and not selected`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(baseLayer = BaseLayer.MAPNIK)

            val actual = viewModel.uiState.value

            actual.options.map { it.isOnlineOnly to it.isSelected } shouldBe listOf(true to false, false to true)
            actual.options.last().id shouldBe FREEMAP_ID
        }
    }

    @Test
    fun `Given online only base layer - When toggled - Then it stays unselected`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(baseLayer = BaseLayer.MAPNIK)
            val onlineOnly = viewModel.uiState.value.options.first()

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(onlineOnly.id))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.options.first().isSelected shouldBe false
        }
    }

    @Test
    fun `Given a track around more than the raster area limit - When the raster layer is toggled off - Then the rest can download`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(ESTIMATES, OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS + 1)
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()
            viewModel.uiState.value.downloadLimit shouldBe OfflineDownloadLimit.TRACK_AREA_TOO_LARGE
            viewModel.uiState.value.isDownloadEnabled shouldBe false
            downloadManager.started shouldBe emptyList()
            analyticsService.loggedEvents shouldBe
                listOf(AnalyticsEvent.OfflineLimitReached(OfflineLimitHit.TRACK_AREA_TOO_LARGE))

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))
            testDispatcher.scheduler.runCurrent()
            viewModel.uiState.value.downloadLimit shouldBe null
            viewModel.uiState.value.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given a track around more than the largest area - When only Mapbox layers are selected - Then it is blocked`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(ESTIMATES, OfflineLimits.MAX_AREA_SQUARE_KILOMETERS + 1)
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.areaLimitingLayer shouldBe null
            viewModel.uiState.value.downloadLimit shouldBe OfflineDownloadLimit.TRACK_AREA_TOO_LARGE
            viewModel.uiState.value.isDownloadEnabled shouldBe false
        }
    }

    @Test
    fun `Given a raster layer over the tile limit - When download clicked - Then it is blocked`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(
                mapOf(
                    OUTDOORS_ID to Result.success(OUTDOORS_ESTIMATE),
                    FREEMAP_ID to Result.success(FREEMAP_ESTIMATE.copy(count = OfflineLimits.MAX_RASTER_TILES_PER_LAYER + 1)),
                ),
            )
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.downloadLimit shouldBe OfflineDownloadLimit.TOO_MANY_TILES
            viewModel.uiState.value.isDownloadEnabled shouldBe false
            downloadManager.started shouldBe emptyList()
        }
    }

    @Test
    fun `Given the layer over the tile limit - When toggled off - Then the rest can download`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(
                mapOf(
                    OUTDOORS_ID to Result.success(OUTDOORS_ESTIMATE),
                    FREEMAP_ID to Result.success(FREEMAP_ESTIMATE.copy(count = OfflineLimits.MAX_RASTER_TILES_PER_LAYER + 1)),
                ),
            )
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.downloadLimit shouldBe null
            viewModel.uiState.value.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given a track over the tile limit - When its layer is toggled off and on - Then the limit is reported once`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(
                mapOf(
                    OUTDOORS_ID to Result.success(OUTDOORS_ESTIMATE),
                    FREEMAP_ID to Result.success(FREEMAP_ESTIMATE.copy(count = OfflineLimits.MAX_RASTER_TILES_PER_LAYER + 1)),
                ),
            )
            val viewModel = openedViewModel()
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))
            testDispatcher.scheduler.runCurrent()
            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))
            testDispatcher.scheduler.runCurrent()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineLimitReached(OfflineLimitHit.TILES_GPX))
        }
    }

    @Test
    fun `Given less free space than the total and the reserve - When opened - Then the storage limit is reported`() {
        runTest(testDispatcher) {
            availableBytes = TOTAL_ESTIMATE.sizeBytes + OfflineLimits.STORAGE_RESERVE_BYTES - 1

            openedViewModel()
            testDispatcher.scheduler.runCurrent()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineLimitReached(OfflineLimitHit.STORAGE))
        }
    }

    @Test
    fun `Given less free space than the total and the reserve - When opened - Then the download is blocked and areas can be managed`() {
        runTest(testDispatcher) {
            availableBytes = TOTAL_ESTIMATE.sizeBytes + OfflineLimits.STORAGE_RESERVE_BYTES - 1

            val actual = openedViewModel().uiState.value

            actual.downloadLimit shouldBe OfflineDownloadLimit.NOT_ENOUGH_STORAGE
            actual.isDownloadEnabled shouldBe false
            actual.canManageAreas shouldBe true
        }
    }

    @Test
    fun `Given space freed after the storage block - When the same track is reopened - Then it can download`() {
        runTest(testDispatcher) {
            availableBytes = TOTAL_ESTIMATE.sizeBytes + OfflineLimits.STORAGE_RESERVE_BYTES - 1
            val viewModel = openedViewModel()
            availableBytes = TOTAL_ESTIMATE.sizeBytes + OfflineLimits.STORAGE_RESERVE_BYTES

            viewModel.open(source = GPX.toOfflineDownloadSource(), isDrawn = false)
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.downloadLimit shouldBe null
            viewModel.uiState.value.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given more packs than the device has left - When opened - Then the download is blocked and areas can be managed`() {
        runTest(testDispatcher) {
            usageReader.usedTilePacks = OfflineStorage.MAPBOX_TILE_PACK_LIMIT - OUTDOORS_ESTIMATE.count + 1

            val actual = openedViewModel().uiState.value

            actual.downloadLimit shouldBe OfflineDownloadLimit.NOT_ENOUGH_PACKS
            actual.isDownloadEnabled shouldBe false
            actual.canManageAreas shouldBe true
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.OfflineLimitReached(OfflineLimitHit.PACKS))
        }
    }

    @Test
    fun `Given exactly as many packs as the device has left - When opened - Then the download is allowed`() {
        runTest(testDispatcher) {
            usageReader.usedTilePacks = OfflineStorage.MAPBOX_TILE_PACK_LIMIT - OUTDOORS_ESTIMATE.count

            val actual = openedViewModel().uiState.value

            actual.downloadLimit shouldBe null
            actual.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given a track over the whole pack limit - When opened - Then deleting areas is not offered`() {
        runTest(testDispatcher) {
            sizeEstimator.setEstimate(
                OUTDOORS_ID,
                Result.success(OUTDOORS_ESTIMATE.copy(count = OfflineStorage.MAPBOX_TILE_PACK_LIMIT + 1)),
            )

            val actual = openedViewModel().uiState.value

            actual.downloadLimit shouldBe OfflineDownloadLimit.TOO_MANY_PACKS
            actual.isDownloadEnabled shouldBe false
            actual.canManageAreas shouldBe false
        }
    }

    @Test
    fun `Given the used packs can not be read - When opened - Then the download is allowed`() {
        runTest(testDispatcher) {
            usageReader.failure = IllegalStateException("locked")

            val actual = openedViewModel().uiState.value

            actual.downloadLimit shouldBe null
            actual.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given packs freed after the pack block - When the same track is reopened - Then it is estimated again and can download`() {
        runTest(testDispatcher) {
            usageReader.usedTilePacks = OfflineStorage.MAPBOX_TILE_PACK_LIMIT
            val viewModel = openedViewModel()
            sizeEstimator.estimatedLayerIds.clear()
            usageReader.usedTilePacks = 0

            viewModel.open(source = GPX.toOfflineDownloadSource(), isDrawn = false)
            testDispatcher.scheduler.runCurrent()

            sizeEstimator.estimatedLayerIds shouldContain OUTDOORS_ID
            viewModel.uiState.value.downloadLimit shouldBe null
            viewModel.uiState.value.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given enough free space - When opened - Then the download is allowed`() {
        runTest(testDispatcher) {
            availableBytes = TOTAL_ESTIMATE.sizeBytes + OfflineLimits.STORAGE_RESERVE_BYTES

            val actual = openedViewModel().uiState.value

            actual.downloadLimit shouldBe null
            actual.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given a layer stopped by the Mapbox pack limit - When finished - Then it shows why and areas can be managed`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.progress.update { progress ->
                progress.mapValues { (_, value) ->
                    OfflineDownloadProgress(
                        value.layers.mapValues { (id, _) ->
                            if (id == OUTDOORS_ID) {
                                OfflineLayerProgress(
                                    isFinished = true,
                                    error = OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED,
                                )
                            } else {
                                OfflineLayerProgress(10, 10, isFinished = true)
                            }
                        },
                    )
                }
            }
            testDispatcher.scheduler.runCurrent()

            val actual = viewModel.uiState.value
            actual.step shouldBe OfflineDownloadStep.DONE
            actual.layerDownloads.map { it.failureText } shouldBe listOf(
                SharedRes.strings.offline_download_layer_failed_pack_limit,
                SharedRes.strings.offline_download_layer_failed,
            )
            actual.canManageAreas shouldBe true
        }
    }

    @Test
    fun `Given estimates - When opened - Then every layer and the total show them`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            val actual = viewModel.uiState.value

            actual.options.map { it.estimate } shouldBe listOf(
                OfflineSizeEstimate.Ready(mapOf(PACKS to OUTDOORS_ESTIMATE.count), OUTDOORS_ESTIMATE.sizeBytes),
                OfflineSizeEstimate.Ready(mapOf(TILES to FREEMAP_ESTIMATE.count), FREEMAP_ESTIMATE.sizeBytes),
            )
            actual.totalEstimate shouldBe TOTAL_ESTIMATE
        }
    }

    @Test
    fun `Given nothing opened - When the state is read - Then it belongs to no track`() {
        OfflineDownloadUiState.Default.isOpenedFor(GPX.toOfflineDownloadSource()) shouldBe false
    }

    @Test
    fun `Given a downloaded track opened - When another track opens - Then the state belongs to the new one only`() {
        runTest(testDispatcher) {
            downloadManager.areas.value = listOf(area(OfflineAreaStatus.COMPLETE))
            val source = GPX.toOfflineDownloadSource()
            val otherSource = GPX.copy(fileUri = "file:///gpx/other.gpx").toOfflineDownloadSource()
            val viewModel = openedViewModel(source = source)

            viewModel.uiState.value.isOpenedFor(source) shouldBe true
            viewModel.uiState.value.isOpenedFor(otherSource) shouldBe false
            viewModel.open(source = otherSource, isDrawn = false)

            viewModel.uiState.value.isOpenedFor(source) shouldBe false
            viewModel.uiState.value.isOpenedFor(otherSource) shouldBe true
            viewModel.uiState.value.step shouldBe OfflineDownloadStep.SELECT_LAYERS
        }
    }

    @Test
    fun `Given estimates - When checked for already downloaded - Then only the ones with nothing left are`() {
        val testCases = listOf(
            mapOf(PACKS to 0L) to true,
            mapOf(PACKS to 0L, TILES to 0L) to true,
            mapOf(PACKS to 0L, TILES to 3L) to false,
            emptyMap<OfflineCountUnit, Long>() to false,
        )

        testCases.forEach { (counts, expected) ->
            OfflineSizeEstimate.Ready(counts, sizeBytes = 0).isAlreadyDownloaded shouldBe expected
        }
    }

    @Test
    fun `Given selected layer - When toggled off - Then the total leaves it out`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(OUTDOORS_ID))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.totalEstimate shouldBe
                OfflineSizeEstimate.Ready(mapOf(TILES to FREEMAP_ESTIMATE.count), FREEMAP_ESTIMATE.sizeBytes)
        }
    }

    @Test
    fun `Given Mapbox estimate still running - When opened - Then its layer and the total are loading`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(mapOf(FREEMAP_ID to Result.success(FREEMAP_ESTIMATE)))
            val viewModel = openedViewModel()

            val loading = viewModel.uiState.value
            sizeEstimator.complete(OUTDOORS_ID, OUTDOORS_ESTIMATE)
            testDispatcher.scheduler.runCurrent()

            loading.options.first().estimate shouldBe OfflineSizeEstimate.Loading
            loading.totalEstimate shouldBe OfflineSizeEstimate.Loading
            viewModel.uiState.value.totalEstimate shouldBe TOTAL_ESTIMATE
        }
    }

    @Test
    fun `Given Mapbox estimate fails - When opened - Then its layer and the total are unavailable`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(
                mapOf(
                    OUTDOORS_ID to Result.failure(IllegalStateException("Tile store")),
                    FREEMAP_ID to Result.success(FREEMAP_ESTIMATE),
                ),
            )

            val actual = openedViewModel().uiState.value

            actual.options.first().estimate shouldBe OfflineSizeEstimate.Unavailable
            actual.totalEstimate shouldBe OfflineSizeEstimate.Unavailable
            actual.isDownloadEnabled shouldBe true
        }
    }

    @Test
    fun `Given area for the track - When opened - Then no size is estimated`() {
        runTest(testDispatcher) {
            downloadManager.areas.value = listOf(area(OfflineAreaStatus.COMPLETE))

            openedViewModel()

            sizeEstimator.estimatedLayerIds shouldBe emptyList()
        }
    }

    @Test
    fun `Given every layer unselected - When opened - Then download is disabled`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.uiState.value.options.filter { it.isSelected }.forEach {
                viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(it.id))
            }
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.isDownloadEnabled shouldBe false
        }
    }

    @Test
    fun `Given selected layers - When download clicked - Then the track downloads with them`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            val started = downloadManager.started.single()
            started.sourceReference shouldBe "gpx/smoke.gpx"
            started.name shouldBe GPX.title
            started.geometry shouldBe OfflineAreaGeometry.Corridor(GPX.locations, OfflineArea.GPX_CORRIDOR_RADIUS)
            started.layers.map { it.id } shouldBe listOf(OUTDOORS_ID, FREEMAP_ID)
            viewModel.uiState.value.step shouldBe OfflineDownloadStep.DOWNLOADING
        }
    }

    @Test
    fun `Given running download - When progress arrives - Then each layer shows its count and estimated size`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.progress.update { progress ->
                progress.mapValues { (_, value) ->
                    OfflineDownloadProgress(value.layers.mapValues { OfflineLayerProgress(4, 10, downloadedBytes = 500) })
                }
            }
            testDispatcher.scheduler.runCurrent()

            val actual = viewModel.uiState.value
            actual.step shouldBe OfflineDownloadStep.DOWNLOADING
            actual.layerDownloads.map { Triple(it.unit, it.completedCount, it.expectedBytes) } shouldBe listOf(
                Triple(PACKS, 4L, OUTDOORS_ESTIMATE.sizeBytes),
                Triple(TILES, 4L, 500 + 6 * FREEMAP_TILE_BYTES),
            )
            actual.expectedBytes shouldBe OUTDOORS_ESTIMATE.sizeBytes + 500 + 6 * FREEMAP_TILE_BYTES
        }
    }

    @Test
    fun `Given running download - When its size passes the estimate - Then the missing part is still left`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            val layers = mapOf(
                OUTDOORS_ID to OfflineLayerProgress(9, 12, downloadedBytes = 80_000_000),
                FREEMAP_ID to OfflineLayerProgress(1_600, 2_353, downloadedBytes = 6_800_000),
            )
            downloadManager.progress.update { progress -> progress.mapValues { OfflineDownloadProgress(layers) } }
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.layerDownloads.map { it.expectedBytes } shouldBe listOf(
                80_000_000 + OUTDOORS_ESTIMATE.sizeBytes / 4,
                6_800_000 + 753 * FREEMAP_TILE_BYTES,
            )
        }
    }

    @Test
    fun `Given started download - When no layer reported yet - Then the estimates are left`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.progress.update { progress ->
                progress.mapValues { (_, value) ->
                    OfflineDownloadProgress(value.layers.mapValues { OfflineLayerProgress() })
                }
            }
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.expectedBytes shouldBe TOTAL_ESTIMATE.sizeBytes
        }
    }

    @Test
    fun `Given running download - When every layer finishes - Then it is done and complete`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.progress.update { progress ->
                progress.mapValues { (_, value) ->
                    OfflineDownloadProgress(
                        value.layers.mapValues { OfflineLayerProgress(10, 10, downloadedBytes = 500, isFinished = true) },
                    )
                }
            }
            testDispatcher.scheduler.runCurrent()

            val actual = viewModel.uiState.value
            actual.step shouldBe OfflineDownloadStep.DONE
            actual.isComplete shouldBe true
            actual.fraction shouldBe 1f
            actual.downloadedBytes shouldBe 1000L
        }
    }

    @Test
    fun `Given running download - When cancel clicked - Then it asks first and keeps downloading`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.CancelClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.cancelled.shouldBeEmpty()
            val actual = viewModel.uiState.value
            actual.isCancelConfirmShown shouldBe true
            actual.step shouldBe OfflineDownloadStep.DOWNLOADING
        }
    }

    @Test
    fun `Given cancel asked - When dismissed - Then the download goes on`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            viewModel.onEvent(OfflineDownloadUiEvents.CancelClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.CancelDismissed)
            testDispatcher.scheduler.runCurrent()

            downloadManager.cancelled.shouldBeEmpty()
            viewModel.uiState.value.isCancelConfirmShown shouldBe false
        }
    }

    @Test
    fun `Given cancel asked - When confirmed - Then the area is deleted and layers can be selected again`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            viewModel.onEvent(OfflineDownloadUiEvents.CancelClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.CancelConfirmed)
            testDispatcher.scheduler.runCurrent()

            downloadManager.cancelled shouldBe listOf("area-1")
            val actual = viewModel.uiState.value
            actual.step shouldBe OfflineDownloadStep.SELECT_LAYERS
            actual.isCancelConfirmShown shouldBe false
        }
    }

    @Test
    fun `Given cancel asked - When the download finishes - Then the question is gone and confirming keeps the area`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            viewModel.onEvent(OfflineDownloadUiEvents.CancelClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.progress.update { progress ->
                progress.mapValues { (_, value) ->
                    OfflineDownloadProgress(value.layers.mapValues { OfflineLayerProgress(10, 10, isFinished = true) })
                }
            }
            testDispatcher.scheduler.runCurrent()
            viewModel.onEvent(OfflineDownloadUiEvents.CancelConfirmed)
            testDispatcher.scheduler.runCurrent()

            downloadManager.cancelled.shouldBeEmpty()
            val actual = viewModel.uiState.value
            actual.step shouldBe OfflineDownloadStep.DONE
            actual.isCancelConfirmShown shouldBe false
        }
    }

    @Test
    fun `Given complete area from before - When opened - Then it is done`() {
        runTest(testDispatcher) {
            downloadManager.areas.value = listOf(area(OfflineAreaStatus.COMPLETE))

            val actual = openedViewModel().uiState.value

            actual.step shouldBe OfflineDownloadStep.DONE
            actual.isComplete shouldBe true
            actual.layerDownloads.map { it.title } shouldBe listOf(SharedRes.strings.layers_base_outdoors_title)
        }
    }

    @Test
    fun `Given area saved under an old app container path - When opened - Then it is found`() {
        runTest(testDispatcher) {
            downloadManager.areas.value = listOf(
                FakeOfflineDownloadManager.area(
                    id = "old",
                    sourceReference = "/old-container/Documents/gpx/smoke.gpx",
                    layers = listOf(OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS)),
                    status = OfflineAreaStatus.COMPLETE,
                ),
            )

            val actual = openedViewModel().uiState.value

            actual.areaId shouldBe "old"
            actual.step shouldBe OfflineDownloadStep.DONE
        }
    }

    @Test
    fun `Given stopped area from before - When retry clicked - Then the area resumes with the track`() {
        runTest(testDispatcher) {
            downloadManager.areas.value = listOf(area(OfflineAreaStatus.INCOMPLETE))
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.RetryClicked)

            viewModel.uiState.value.isComplete shouldBe false
            downloadManager.resumed shouldBe listOf("old")
            downloadManager.resumedGeometries shouldBe listOf(GPX.toOfflineDownloadSource().toOfflineAreaGeometry())
        }
    }

    @Test
    fun `Given offline - When download clicked - Then nothing downloads`() {
        runTest(testDispatcher) {
            networkMonitor.isOnline.value = false
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.isOffline shouldBe true
            viewModel.uiState.value.isDownloadEnabled shouldBe false
            downloadManager.started shouldBe emptyList()
        }
    }

    @Test
    fun `Given offline - When opened - Then every layer is estimated`() {
        runTest(testDispatcher) {
            networkMonitor.isOnline.value = false

            val actual = openedViewModel().uiState.value

            actual.totalEstimate shouldBe TOTAL_ESTIMATE
        }
    }

    @Test
    fun `Given a drawn area with deselected layer - When the area moves - Then it is estimated again keeping the selection`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(source = MANUAL)
            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))

            viewModel.onEvent(OfflineDownloadUiEvents.AreaChanged(MOVED_BOUNDS))
            testDispatcher.scheduler.runCurrent()
            viewModel.uiState.value.totalEstimate shouldBe OfflineSizeEstimate.Loading
            advanceTimeBy(AREA_ESTIMATE_WAIT_MS)
            testDispatcher.scheduler.runCurrent()

            val actual = viewModel.uiState.value
            actual.options.map { it.isSelected } shouldBe listOf(true, false)
            actual.options.first().estimate shouldBe OfflineSizeEstimate.Ready(mapOf(PACKS to 12), 76_000_000)
            sizeEstimator.estimatedGeometries.last() shouldBe OfflineAreaGeometry.Rectangle(MOVED_BOUNDS)
        }
    }

    @Test
    fun `Given a drawn area - When its raster layers are toggled - Then the largest allowed area follows them`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(source = LARGE_MANUAL, isDrawn = true)
            viewModel.uiState.value.areaLimitingLayer?.id shouldBe FREEMAP_ID
            viewModel.uiState.value.maxAreaSquareKilometers shouldBe OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.areaLimitingLayer shouldBe null
            viewModel.uiState.value.maxAreaSquareKilometers shouldBe OfflineLimits.MAX_AREA_SQUARE_KILOMETERS
        }
    }

    @Test
    fun `Given a drawn area too large for a raster layer - When it is toggled off - Then the rest is estimated and downloads`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(source = LARGE_MANUAL, isDrawn = true)
            sizeEstimator.estimatedGeometries shouldBe emptyList()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()
            downloadManager.started shouldBe emptyList()

            viewModel.onEvent(OfflineDownloadUiEvents.LayerToggled(FREEMAP_ID))
            testDispatcher.scheduler.runCurrent()
            viewModel.uiState.value.options.first().estimate shouldBe
                OfflineSizeEstimate.Ready(mapOf(PACKS to OUTDOORS_ESTIMATE.count), OUTDOORS_ESTIMATE.sizeBytes)
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.started.size shouldBe 1
        }
    }

    @Test
    fun `Given a drawn area - When it grows over every limit - Then it is not estimated until it fits again`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(source = MANUAL, isDrawn = true)
            val estimates = sizeEstimator.estimatedGeometries.size

            viewModel.onEvent(OfflineDownloadUiEvents.AreaChanged(HUGE_BOUNDS))
            advanceTimeBy(AREA_ESTIMATE_WAIT_MS)
            sizeEstimator.estimatedGeometries.size shouldBe estimates
            viewModel.onEvent(OfflineDownloadUiEvents.AreaChanged(MOVED_BOUNDS))
            advanceTimeBy(AREA_ESTIMATE_WAIT_MS)
            testDispatcher.scheduler.runCurrent()

            viewModel.uiState.value.totalEstimate shouldBe TOTAL_ESTIMATE
        }
    }

    @Test
    fun `Given a drawn area without a name - When download clicked - Then it downloads named after the settlement`() {
        runTest(testDispatcher) {
            everySuspend { geocodingRepository.reverseGeocode(any()) } returns NetworkResult.Success(PLACE)
            val viewModel = openedViewModel(source = MANUAL, isDrawn = true)

            viewModel.uiEffects.test {
                viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
                testDispatcher.scheduler.runCurrent()

                val started = downloadManager.started.single()
                started.kind shouldBe OfflineAreaKind.MANUAL
                started.name shouldBe "Pilisszentkereszt"
                started.geometry shouldBe OfflineAreaGeometry.Rectangle(BOUNDS)
                awaitItem() shouldBe OfflineDownloadUiEffects.Started(MANUAL)
            }
        }
    }

    @Test
    fun `Given a drawn area being named - When the panel closes - Then nothing is downloaded`() {
        runTest(testDispatcher) {
            everySuspend { geocodingRepository.reverseGeocode(any()) } calls { awaitCancellation() }
            val viewModel = openedViewModel(source = MANUAL, isDrawn = true)
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.AreaClosed)
            advanceUntilIdle()

            downloadManager.started shouldBe emptyList()
            viewModel.uiState.value shouldBe OfflineDownloadUiState.Default
        }
    }

    @Test
    fun `Given a drawn area downloaded - When the same area is drawn again - Then its layers can be selected`() {
        runTest(testDispatcher) {
            val source = MANUAL.copy(name = "Dobogókő")
            val viewModel = openedViewModel(source = source, isDrawn = true)
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()
            viewModel.onEvent(OfflineDownloadUiEvents.AreaClosed)

            viewModel.open(source = source, isDrawn = true)

            viewModel.uiState.value.step shouldBe OfflineDownloadStep.SELECT_LAYERS
        }
    }

    @Test
    fun `Given a drawn area downloading - When cancel confirmed - Then its download is deleted and the panel closes`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(source = MANUAL.copy(name = "Dobogókő"), isDrawn = true)
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.uiEffects.test {
                awaitItem()
                viewModel.onEvent(OfflineDownloadUiEvents.CancelClicked)
                viewModel.onEvent(OfflineDownloadUiEvents.CancelConfirmed)
                testDispatcher.scheduler.runCurrent()

                awaitItem() shouldBe OfflineDownloadUiEffects.Dismiss
                downloadManager.cancelled shouldBe listOf("area-1")
            }
        }
    }

    @Test
    fun `Given downloading - When pause clicked - Then the download is paused`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.PauseClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.paused shouldBe listOf("area-1")
            val actual = viewModel.uiState.value
            actual.step shouldBe OfflineDownloadStep.DOWNLOADING
            actual.isPaused shouldBe true
            actual.remainingTime shouldBe null
            analyticsService.loggedEvents shouldContain AnalyticsEvent.OfflineDownloadPaused
        }
    }

    @Test
    fun `Given a paused download - When resume clicked - Then it continues`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()
            viewModel.onEvent(OfflineDownloadUiEvents.PauseClicked)
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.ResumeClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.resumed shouldBe listOf("area-1")
            viewModel.uiState.value.isPaused shouldBe false
            analyticsService.loggedEvents shouldContain AnalyticsEvent.OfflineDownloadResumed
        }
    }

    @Test
    fun `Given a stopped area shown as paused - When resume clicked - Then it continues with the track`() {
        runTest(testDispatcher) {
            downloadManager.areas.value = listOf(area(OfflineAreaStatus.INCOMPLETE))
            downloadManager.showPaused("old")
            val viewModel = openedViewModel()
            val paused = viewModel.uiState.value

            viewModel.onEvent(OfflineDownloadUiEvents.ResumeClicked)
            testDispatcher.scheduler.runCurrent()

            paused.step shouldBe OfflineDownloadStep.DOWNLOADING
            paused.isPaused shouldBe true
            paused.fraction shouldBe 0.5f
            downloadManager.resumed shouldBe listOf("old")
            downloadManager.resumedGeometries shouldBe listOf(GPX.toOfflineDownloadSource().toOfflineAreaGeometry())
            viewModel.uiState.value.isPaused shouldBe false
        }
    }

    @Test
    fun `Given a paused download offline - When resume clicked - Then it waits for the connection`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()
            viewModel.onEvent(OfflineDownloadUiEvents.PauseClicked)
            networkMonitor.isOnline.value = false
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(OfflineDownloadUiEvents.ResumeClicked)
            testDispatcher.scheduler.runCurrent()

            downloadManager.resumed.shouldBeEmpty()
        }
    }

    @Test
    fun `Given a drawn area downloading - When the area moves - Then the download keeps its area`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel(source = MANUAL.copy(name = "Dobogókő"))
            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()
            val estimates = sizeEstimator.estimatedGeometries.size

            viewModel.onEvent(OfflineDownloadUiEvents.AreaChanged(MOVED_BOUNDS))
            advanceTimeBy(AREA_ESTIMATE_WAIT_MS)
            testDispatcher.scheduler.runCurrent()

            sizeEstimator.estimatedGeometries.size shouldBe estimates
            viewModel.uiState.value.step shouldBe OfflineDownloadStep.DOWNLOADING
        }
    }

    @Test
    fun `Given done - When done clicked - Then the sheet is dismissed`() {
        runTest(testDispatcher) {
            val viewModel = openedViewModel()

            viewModel.uiEffects.test {
                viewModel.onEvent(OfflineDownloadUiEvents.DoneClicked)

                awaitItem() shouldBe OfflineDownloadUiEffects.Dismiss
            }
        }
    }

    @Test
    fun `Given a sheet opened on an area - When the area is deleted and the sheet reopens - Then the sizes are estimated`() {
        runTest(testDispatcher) {
            downloadManager.areas.value = listOf(area(OfflineAreaStatus.COMPLETE))
            val viewModel = openedViewModel()

            downloadManager.areas.value = emptyList()
            viewModel.open(source = GPX.toOfflineDownloadSource(), isDrawn = false)

            viewModel.uiState.value.step shouldBe OfflineDownloadStep.SELECT_LAYERS
            viewModel.uiState.value.totalEstimate shouldBe TOTAL_ESTIMATE
        }
    }

    @Test
    fun `Given a track whose tiles are being counted - When download clicked - Then it waits for the tile limit check`() {
        runTest(testDispatcher) {
            sizeEstimator = FakeOfflineSizeEstimator(mapOf(OUTDOORS_ID to Result.success(OUTDOORS_ESTIMATE)))
            val viewModel = openedViewModel()

            viewModel.onEvent(OfflineDownloadUiEvents.DownloadClicked)
            testDispatcher.scheduler.runCurrent()
            downloadManager.started shouldBe emptyList()

            sizeEstimator.complete(FREEMAP_ID, FREEMAP_ESTIMATE)
            testDispatcher.scheduler.runCurrent()
            viewModel.uiState.value.isDownloadEnabled shouldBe true
        }
    }

    private fun openedViewModel(
        baseLayer: BaseLayer = BaseLayer.OUTDOORS,
        source: OfflineDownloadSource = GPX.toOfflineDownloadSource(),
        isDrawn: Boolean = false,
    ): OfflineDownloadViewModel {
        val viewModel = OfflineDownloadViewModel(
            downloadManager,
            sizeEstimator,
            OfflineAreaNameResolver(geocodingRepository),
            deviceStorageService,
            usageReader,
            analyticsService,
            networkMonitor,
            Clock.System,
        )
        viewModel.open(baseLayer, source, isDrawn)
        return viewModel
    }

    private fun OfflineDownloadViewModel.open(
        baseLayer: BaseLayer = BaseLayer.OUTDOORS,
        source: OfflineDownloadSource,
        isDrawn: Boolean,
    ) {
        onEvent(
            OfflineDownloadUiEvents.Opened(
                source = source,
                baseLayer = baseLayer,
                visibleOverlays = listOf(OverlayLayer.FREEMAP_HIKING),
                isDrawn = isDrawn,
            ),
        )
        testDispatcher.scheduler.runCurrent()
    }

    private fun area(status: OfflineAreaStatus) = FakeOfflineDownloadManager.area("old", GPX.fileUri, listOf(OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS)), status)

    private companion object {
        const val AREA_ESTIMATE_WAIT_MS = 300L
        const val FREEMAP_TILE_BYTES = 4_700L
        val BOUNDS = OfflineAreaBounds(south = 47.70, west = 18.88, north = 47.74, east = 18.94)
        val MOVED_BOUNDS = OfflineAreaBounds(south = 47.75, west = 18.90, north = 47.79, east = 18.96)
        val MANUAL = OfflineDownloadSource.Manual(name = null, bounds = BOUNDS)
        val LARGE_MANUAL = OfflineDownloadSource.Manual(
            name = "Pilis",
            bounds = OfflineAreaBounds(south = 47.6, west = 18.7, north = 47.82, east = 19.03),
        )
        val HUGE_BOUNDS = OfflineAreaBounds(south = 47.0, west = 18.0, north = 48.0, east = 19.0)
        val PLACE = LocationIqPlace(
            placeId = "1",
            osmId = "2",
            osmType = "node",
            licence = "",
            lat = 47.72,
            lon = 18.91,
            displayName = "Pilisszentkereszt, Pest",
            address = LocationIqAddress(city = "Pilisszentkereszt"),
        )
        val OUTDOORS_ID = OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS).id
        const val FREEMAP_ID = "raster:freemap-hiking"
        val OUTDOORS_ESTIMATE = OfflineLayerEstimate(count = 12, unit = PACKS, sizeBytes = 76_000_000)
        val FREEMAP_ESTIMATE = OfflineLayerEstimate(count = 2_353, unit = TILES, sizeBytes = 4_600_000)
        val ESTIMATES = mapOf(
            OUTDOORS_ID to Result.success(OUTDOORS_ESTIMATE),
            FREEMAP_ID to Result.success(FREEMAP_ESTIMATE),
        )
        val TOTAL_ESTIMATE = OfflineSizeEstimate.Ready(
            counts = mapOf(TILES to FREEMAP_ESTIMATE.count, PACKS to OUTDOORS_ESTIMATE.count),
            sizeBytes = OUTDOORS_ESTIMATE.sizeBytes + FREEMAP_ESTIMATE.sizeBytes,
        )
        val GPX = GpxDetails(
            fileName = "smoke.gpx",
            fileUri = "file:///gpx/smoke.gpx",
            title = "Smoke",
            locations = listOf(Location(47.72, 18.89), Location(47.73, 18.91)),
            waypoints = emptyList(),
            bounds = emptyList(),
            totalDistance = 2.kilometers,
            travelTime = 1.hours,
            altitudeRange = 100 to 300,
            incline = 200,
            decline = 0,
        )
    }
}
