package hu.mostoha.mobile.kmp.huki.debug

import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Debug only: what each tile server answered during an [OfflineTileProbe] run.
 */
class TileProbeRecorder {
    private val mutex = Mutex()
    private val samples = mutableListOf<TileProbeSample>()
    private var isRecording = false

    private val urlPatterns: List<Pair<String, Regex>> by lazy {
        downloadableRasterLayers().flatMap { layer -> layer.tiles.map { layer.layerKey to it.toTileRegex() } }
    }

    suspend fun start() =
        mutex.withLock {
            samples.clear()
            isRecording = true
        }

    suspend fun stop(): List<TileProbeSample> =
        mutex.withLock {
            isRecording = false
            samples.toList()
        }

    suspend fun record(response: HttpResponse) {
        if (!isRecording) return
        val url = response.request.url.toString()
        val (layerKey, zoom) = urlPatterns.firstNotNullOfOrNull { (layerKey, regex) ->
            regex.matchEntire(url)?.let { layerKey to it.groupValues[1].toInt() }
        } ?: return
        val sample = TileProbeSample(
            layerKey = layerKey,
            zoom = zoom,
            status = response.status.value,
            contentLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull(),
            latencyMillis = response.responseTime.timestamp - response.requestTime.timestamp,
            notableHeaders = response.headers.entries()
                .filter { (name, _) -> NOTABLE_HEADER_PREFIXES.any { name.lowercase().startsWith(it) } }
                .map { (name, values) -> "${name.lowercase()}: ${values.joinToString()}" },
        )
        mutex.withLock { samples += sample }
    }

    private fun String.toTileRegex(): Regex =
        Regex(
            split("{z}", "{x}", "{y}").joinToString(separator = "(\\d+)") { Regex.escape(it) },
        )

    private companion object {
        val NOTABLE_HEADER_PREFIXES = listOf("retry-after", "x-ratelimit", "ratelimit", "cache-control", "server")
    }
}

data class TileProbeSample(
    val layerKey: String,
    val zoom: Int,
    val status: Int,
    val contentLength: Long?,
    val latencyMillis: Long,
    val notableHeaders: List<String>,
)

/**
 * Installed on the tile download client in debug builds; records only while a probe runs.
 */
fun tileProbePlugin(recorder: TileProbeRecorder) =
    createClientPlugin("TileProbe") {
        onResponse { response -> recorder.record(response) }
    }
