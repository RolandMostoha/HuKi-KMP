package hu.mostoha.mobile.kmp.huki.util

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Duration.Companion.seconds

/**
 * The map interceptor's answer for a tile drawn by the offline `file://` source: a transparent 256 px PNG, so the
 * network source doesn't draw the same tile again.
 */
object EmptyTileResponse {
    @OptIn(ExperimentalEncodingApi::class)
    val pngBytes: ByteArray = Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAQAAAAEACAQAAAD2e2DtAAAAlUlEQVR42u3BAQ0AAADCoPdP7ewBFAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA3AR4AAY/4QuAAAAAASUVORK5CYII=",
    )

    /**
     * Mapbox keeps the cached tile's older server validators when a response has none, and the server then confirms
     * the placeholder as its own tile with a 304. Own validators make that revalidation fetch the real tile.
     */
    const val ETAG = "\"huki-offline-empty\""

    private const val LAST_MODIFIED = "Thu, 01 Jan 1970 00:00:00 GMT"
    private const val IF_NONE_MATCH = "if-none-match"
    private const val IF_MODIFIED_SINCE = "if-modified-since"

    /**
     * Short-lived, so a deleted download shows the network tiles again soon. Mapbox keeps answering from its cache
     * while offline.
     */
    val headers: Map<String, String> = mapOf(
        "content-type" to "image/png",
        "cache-control" to "max-age=${30.seconds.inWholeSeconds}",
        "etag" to ETAG,
        "last-modified" to LAST_MODIFIED,
    )

    const val CODE = 200

    /**
     * Returns [headers] without the conditional headers of a cached placeholder's revalidation, or null if unchanged,
     * so the server sends the real tile even if it ignored the placeholder's validators.
     */
    fun headersWithoutPlaceholderValidators(headers: Map<String, String>): Map<String, String>? {
        val isPlaceholder = headers.any { (key, value) ->
            key.equals(IF_NONE_MATCH, ignoreCase = true) && value == ETAG
        }
        if (!isPlaceholder) return null
        return headers.filterKeys {
            !it.equals(IF_NONE_MATCH, ignoreCase = true) && !it.equals(IF_MODIFIED_SINCE, ignoreCase = true)
        }
    }
}
