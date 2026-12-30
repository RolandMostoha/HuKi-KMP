package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineError
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineErrorType
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegionProgress
import hu.mostoha.mobile.kmp.huki.service.FakeMapboxOfflineService
import hu.mostoha.mobile.kmp.huki.util.cornerRing
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DefaultMapboxOfflineDownloaderTest {

    @Test
    fun `Given cover tiles - When download - Then the region geometry is their zoom 13 squares`() {
        runTest {
            val service = FakeMapboxOfflineService()
            val tiles = listOf(MapTile(12, 2264, 1434), MapTile(13, 4528, 2869), MapTile(14, 9056, 5738), MapTile(14, 9057, 5739))

            DefaultMapboxOfflineDownloader(service).download(AREA, tiles, STYLES).toList()

            val request = service.requests.single()
            request.regionId shouldBe AREA
            request.styleUris shouldBe STYLES
            val polygon = request.polygons.orEmpty().single()
            polygon.size shouldBe 5
            polygon.first() shouldBe polygon.last()
        }
    }

    @Test
    fun `Given regions - When deleteRegions - Then all go and the tile store cache is cleared once`() {
        runTest {
            val service = FakeMapboxOfflineService()
            val downloader = DefaultMapboxOfflineDownloader(service)
            downloader.download(AREA, TILES, STYLES).toList()
            downloader.download("$AREA:trails", TILES, STYLES).toList()

            downloader.deleteRegions(listOf(AREA, "$AREA:trails", "unknown"))

            downloader.regions() shouldBe emptyList()
            service.clearTileStoreCacheCount shouldBe 1
        }
    }

    @Test
    fun `Given no cover tiles - When download - Then the region keeps its stored geometry`() {
        runTest {
            val service = FakeMapboxOfflineService()

            DefaultMapboxOfflineDownloader(service).download(AREA, null, STYLES).toList()

            service.requests.single().polygons shouldBe null
        }
    }

    @Test
    fun `Given progress - When download - Then it is emitted until the region finishes`() {
        runTest {
            val service = FakeMapboxOfflineService(progress = listOf(PROGRESS, PROGRESS.copy(completedResourceCount = 10)))

            val actual = DefaultMapboxOfflineDownloader(service).download(AREA, TILES, STYLES).toList()

            actual shouldBe listOf(PROGRESS, PROGRESS.copy(completedResourceCount = 10))
        }
    }

    @Test
    fun `Given tile count exceeded - When download - Then it fails with the Mapbox error`() {
        runTest {
            val error = MapboxOfflineError(MapboxOfflineErrorType.TILE_COUNT_EXCEEDED, "limit")
            val service = FakeMapboxOfflineService(error = error)

            val actual = shouldThrow<MapboxOfflineException> {
                DefaultMapboxOfflineDownloader(service).download(AREA, TILES, STYLES).toList()
            }

            actual.error shouldBe error
        }
    }

    @Test
    fun `Given running download - When collector stops - Then the region load is cancelled`() {
        runTest {
            val service = FakeMapboxOfflineService(progress = listOf(PROGRESS), finishes = false)

            DefaultMapboxOfflineDownloader(service).download(AREA, TILES, STYLES).first()

            service.cancelCount shouldBe 1
        }
    }

    @Test
    fun `Given refresh - When download - Then Mapbox updates expired packs`() {
        runTest {
            val service = FakeMapboxOfflineService()

            DefaultMapboxOfflineDownloader(service).download(AREA, null, STYLES, refresh = true).toList()

            service.requests.single().acceptsExpired shouldBe false
        }
    }

    @Test
    fun `Given first download - When download - Then Mapbox keeps expired packs`() {
        runTest {
            val service = FakeMapboxOfflineService()

            DefaultMapboxOfflineDownloader(service).download(AREA, TILES, STYLES).toList()

            service.requests.single().acceptsExpired shouldBe true
        }
    }

    @Test
    fun `Given region - When deleteRegions - Then it is no longer listed`() {
        runTest {
            val service = FakeMapboxOfflineService()
            val downloader = DefaultMapboxOfflineDownloader(service)
            downloader.download(AREA, TILES, STYLES).toList()

            downloader.deleteRegions(listOf(AREA))

            downloader.regions().shouldBeEmpty()
        }
    }

    @Test
    fun `Given region - When deleteRegions - Then the tile store cache is cleared once`() {
        runTest {
            val service = FakeMapboxOfflineService()

            DefaultMapboxOfflineDownloader(service).deleteRegions(listOf(AREA))

            service.clearTileStoreCacheCount shouldBe 1
        }
    }

    @Test
    fun `Given Mapbox fails to clear the tile store cache - When deleteRegions - Then the region is still deleted`() {
        runTest {
            val service = FakeMapboxOfflineService().apply { clearTileStoreCacheError = "Disk busy" }
            val downloader = DefaultMapboxOfflineDownloader(service)
            downloader.download(AREA, TILES, STYLES).toList()

            downloader.deleteRegions(listOf(AREA))

            downloader.regions().shouldBeEmpty()
        }
    }

    @Test
    fun `Given a tile on a pack border - When download - Then its region does not touch the packs next to it`() {
        runTest {
            val service = FakeMapboxOfflineService()
            val tile = MapTile(z = 13, x = 4_532, y = 2_856)

            DefaultMapboxOfflineDownloader(service).download(AREA, listOf(tile), STYLES).toList()

            val ring = service.requests.single().polygons.orEmpty().single()
            val border = tile.cornerRing()
            ring.minOf { it.longitude } shouldBeGreaterThan border.minOf { it.longitude }
            ring.maxOf { it.longitude } shouldBeLessThan border.maxOf { it.longitude }
            ring.minOf { it.latitude } shouldBeGreaterThan border.minOf { it.latitude }
            ring.maxOf { it.latitude } shouldBeLessThan border.maxOf { it.latitude }
        }
    }

    @Test
    fun `Given Mapbox clears its cache - When clearAmbientCache - Then the cache is cleared once`() {
        runTest {
            val service = FakeMapboxOfflineService()

            DefaultMapboxOfflineDownloader(service).clearAmbientCache()

            service.clearCacheCount shouldBe 1
        }
    }

    @Test
    fun `Given Mapbox fails to clear its cache - When clearAmbientCache - Then it fails with the message`() {
        runTest {
            val service = FakeMapboxOfflineService().apply { clearCacheError = "Disk busy" }

            val actual = shouldThrow<IllegalStateException> {
                DefaultMapboxOfflineDownloader(service).clearAmbientCache()
            }

            actual.message shouldBe "Disk busy"
        }
    }

    @Test
    fun `Given tile - When cornerRing - Then it spans the tile bounds`() {
        val ring = MapTile(1, 1, 0).cornerRing()

        ring.first() shouldBe Location(ring.first().latitude, 0.0)
        ring.first().latitude shouldBe (85.0511 plusOrMinus 0.001)
        ring[2] shouldBe Location(0.0, 180.0)
    }

    companion object {
        private const val AREA = "area"
        private val STYLES = listOf("mapbox://styles/mapbox/outdoors-v12")
        private val TILES = listOf(MapTile(13, 4528, 2869))
        private val PROGRESS = MapboxTileRegionProgress(1, 20, 1000)
    }
}
