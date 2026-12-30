package hu.mostoha.mobile.kmp.huki.repository

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterDownloadProgress
import hu.mostoha.mobile.kmp.huki.util.TileImageInspector
import hu.mostoha.mobile.kmp.huki.util.TileUserAgentPolicy
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Polite to community tile servers: a few parallel requests, HuKi's User-Agent, backoff on errors, stop on 429 / 403
 * and on a placeholder image served for every tile.
 */
class DefaultRasterTileDownloader(
    private val httpClient: HttpClient,
    private val store: OfflineTileStore,
    private val imageInspector: TileImageInspector,
    private val parallelRequests: Int = PARALLEL_REQUESTS,
    private val retryDelay: Duration = RETRY_DELAY,
) : RasterTileDownloader {

    override fun download(
        areaId: String,
        layer: OfflineRasterLayer,
        tiles: Collection<MapTile>?,
        refresh: Boolean,
    ): Flow<RasterDownloadProgress> =
        channelFlow {
            if (tiles != null) {
                store.addAreaTiles(areaId, layer.layerKey, tiles.filter { it.z in layer.minZoom..layer.maxZoom })
            }
            val total = store.areaTileCount(areaId, layer.layerKey)
            // Without a geometry and tiles listed by an earlier start, nothing is known to download: not a success
            check(total > 0) { "No tiles to download for ${layer.layerKey}" }
            val queued = if (refresh) {
                store.areaTileEtags(areaId, layer.layerKey)
            } else {
                store.missingTiles(areaId, layer.layerKey).associateWith { null }
            }
            val mutex = Mutex()
            val placeholderGuard = PlaceholderGuard()
            var progress = RasterDownloadProgress(
                total = total,
                stored = total - queued.size,
                failed = 0,
                downloadedBytes = 0,
            )
            send(progress)
            val queue = Channel<Pair<MapTile, String?>>(Channel.UNLIMITED)
            queued.forEach { (tile, etag) -> queue.send(tile to etag) }
            queue.close()
            coroutineScope {
                repeat(parallelRequests) {
                    launch {
                        for ((tile, etag) in queue) {
                            val bytes = downloadTile(layer, tile, etag, placeholderGuard)
                            val updated = mutex.withLock {
                                progress = if (bytes != null) {
                                    progress.copy(
                                        stored = progress.stored + 1,
                                        downloadedBytes = progress.downloadedBytes + bytes,
                                    )
                                } else {
                                    progress.copy(failed = progress.failed + 1)
                                }
                                progress
                            }
                            send(updated)
                        }
                    }
                }
            }
        }

    /**
     * Returns the downloaded byte count, 0 for a tile unchanged since [etag], or null when it failed after every retry.
     */
    private suspend fun downloadTile(
        layer: OfflineRasterLayer,
        tile: MapTile,
        etag: String?,
        placeholderGuard: PlaceholderGuard,
    ): Long? {
        val url = tileUrl(layer, tile)
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(retryDelay * (1 shl (attempt - 1)))
            val result = try {
                fetch(url, etag)?.also {
                    if (!it.isEmpty && !it.isNotModified) rejectPlaceholder(layer, tile, it.bytes, placeholderGuard)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: RasterDownloadStoppedException) {
                throw exception
            } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
                Logger.w(exception) { "Offline: tile request failed, attempt ${attempt + 1}" }
                null
            } ?: return@repeat
            if (result.isNotModified) return 0
            store.saveTile(layer.layerKey, tile, result.bytes, result.isEmpty, result.etag)
            return result.bytes.size.toLong()
        }
        return null
    }

    /**
     * Fails with [RasterDownloadRefusedException] when [bytes] is a placeholder: then the tiles stored with it are
     * deleted, so a later download fetches them again.
     */
    private suspend fun rejectPlaceholder(
        layer: OfflineRasterLayer,
        tile: MapTile,
        bytes: ByteArray,
        guard: PlaceholderGuard,
    ) = guard.mutex.withLock {
        val suspects = guard.detector.record(tile, bytes) ?: return@withLock
        val canaryZoom = maxOf(layer.minZoom, PlaceholderTileDetector.CANARY_ZOOM)
        val canary = if (tile.z > canaryZoom) tile.parent(tile.z - canaryZoom) else tile
        // A suspect as its own canary always matches: the next suspect from a deeper zoom decides instead
        if (canary in suspects) return@withLock
        val canaryBytes = fetch(tileUrl(layer, canary))?.bytes ?: return@withLock
        if (canaryBytes.contentEquals(bytes)) {
            Logger.w { "Offline: ${layer.layerKey} answers with a placeholder tile, download refused." }
            store.deleteTiles(layer.layerKey, suspects)
            throw RasterDownloadRefusedException(tileUrl(layer, tile))
        }
        guard.detector.markReal(bytes)
    }

    /**
     * Returns null for a response worth retrying.
     */
    private suspend fun fetch(url: String, etag: String? = null): TileResponse? {
        val response = httpClient.get(url) {
            header(HttpHeaders.UserAgent, TileUserAgentPolicy.offlineUserAgent)
            etag?.let { header(HttpHeaders.IfNoneMatch, it) }
        }
        return when {
            response.status == HttpStatusCode.NotModified -> TileResponse.NotModified
            response.status == HttpStatusCode.TooManyRequests -> throw RasterDownloadRateLimitedException(url)
            response.status == HttpStatusCode.Forbidden -> throw RasterDownloadRefusedException(url)
            // No tile at this position: nothing to draw, same as a transparent tile
            response.status == HttpStatusCode.NotFound || response.status == HttpStatusCode.NoContent ->
                TileResponse(ByteArray(0), isEmpty = true, etag = null)
            response.status.isSuccess() -> {
                val bytes = response.bodyAsBytes()
                TileResponse(bytes, imageInspector.isTransparent(bytes), response.headers[HttpHeaders.ETag])
            }
            else -> null
        }
    }

    private fun tileUrl(layer: OfflineRasterLayer, tile: MapTile): String =
        layer.tiles[(tile.x + tile.y) % layer.tiles.size]
            .replace("{z}", tile.z.toString())
            .replace("{x}", tile.x.toString())
            .replace("{y}", tile.y.toString())

    private class PlaceholderGuard(
        val detector: PlaceholderTileDetector = PlaceholderTileDetector(),
        val mutex: Mutex = Mutex(),
    )

    private class TileResponse(
        val bytes: ByteArray,
        val isEmpty: Boolean,
        val etag: String?,
        val isNotModified: Boolean = false,
    ) {
        companion object {
            val NotModified = TileResponse(ByteArray(0), isEmpty = false, etag = null, isNotModified = true)
        }
    }

    private companion object {
        const val PARALLEL_REQUESTS = 4
        const val MAX_ATTEMPTS = 3
        val RETRY_DELAY = 2.seconds
    }
}
