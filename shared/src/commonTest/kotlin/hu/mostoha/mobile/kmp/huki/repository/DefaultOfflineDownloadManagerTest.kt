package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.database.FakeOfflineAreaDao
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineAnalyticsLayer
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOrigin
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOutcome
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLayerOutcome
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterDownloadProgress
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import hu.mostoha.mobile.kmp.huki.service.FakeAppForegroundMonitor
import hu.mostoha.mobile.kmp.huki.service.FakeCrashlyticsService
import hu.mostoha.mobile.kmp.huki.service.FakeNetworkMonitor
import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.time.Clock

class DefaultOfflineDownloadManagerTest {

    private val areaDao = FakeOfflineAreaDao()
    private val networkMonitor = FakeNetworkMonitor()
    private val foregroundMonitor = FakeAppForegroundMonitor()
    private val analyticsService = FakeAnalyticsService()
    private val crashlyticsService = FakeCrashlyticsService()

    @Test
    fun `Given layers - When start - Then the area downloads to completion`() {
        runTest {
            val manager = manager()

            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            manager.progress.value.getValue(areaId).isComplete shouldBe true
            manager.areas.first().single().status shouldBe OfflineAreaStatus.COMPLETE
        }
    }

    @Test
    fun `Given Mapbox region without an area - When created - Then the region is deleted`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader().apply { regionIds += "forgotten" }

            manager(FakeRasterTileDownloader(), mapbox)
            testScheduler.runCurrent()

            mapbox.regionIds.shouldBeEmpty()
        }
    }

    @Test
    fun `Given the leftovers can't be read - When created - Then downloads still work`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader().apply { regionsFailure = IllegalStateException("locked") }
            val manager = manager(FakeRasterTileDownloader(), mapbox)
            testScheduler.runCurrent()

            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            manager.progress.value.getValue(areaId).isComplete shouldBe true
        }
    }

    @Test
    fun `Given running download - When cancel - Then its progress and area are removed`() {
        runTest {
            val raster = FakeRasterTileDownloader(
                progress = { listOf(RasterDownloadProgress(total = 10, stored = 1, failed = 0, downloadedBytes = 10)) },
                finishGate = CompletableDeferred(),
            )
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            manager.cancel(areaId)

            manager.progress.value shouldBe emptyMap()
            manager.areas.first().shouldBeEmpty()
        }
    }

    @Test
    fun `Given running download - When the connection is lost - Then it stops with no connection`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            networkMonitor.isOnline.value = false
            testScheduler.runCurrent()

            val actual = manager.progress.value.getValue(areaId)
            actual.isFinished shouldBe true
            actual.layers.getValue(RASTER.id).error shouldBe OfflineDownloadError.NO_CONNECTION
            manager.areas.first().single().status shouldBe OfflineAreaStatus.INCOMPLETE
        }
    }

    @Test
    fun `Given download stopped offline - When back online - Then it starts again`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            networkMonitor.isOnline.value = false
            testScheduler.runCurrent()

            networkMonitor.isOnline.value = true
            testScheduler.runCurrent()

            raster.downloads.size shouldBe 2
            manager.progress.value.getValue(areaId).isFinished shouldBe false
        }
    }

    @Test
    fun `Given offline - When start - Then it waits for the connection`() {
        runTest {
            networkMonitor.isOnline.value = false
            val raster = FakeRasterTileDownloader()
            val manager = manager(raster)
            testScheduler.runCurrent()

            manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            raster.downloads.shouldBeEmpty()
            networkMonitor.isOnline.value = true
            testScheduler.runCurrent()

            raster.downloads.size shouldBe 1
        }
    }

    @Test
    fun `Given running download - When the app can no longer run work - Then it stops keeping its progress`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            foregroundMonitor.canRunWork.value = false
            testScheduler.runCurrent()

            manager.progress.value.getValue(areaId).isFinished shouldBe false
            foregroundMonitor.hasRunningWork shouldBe false
            manager.areas.first().single().status shouldBe OfflineAreaStatus.INCOMPLETE
        }
    }

    @Test
    fun `Given download stopped in the background - When the app is back - Then it continues`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            foregroundMonitor.canRunWork.value = false
            testScheduler.runCurrent()

            foregroundMonitor.canRunWork.value = true
            testScheduler.runCurrent()

            raster.downloads.size shouldBe 2
            foregroundMonitor.hasRunningWork shouldBe true
        }
    }

    @Test
    fun `Given running download - When paused - Then it stops keeping its area and progress`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            manager.pause(areaId)
            testScheduler.runCurrent()

            val actual = manager.progress.value.getValue(areaId)
            actual.isPaused shouldBe true
            actual.isFinished shouldBe false
            foregroundMonitor.hasRunningWork shouldBe false
            manager.areas.first().single().status shouldBe OfflineAreaStatus.INCOMPLETE
        }
    }

    @Test
    fun `Given paused download - When the app is back online and in the foreground - Then it stays paused`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            manager.pause(areaId)

            networkMonitor.isOnline.value = false
            foregroundMonitor.canRunWork.value = false
            testScheduler.runCurrent()
            networkMonitor.isOnline.value = true
            foregroundMonitor.canRunWork.value = true
            testScheduler.runCurrent()

            raster.downloads.size shouldBe 1
            manager.progress.value.getValue(areaId).isPaused shouldBe true
        }
    }

    @Test
    fun `Given download still stopping offline - When paused - Then it stays paused back online`() {
        runTest {
            val stopGate = CompletableDeferred<Unit>()
            val raster = SlowStoppingRasterTileDownloader(stopGate)
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            networkMonitor.isOnline.value = false
            testScheduler.runCurrent()

            manager.pause(areaId)
            stopGate.complete(Unit)
            testScheduler.runCurrent()
            networkMonitor.isOnline.value = true
            testScheduler.runCurrent()

            raster.startCount shouldBe 1
            manager.progress.value.getValue(areaId).isPaused shouldBe true
        }
    }

    @Test
    fun `Given download still stopping offline - When cancel - Then it does not start again back online`() {
        runTest {
            val stopGate = CompletableDeferred<Unit>()
            val raster = SlowStoppingRasterTileDownloader(stopGate)
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            networkMonitor.isOnline.value = false
            testScheduler.runCurrent()

            manager.cancel(areaId)
            stopGate.complete(Unit)
            testScheduler.runCurrent()
            networkMonitor.isOnline.value = true
            testScheduler.runCurrent()

            manager.areas.first().shouldBeEmpty()
            crashlyticsService.recordedExceptions.shouldBeEmpty()
        }
    }

    @Test
    fun `Given paused download - When resumed - Then it continues`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            manager.pause(areaId)

            manager.resume(areaId, geometry = null)
            testScheduler.runCurrent()

            raster.downloads.size shouldBe 2
            manager.progress.value.getValue(areaId).isPaused shouldBe false
            foregroundMonitor.hasRunningWork shouldBe true
        }
    }

    @Test
    fun `Given paused download - When resumed - Then its downloaded size keeps growing from where it stopped`() {
        runTest {
            var runs = 0
            val raster = FakeRasterTileDownloader(
                progress = {
                    runs++
                    if (runs == 1) {
                        listOf(HALF_DONE)
                    } else {
                        listOf(HALF_DONE.copy(downloadedBytes = 0), HALF_DONE.copy(stored = 6, downloadedBytes = 100))
                    }
                },
                finishGate = CompletableDeferred(),
            )
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            manager.pause(areaId)

            manager.resume(areaId, geometry = null)
            testScheduler.runCurrent()

            manager.progress.value.getValue(areaId).layers.getValue(RASTER.id).downloadedBytes shouldBe 600
        }
    }

    @Test
    fun `Given paused download - When Mapbox counts its stored packs again - Then they are not added twice`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val mapbox = FakeMapboxOfflineDownloader(
                progress = listOf(MapboxTileRegionProgress(22, 22, 63_000)),
                resumedProgress = listOf(
                    MapboxTileRegionProgress(8, 22, 56_000),
                    MapboxTileRegionProgress(22, 22, 63_000),
                ),
            )
            val manager = manager(raster, mapbox)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            manager.pause(areaId)

            manager.resume(areaId, geometry = null)
            testScheduler.runCurrent()

            manager.progress.value.getValue(areaId).layers.getValue(MAPBOX.id).downloadedBytes shouldBe 63_000
        }
    }

    @Test
    fun `Given paused download - When resumed - Then its size does not drop while Mapbox counts again`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val mapbox = FakeMapboxOfflineDownloader(
                progress = listOf(MapboxTileRegionProgress(20, 22, 60_000)),
                resumedProgress = listOf(MapboxTileRegionProgress(8, 22, 56_000)),
            )
            val manager = manager(raster, mapbox)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            manager.pause(areaId)

            manager.resume(areaId, geometry = null)
            testScheduler.runCurrent()

            manager.progress.value.getValue(areaId).layers.getValue(MAPBOX.id).downloadedBytes shouldBe 60_000
        }
    }

    @Test
    fun `Given area of an earlier session - When shown paused - Then it waits with its stored progress until resumed`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val earlier = manager(raster)
            val areaId = earlier.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            earlier.pause(areaId)
            val manager = manager()

            manager.showPaused(areaId)
            testScheduler.runCurrent()
            val paused = manager.progress.value.getValue(areaId)
            val pausedStatus = manager.areas.first().single().status
            manager.resume(areaId, GEOMETRY)
            testScheduler.runCurrent()

            paused.isPaused shouldBe true
            paused.isFinished shouldBe false
            pausedStatus shouldBe OfflineAreaStatus.INCOMPLETE
            manager.progress.value.getValue(areaId).isComplete shouldBe true
        }
    }

    @Test
    fun `Given a download of this session - When shown paused - Then it keeps running`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            manager.showPaused(areaId)

            manager.progress.value.getValue(areaId).isPaused shouldBe false
        }
    }

    @Test
    fun `Given paused refresh - When resumed - Then it continues as a refresh`() {
        runTest {
            val raster = FakeRasterTileDownloader()
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            foregroundMonitor.canRunWork.value = false
            testScheduler.runCurrent()
            manager.refresh(areaId)
            manager.pause(areaId)

            foregroundMonitor.canRunWork.value = true
            manager.resume(areaId, geometry = null)
            testScheduler.runCurrent()

            raster.refreshes shouldBe listOf(false, true)
        }
    }

    @Test
    fun `Given paused download - When cancel - Then its progress and area are removed`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            manager.pause(areaId)

            manager.cancel(areaId)

            manager.progress.value shouldBe emptyMap()
            manager.areas.first().shouldBeEmpty()
        }
    }

    @Test
    fun `Given refresh asked in the background - When the app is back - Then it runs as a refresh`() {
        runTest {
            val raster = FakeRasterTileDownloader()
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            foregroundMonitor.canRunWork.value = false
            testScheduler.runCurrent()

            manager.refresh(areaId)
            foregroundMonitor.canRunWork.value = true
            testScheduler.runCurrent()

            raster.refreshes shouldBe listOf(false, true)
            manager.areas.first().single().status shouldBe OfflineAreaStatus.COMPLETE
        }
    }

    @Test
    fun `Given running download - When it finishes - Then the background time is given back`() {
        runTest {
            val manager = manager()
            manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)

            testScheduler.runCurrent()

            foregroundMonitor.hasRunningWork shouldBe false
        }
    }

    @Test
    fun `Given a track download - When it completes - Then the download and each layer are reported complete`() {
        runTest {
            val manager = manager()

            manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            analyticsService.loggedEvents.map { it.name } shouldContainExactly listOf(
                "offline_download_complete_gpx",
                "offline_layer_mapbox_complete",
                "offline_layer_freemap_complete",
            )
            crashlyticsService.recordedExceptions.shouldBeEmpty()
        }
    }

    @Test
    fun `Given a tile server refusing - When the download finishes - Then the layer is reported refused with a non-fatal`() {
        runTest {
            val raster = FakeRasterTileDownloader(
                progress = { listOf(HALF_DONE) },
                failure = { RasterDownloadRefusedException("https://tile.example/8/1/1.png") },
            )
            val manager = manager(raster)

            manager.start(OfflineAreaKind.MANUAL, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            analyticsService.loggedEvents shouldContain AnalyticsEvent.OfflineLayerFinished(
                layer = OfflineAnalyticsLayer.FREEMAP,
                outcome = OfflineLayerOutcome.REFUSED,
                tiles = HALF_DONE.stored.toLong(),
                failedTiles = 0,
            )
            analyticsService.loggedEvents.first().name shouldBe "offline_download_incomplete_area"
            crashlyticsService.recordedExceptions.single().shouldBeInstanceOf<OfflineTileServerException>()
        }
    }

    @Test
    fun `Given running download - When cancel - Then it is reported cancelled`() {
        runTest {
            val raster = FakeRasterTileDownloader(progress = { listOf(HALF_DONE) }, finishGate = CompletableDeferred())
            val manager = manager(raster)
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()

            manager.cancel(areaId)

            val actual = analyticsService.loggedEvents.single() as AnalyticsEvent.OfflineDownloadFinished
            actual.outcome shouldBe OfflineDownloadOutcome.CANCELLED
            actual.origin shouldBe OfflineDownloadOrigin.GPX
        }
    }

    @Test
    fun `Given a finished area - When deleted - Then no cancel is reported`() {
        runTest {
            val manager = manager()
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            analyticsService.loggedEvents.clear()

            manager.cancel(areaId)

            analyticsService.loggedEvents.shouldBeEmpty()
        }
    }

    @Test
    fun `Given a complete area - When refreshed - Then the refresh is reported`() {
        runTest {
            val manager = manager()
            val areaId = manager.start(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS, GEOMETRY)
            testScheduler.runCurrent()
            analyticsService.loggedEvents.clear()

            manager.refresh(areaId)
            testScheduler.runCurrent()

            analyticsService.loggedEvents.first().name shouldBe "offline_download_complete_refresh"
        }
    }

    /**
     * Keeps running after its cancellation until [stopGate] opens, like a write that can't be interrupted.
     */
    private class SlowStoppingRasterTileDownloader(
        private val stopGate: CompletableDeferred<Unit>,
    ) : RasterTileDownloader {
        var startCount = 0

        override fun download(
            areaId: String,
            layer: OfflineRasterLayer,
            tiles: Collection<MapTile>?,
            refresh: Boolean,
        ): Flow<RasterDownloadProgress> =
            flow {
                startCount++
                emit(HALF_DONE)
                try {
                    awaitCancellation()
                } finally {
                    withContext(NonCancellable) { stopGate.await() }
                }
            }
    }

    private fun TestScope.manager(
        raster: RasterTileDownloader = FakeRasterTileDownloader(),
        mapbox: FakeMapboxOfflineDownloader = FakeMapboxOfflineDownloader(),
    ): DefaultOfflineDownloadManager {
        val dispatcher = StandardTestDispatcher(testScheduler)
        return DefaultOfflineDownloadManager(
            repository = DefaultOfflineRepository(
                areaDao = areaDao,
                tileStore = FakeOfflineTileStore(),
                rasterTileDownloader = raster,
                mapboxOfflineDownloader = mapbox,
                mapboxTileStoreUsageReader = FakeMapboxTileStoreUsageReader(mapbox),
                clock = Clock.System,
                defaultDispatcher = dispatcher,
            ),
            networkMonitor = networkMonitor,
            foregroundMonitor = foregroundMonitor,
            reporter = OfflineDownloadReporter(analyticsService, crashlyticsService, Clock.System),
            scope = backgroundScope,
            workDispatcher = dispatcher,
        )
    }

    private companion object {
        const val SOURCE = "file:///gpx/smoke.gpx"
        const val NAME = "Smoke"
        val LAYERS = listOf(
            OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS),
            OfflineLayer.Raster(downloadableRasterLayers().first()),
        )
        val MAPBOX = LAYERS.first()
        val RASTER = LAYERS.last()
        val HALF_DONE = RasterDownloadProgress(total = 10, stored = 5, failed = 0, downloadedBytes = 500)
        val GEOMETRY = OfflineAreaGeometry.Corridor(
            path = listOf(Location(47.7200, 18.8900), Location(47.7300, 18.9100)),
            radius = OfflineArea.GPX_CORRIDOR_RADIUS,
        )
    }
}
