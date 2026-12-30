package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterDownloadProgress
import hu.mostoha.mobile.kmp.huki.util.TileImageInspector
import hu.mostoha.mobile.kmp.huki.util.TileUserAgentPolicy
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DefaultRasterTileDownloaderTest {

    private val store = FakeOfflineTileStore()
    private val requests = mutableListOf<HttpRequestData>()

    @Test
    fun `Given area tiles - When download - Then every tile is saved and the last progress is finished`() {
        runTest {
            val downloader = downloader { respond(PNG, HttpStatusCode.OK) }

            val actual = downloader.download(AREA, LAYER, TILES).last()

            actual shouldBe RasterDownloadProgress(total = 3, stored = 3, failed = 0, downloadedBytes = 3L * PNG.size)
            store.savedTiles.keys.map { it.second } shouldContainExactlyInAnyOrder TILES
        }
    }

    @Test
    fun `Given one tile already stored - When download - Then only the missing tiles are requested`() {
        runTest {
            store.addAreaTiles(AREA, LAYER.layerKey, TILES)
            store.saveTile(LAYER.layerKey, TILES.first(), PNG, isEmpty = false, etag = null)
            val downloader = downloader { respond(PNG, HttpStatusCode.OK) }

            val progress = downloader.download(AREA, LAYER, TILES).toList()

            requests.size shouldBe 2
            progress.first() shouldBe RasterDownloadProgress(total = 3, stored = 1, failed = 0, downloadedBytes = 0)
            progress.last().stored shouldBe 3
        }
    }

    @Test
    fun `Given area tiles added before - When download without tiles - Then the missing tiles are downloaded`() {
        runTest {
            store.addAreaTiles(AREA, LAYER.layerKey, TILES)
            store.saveTile(LAYER.layerKey, TILES.first(), PNG, isEmpty = false, etag = null)
            val downloader = downloader { respond(PNG, HttpStatusCode.OK) }

            val actual = downloader.download(AREA, LAYER, null).last()

            requests.size shouldBe 2
            actual shouldBe RasterDownloadProgress(total = 3, stored = 3, failed = 0, downloadedBytes = 2L * PNG.size)
        }
    }

    @Test
    fun `Given a stored area - When refresh - Then every tile is requested with its stored ETag`() {
        runTest {
            store.addAreaTiles(AREA, LAYER.layerKey, TILES)
            store.saveTile(LAYER.layerKey, TILES[0], PNG, isEmpty = false, etag = CURRENT_ETAG)
            store.saveTile(LAYER.layerKey, TILES[1], PNG, isEmpty = false, etag = "\"old\"")
            val downloader = downloader { request ->
                if (request.headers[HttpHeaders.IfNoneMatch] == CURRENT_ETAG) {
                    respond(ByteArray(0), HttpStatusCode.NotModified)
                } else {
                    respond(NEW_PNG, HttpStatusCode.OK, headersOf(HttpHeaders.ETag, CURRENT_ETAG))
                }
            }

            val progress = downloader.download(AREA, LAYER, null, refresh = true).toList()

            requests.map { it.headers[HttpHeaders.IfNoneMatch] } shouldContainExactlyInAnyOrder
                listOf(CURRENT_ETAG, "\"old\"", null)
            progress.first() shouldBe RasterDownloadProgress(total = 3, stored = 0, failed = 0, downloadedBytes = 0)
            progress.last() shouldBe
                RasterDownloadProgress(total = 3, stored = 3, failed = 0, downloadedBytes = 2L * NEW_PNG.size)
            TILES.map { store.savedTiles.getValue(LAYER.layerKey to it).size } shouldBe
                listOf(PNG.size, NEW_PNG.size, NEW_PNG.size)
        }
    }

    @Test
    fun `Given no tiles known for the layer - When download without tiles - Then it fails instead of finishing`() {
        runTest {
            val downloader = downloader { respond(PNG, HttpStatusCode.OK) }

            shouldThrow<IllegalStateException> { downloader.download(AREA, LAYER, null).toList() }

            requests.size shouldBe 0
        }
    }

    @Test
    fun `Given tiles outside the layer zoom range - When download - Then they are skipped`() {
        runTest {
            val downloader = downloader { respond(PNG, HttpStatusCode.OK) }

            val actual = downloader.download(AREA, LAYER, TILES + MapTile(z = 18, x = 0, y = 0)).last()

            actual.total shouldBe 3
        }
    }

    @Test
    fun `Given request - When download - Then it carries the offline User-Agent and the tile URL`() {
        runTest {
            val downloader = downloader { respond(PNG, HttpStatusCode.OK) }

            downloader.download(AREA, LAYER, listOf(MapTile(z = 14, x = 9056, y = 5739))).last()

            requests.single().headers[HttpHeaders.UserAgent] shouldBe TileUserAgentPolicy.offlineUserAgent
            requests.single().url.toString() shouldBe "https://b.tiles.test/14/9056/5739.png"
        }
    }

    @Test
    fun `Given transparent tile - When download - Then it is saved as empty with its ETag`() {
        runTest {
            val downloader = downloader(isTransparent = true) {
                respond(PNG, HttpStatusCode.OK, headersOf(HttpHeaders.ETag, "\"abc\""))
            }

            downloader.download(AREA, LAYER, TILES.take(1)).last()

            store.savedTiles.values.single() shouldBe FakeOfflineTileStore.SavedTile(PNG.size, isEmpty = true, etag = "\"abc\"")
        }
    }

    @Test
    fun `Given 404 response - When download - Then the tile is saved as empty`() {
        runTest {
            val downloader = downloader { respond(ByteArray(0), HttpStatusCode.NotFound) }

            val actual = downloader.download(AREA, LAYER, TILES.take(1)).last()

            actual.stored shouldBe 1
            store.savedTiles.values.single().isEmpty shouldBe true
        }
    }

    @Test
    fun `Given server error then success - When download - Then the tile is retried and saved`() {
        runTest {
            var calls = 0
            val downloader = downloader {
                calls++
                if (calls == 1) respond(ByteArray(0), HttpStatusCode.ServiceUnavailable) else respond(PNG, HttpStatusCode.OK)
            }

            val actual = downloader.download(AREA, LAYER, TILES.take(1)).last()

            actual shouldBe RasterDownloadProgress(total = 1, stored = 1, failed = 0, downloadedBytes = PNG.size.toLong())
        }
    }

    @Test
    fun `Given server error on every attempt - When download - Then the tile is counted as failed`() {
        runTest {
            val downloader = downloader { respond(ByteArray(0), HttpStatusCode.InternalServerError) }

            val actual = downloader.download(AREA, LAYER, TILES.take(1)).last()

            requests.size shouldBe 3
            actual shouldBe RasterDownloadProgress(total = 1, stored = 0, failed = 1, downloadedBytes = 0)
            actual.isFinished shouldBe true
        }
    }

    @Test
    fun `Given 429 response - When download - Then the download fails as rate limited`() {
        runTest {
            val downloader = downloader { respond(ByteArray(0), HttpStatusCode.TooManyRequests) }

            shouldThrow<RasterDownloadRateLimitedException> {
                downloader.download(AREA, LAYER, TILES).last()
            }
        }
    }

    @Test
    fun `Given 403 response - When download - Then the download fails as refused without a retry`() {
        runTest {
            val downloader = downloader { respond(ByteArray(0), HttpStatusCode.Forbidden) }

            shouldThrow<RasterDownloadRefusedException> {
                downloader.download(AREA, LAYER, TILES.take(1)).last()
            }
            requests.size shouldBe 1
        }
    }

    @Test
    fun `Given the same image for every tile and the canary - When download - Then it fails as refused and keeps none`() {
        runTest {
            val downloader = downloader { respond(PNG, HttpStatusCode.OK) }

            shouldThrow<RasterDownloadRefusedException> {
                downloader.download(AREA, LAYER, UNIFORM_TILES).last()
            }
            store.savedTiles shouldBe emptyMap()
        }
    }

    @Test
    fun `Given the same image for many tiles but not the canary - When download - Then every tile is saved`() {
        runTest {
            val downloader = downloader { request ->
                val isCanary = request.url.encodedPath.startsWith("/8/")
                respond(if (isCanary) OTHER_PNG else PNG, HttpStatusCode.OK)
            }

            val actual = downloader.download(AREA, LAYER, UNIFORM_TILES).last()

            actual.stored shouldBe UNIFORM_TILES.size.toLong()
            requests.count { it.url.encodedPath.startsWith("/8/") } shouldBe 1
        }
    }

    private fun downloader(
        isTransparent: Boolean = false,
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): DefaultRasterTileDownloader {
        val engine = MockEngine { request ->
            requests += request
            handler(request)
        }
        return DefaultRasterTileDownloader(
            httpClient = HttpClient(engine),
            store = store,
            imageInspector = FakeTileImageInspector(isTransparent),
        )
    }

    private class FakeTileImageInspector(private val isTransparent: Boolean) : TileImageInspector {
        override fun isTransparent(bytes: ByteArray): Boolean = isTransparent
    }

    companion object {
        private const val AREA = "area"
        private val PNG = byteArrayOf(1, 2, 3, 4)
        private val NEW_PNG = byteArrayOf(5, 6, 7, 8, 9)
        private const val CURRENT_ETAG = "\"current\""
        private val LAYER = OfflineRasterLayer(
            layerKey = "test",
            tiles = listOf("https://a.tiles.test/{z}/{x}/{y}.png", "https://b.tiles.test/{z}/{x}/{y}.png"),
            minZoom = 5,
            maxZoom = 17,
        )
        private val TILES = listOf(MapTile(14, 9056, 5738), MapTile(14, 9056, 5739), MapTile(13, 4528, 2869))
        private val OTHER_PNG = byteArrayOf(5, 6, 7, 8)

        /**
         * More tiles than the placeholder threshold, all answered with the same image.
         */
        private val UNIFORM_TILES = List(12) { MapTile(14, 9056 + it, 5738) }
    }
}
