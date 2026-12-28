package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.database.FakeOfflineAreaDao
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineError
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineErrorType
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaUsage
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterDownloadProgress
import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class DefaultOfflineRepositoryTest {

    private val areaDao = FakeOfflineAreaDao()
    private val clock = FakeClock()
    private val tileStore = FakeOfflineTileStore()

    @Test
    fun `Given layers - When createArea - Then the area is listed with its layers`() {
        runTest {
            val repository = repository()

            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            repository.areas.first() shouldBe listOf(area)
            area.layers shouldBe LAYERS
            area.status shouldBe OfflineAreaStatus.INCOMPLETE
            area.createdAt shouldBe NOW
        }
    }

    @Test
    fun `Given every layer succeeds - When download - Then the area is complete`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.download(area.id, CORRIDOR).last()

            actual.isComplete shouldBe true
            actual.fraction shouldBe 1f
            mapbox.styleUris.single() shouldBe listOf(BaseLayer.OUTDOORS.mapboxStyleUri)
            repository.areas.first().single().status shouldBe OfflineAreaStatus.COMPLETE
            areaDao.statusHistory shouldBe listOf("DOWNLOADING", "COMPLETE")
        }
    }

    @Test
    fun `Given vector overlay over a raster base map - When download - Then only its tileset region is loaded`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, listOf(TRAILS, HIKING))

            val actual = repository.download(area.id, CORRIDOR).last()

            actual.isComplete shouldBe true
            mapbox.styleUris.single() shouldBe listOf(OverlayLayer.TURISTAUTAK.offlineStyleUri)
        }
    }

    @Test
    fun `Given base map and vector overlay - When downloaded and deleted - Then each has its region and both are deleted`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, listOf(OUTDOORS, HIKING))

            val progress = repository.download(area.id, CORRIDOR).last()
            val regionIds = mapbox.regionIds.toList()
            val usage = repository.storage().areas.getValue(area.id)
            repository.deleteArea(area.id)

            progress.layers.keys shouldBe setOf(OUTDOORS.id, HIKING.id)
            regionIds.toSet() shouldBe setOf(area.id, HIKING.regionId(area.id))
            usage.mapboxTilePacks shouldBe 2 * FakeMapboxOfflineDownloader.REGION_PACKS
            usage.sizeBytes shouldBe 2 * FakeMapboxOfflineDownloader.REGION_BYTES
            mapbox.regionIds.shouldBeEmpty()
        }
    }

    @Test
    fun `Given download starts - When first progress - Then every layer is listed unfinished`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.download(area.id, CORRIDOR).first()

            actual.layers shouldBe LAYERS.associate { it.id to OfflineLayerProgress() }
        }
    }

    @Test
    fun `Given raster layer - When download - Then its tiles cover the corridor up to its max zoom`() {
        runTest {
            val raster = FakeRasterTileDownloader()
            val repository = repository(raster = raster)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            repository.download(area.id, CORRIDOR).last()

            val tiles = raster.downloads.single().second.orEmpty()
            tiles.minOf(MapTile::z) shouldBe 8
            tiles.maxOf(MapTile::z) shouldBe TRAILS.layer.maxZoom
        }
    }

    @Test
    fun `Given rate limited raster layer - When download - Then Mapbox still finishes and the area is incomplete`() {
        runTest {
            val raster = FakeRasterTileDownloader(
                progress = { listOf(RasterDownloadProgress(total = 10, stored = 3, failed = 0, downloadedBytes = 300)) },
                failure = { RasterDownloadRateLimitedException("url") },
            )
            val repository = repository(raster = raster)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.download(area.id, CORRIDOR).last()

            actual.layers.getValue(TRAILS.id) shouldBe OfflineLayerProgress(
                completed = 3,
                total = 10,
                downloadedBytes = 300,
                isFinished = true,
                error = OfflineDownloadError.RATE_LIMITED,
            )
            actual.layers.getValue(OUTDOORS.id).isComplete shouldBe true
            repository.areas.first().single().status shouldBe OfflineAreaStatus.INCOMPLETE
        }
    }

    @Test
    fun `Given refused raster layer - When download - Then the layer carries the refused error`() {
        runTest {
            val raster = FakeRasterTileDownloader(failure = { RasterDownloadRefusedException("url") })
            val repository = repository(raster = raster)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.download(area.id, CORRIDOR).last()

            actual.layers.getValue(TRAILS.id).error shouldBe OfflineDownloadError.REFUSED
        }
    }

    @Test
    fun `Given Mapbox tile pack limit - When download - Then the Mapbox layer carries the error`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader(
                error = MapboxOfflineError(MapboxOfflineErrorType.TILE_COUNT_EXCEEDED, "limit"),
            )
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.download(area.id, CORRIDOR).last()

            actual.layers.getValue(OUTDOORS.id).error shouldBe OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED
            actual.isComplete shouldBe false
        }
    }

    @Test
    fun `Given raster layers only - When download - Then Mapbox is not asked`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, listOf(TRAILS))

            repository.download(area.id, CORRIDOR).last()

            mapbox.regionIds.shouldBeEmpty()
        }
    }

    @Test
    fun `Given collector stops early - When download - Then the area is incomplete`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            repository.download(area.id, CORRIDOR).take(1).toList()

            repository.areas.first().single().status shouldBe OfflineAreaStatus.INCOMPLETE
        }
    }

    @Test
    fun `Given area left downloading by a killed process - When areas - Then it is incomplete`() {
        runTest {
            val area = repository().createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            areaDao.updateStatus(area.id, OfflineAreaStatus.DOWNLOADING.name)

            val actual = repository().areas.first().single().status

            actual shouldBe OfflineAreaStatus.INCOMPLETE
        }
    }

    @Test
    fun `Given refresh left downloading by a killed process - When areas - Then it stays complete`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()
            areaDao.updateStatus(area.id, OfflineAreaStatus.DOWNLOADING.name)

            val actual = repository().areas.first().single().status

            actual shouldBe OfflineAreaStatus.COMPLETE
        }
    }

    @Test
    fun `Given download running - When areas - Then it stays downloading`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            val statuses = mutableListOf<OfflineAreaStatus>()

            repository.download(area.id, CORRIDOR).collect {
                if (statuses.isEmpty()) statuses += repository.areas.first().single().status
            }

            statuses shouldBe listOf(OfflineAreaStatus.DOWNLOADING)
        }
    }

    @Test
    fun `Given started area - When download without path - Then the layers resume with their stored tiles`() {
        runTest {
            val raster = FakeRasterTileDownloader()
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(raster = raster, mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.download(area.id).last()

            actual.isComplete shouldBe true
            raster.downloads.single().second shouldBe null
            mapbox.geometries.single() shouldBe null
        }
    }

    @Test
    fun `Given complete area - When refresh - Then the raster layers download again`() {
        runTest {
            val raster = FakeRasterTileDownloader()
            val repository = repository(raster = raster)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()

            repository.download(area.id, refresh = true).last()

            raster.refreshes shouldBe listOf(false, true)
            repository.areas.first().single().status shouldBe OfflineAreaStatus.COMPLETE
        }
    }

    @Test
    fun `Given complete area - When refresh - Then the Mapbox region refreshes too`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()

            repository.download(area.id, refresh = true).last()

            mapbox.refreshes shouldBe listOf(false, true)
        }
    }

    @Test
    fun `Given area - When renamed - Then the areas carry the new name`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            repository.renameArea(area.id, "Pilis loop")

            repository.areas.first().single().name shouldBe "Pilis loop"
        }
    }

    @Test
    fun `Given GPX areas - When their file is renamed - Then they follow it and only automatic names change`() {
        runTest {
            val repository = repository()
            listOf("Smoke title", "smoke.gpx", "smoke", "My own name").forEach { name ->
                repository.createArea(OfflineAreaKind.GPX, "external/smoke.gpx", name, LAYERS)
            }

            repository.followRenamedGpx(GPX_FILE, "/data/gpx/external/Pilis tour.gpx")

            val actual = repository.areas.first()
            actual.map { it.sourceReference }.distinct() shouldBe listOf("external/Pilis tour.gpx")
            actual.map { it.name }.sorted() shouldBe listOf("My own name", "Pilis tour", "Pilis tour", "Pilis tour")
        }
    }

    @Test
    fun `Given area of another GPX - When a file is renamed - Then the area is unchanged`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, "routeplanner/smoke.gpx", "smoke.gpx", LAYERS)

            repository.followRenamedGpx(GPX_FILE, "/data/gpx/external/Pilis tour.gpx")

            repository.areas.first().single() shouldBe area
        }
    }

    @Test
    fun `Given complete area - When the refresh finishes - Then the download date moves to now`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()
            clock.now = LATER

            repository.download(area.id, refresh = true).last()

            repository.areas.first().single().downloadedAt shouldBe LATER
        }
    }

    @Test
    fun `Given complete area - When the refresh fails - Then the area stays complete`() {
        runTest {
            var isRefreshing = false
            val raster = FakeRasterTileDownloader(
                failure = { if (isRefreshing) RasterDownloadRateLimitedException("url") else null },
            )
            val repository = repository(raster = raster)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()
            isRefreshing = true
            clock.now = LATER

            val actual = repository.download(area.id, refresh = true).last()

            actual.isComplete shouldBe false
            repository.areas.first().single().status shouldBe OfflineAreaStatus.COMPLETE
            repository.areas.first().single().downloadedAt shouldBe NOW
        }
    }

    @Test
    fun `Given incomplete area - When the refresh fails - Then the area stays incomplete`() {
        runTest {
            val raster = FakeRasterTileDownloader(failure = { RasterDownloadRateLimitedException("url") })
            val repository = repository(raster = raster)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            repository.download(area.id, refresh = true).last()

            repository.areas.first().single().status shouldBe OfflineAreaStatus.INCOMPLETE
        }
    }

    @Test
    fun `Given downloaded area - When deleteArea - Then its row tiles and Mapbox region are removed`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()
            tileStore.addAreaTiles(area.id, TRAILS.layer.layerKey, listOf(MapTile(14, 1, 1)))

            repository.deleteArea(area.id)

            repository.areas.first().shouldBeEmpty()
            tileStore.areaTiles[area.id] shouldBe null
            mapbox.regionIds.shouldBeEmpty()
        }
    }

    @Test
    fun `Given downloaded area - When deleteArea - Then the storage read on the area's removal is already freed`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()
            val tile = MapTile(14, 1, 1)
            tileStore.addAreaTiles(area.id, TRAILS.layer.layerKey, listOf(tile))
            tileStore.saveTile(TRAILS.layer.layerKey, tile, ByteArray(TILE_BYTES), isEmpty = false, etag = null)
            val storageOnRemoval = async(UnconfinedTestDispatcher(testScheduler)) {
                repository.areas.first { it.isEmpty() }
                repository.storage()
            }

            repository.deleteArea(area.id)

            val actual = storageOnRemoval.await()
            actual.usedBytes shouldBe 0
            actual.mapboxTilePacks shouldBe 0
        }
    }

    @Test
    fun `Given Mapbox regions of unknown areas - When deleteLeftovers - Then only the stored areas keep theirs`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, listOf(OUTDOORS, HIKING))
            repository.download(area.id, CORRIDOR).last()
            mapbox.regionIds += listOf("forgotten", HIKING.regionId("forgotten"))

            repository.deleteLeftovers()

            mapbox.regionIds.toSet() shouldBe setOf(area.id, HIKING.regionId(area.id))
            tileStore.deleteUnrecordedFilesCount shouldBe 1
        }
    }

    @Test
    fun `Given every Mapbox region has its area - When deleteLeftovers - Then Mapbox is left alone`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            repository.download(area.id, CORRIDOR).last()

            repository.deleteLeftovers()

            mapbox.deleteRegionsCount shouldBe 0
        }
    }

    @Test
    fun `Given two areas sharing a tile - When storage - Then the shared tile counts per area but once in total`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val first = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            val second = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, listOf(TRAILS))
            repository.download(first.id, CORRIDOR).last()
            val tile = MapTile(14, 1, 1)
            tileStore.addAreaTiles(first.id, TRAILS.layer.layerKey, listOf(tile))
            tileStore.addAreaTiles(second.id, TRAILS.layer.layerKey, listOf(tile))
            tileStore.saveTile(TRAILS.layer.layerKey, tile, ByteArray(TILE_BYTES), isEmpty = false, etag = null)

            val actual = repository.storage()

            actual.areas[second.id] shouldBe OfflineAreaUsage(sizeBytes = TILE_BYTES.toLong(), rasterTiles = 1, mapboxTilePacks = 0)
            actual.areas[first.id] shouldBe OfflineAreaUsage(
                sizeBytes = tileStore.areaSizeBytes(first.id) + FakeMapboxOfflineDownloader.REGION_BYTES,
                rasterTiles = tileStore.areaStoredTileCount(first.id),
                mapboxTilePacks = FakeMapboxOfflineDownloader.REGION_PACKS,
            )
            actual.usedBytes shouldBe tileStore.totalSizeBytes() + FakeMapboxOfflineDownloader.REGION_BYTES
            actual.mapboxTilePacks shouldBe FakeMapboxOfflineDownloader.REGION_PACKS
        }
    }

    @Test
    fun `Given two Mapbox areas sharing packs - When storage - Then each area counts its region but the total once`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val first = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, listOf(OUTDOORS))
            val second = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, listOf(OUTDOORS))
            repository.download(first.id, CORRIDOR).last()
            repository.download(second.id, CORRIDOR).last()

            val actual = repository.storage()

            actual.areas.values.map { it.mapboxTilePacks } shouldBe List(2) { FakeMapboxOfflineDownloader.REGION_PACKS }
            actual.usedBytes shouldBe FakeMapboxOfflineDownloader.REGION_BYTES
            actual.mapboxTilePacks shouldBe FakeMapboxOfflineDownloader.REGION_PACKS
        }
    }

    @Test
    fun `Given half stored area - When storedProgress - Then each layer counts what it stored and none is finished`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val repository = repository(mapbox = mapbox)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)
            mapbox.regionIds += area.id
            val tiles = listOf(MapTile(14, 1, 1), MapTile(14, 1, 2))
            tileStore.addAreaTiles(area.id, TRAILS.layer.layerKey, tiles)
            tileStore.saveTile(TRAILS.layer.layerKey, tiles.first(), ByteArray(TILE_BYTES), isEmpty = false, etag = null)

            val actual = repository.storedProgress(area.id)

            actual?.layers shouldBe mapOf(
                OUTDOORS.id to OfflineLayerProgress(
                    completed = FakeMapboxOfflineDownloader.REGION_PACKS,
                    total = FakeMapboxOfflineDownloader.REGION_PACKS,
                    downloadedBytes = FakeMapboxOfflineDownloader.REGION_BYTES,
                ),
                TRAILS.id to OfflineLayerProgress(completed = 1, total = 2, downloadedBytes = TILE_BYTES.toLong()),
            )
        }
    }

    @Test
    fun `Given area killed before its tiles were listed - When storedProgress - Then every layer starts from zero`() {
        runTest {
            val repository = repository()
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.storedProgress(area.id)

            actual?.fraction shouldBe 0f
            actual?.isFinished shouldBe false
        }
    }

    @Test
    fun `Given unreadable Mapbox tile store - When storage - Then the areas are listed without totals`() {
        runTest {
            val mapbox = FakeMapboxOfflineDownloader()
            val usageReader = FakeMapboxTileStoreUsageReader(mapbox).apply { failure = IllegalStateException("schema") }
            val repository = repository(mapbox = mapbox, usageReader = usageReader)
            val area = repository.createArea(OfflineAreaKind.GPX, SOURCE, NAME, LAYERS)

            val actual = repository.storage()

            actual.areas.keys shouldBe setOf(area.id)
            actual.usedBytes shouldBe null
            actual.mapboxTilePacks shouldBe null
        }
    }

    private fun TestScope.repository(
        raster: RasterTileDownloader = FakeRasterTileDownloader(),
        mapbox: FakeMapboxOfflineDownloader = FakeMapboxOfflineDownloader(),
        usageReader: MapboxTileStoreUsageReader = FakeMapboxTileStoreUsageReader(mapbox),
    ) = DefaultOfflineRepository(
        areaDao = areaDao,
        tileStore = tileStore,
        rasterTileDownloader = raster,
        mapboxOfflineDownloader = mapbox,
        mapboxTileStoreUsageReader = usageReader,
        clock = clock,
        defaultDispatcher = StandardTestDispatcher(testScheduler),
    )

    private class FakeClock(var now: Instant = NOW) : Clock {
        override fun now(): Instant = now
    }

    companion object {
        private const val SOURCE = "file:///gpx/smoke.gpx"
        private const val NAME = "Smoke"
        private val GPX_FILE = GpxFileItem(
            fileName = "smoke.gpx",
            fileUri = "/data/gpx/external/smoke.gpx",
            trackId = "smoke",
            title = "Smoke title",
            totalDistance = 10.kilometers,
            travelTime = 2.hours,
            incline = 100,
            decline = 100,
            lastModified = Instant.fromEpochMilliseconds(0),
            lastOpened = null,
            origin = GpxOrigin.EXTERNAL,
        )
        private const val TILE_BYTES = 1_000
        private val NOW = Instant.fromEpochMilliseconds(1_765_000_000_000)
        private val LATER = NOW + 30.days
        private val OUTDOORS = OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS)
        private val TRAILS = OfflineLayer.Raster(downloadableRasterLayers().first { it.layerKey == "freemap-hiking" })
        private val HIKING = OfflineLayer.MapboxTileset(OverlayLayer.TURISTAUTAK)
        private val LAYERS = listOf(OUTDOORS, TRAILS)
        private val CORRIDOR = OfflineAreaGeometry.Corridor(
            path = listOf(Location(47.7200, 18.8900), Location(47.7300, 18.9100)),
            radius = OfflineArea.GPX_CORRIDOR_RADIUS,
        )
    }
}
