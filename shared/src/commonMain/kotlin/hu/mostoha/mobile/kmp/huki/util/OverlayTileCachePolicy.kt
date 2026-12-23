package hu.mostoha.mobile.kmp.huki.util

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import kotlin.time.Duration

object OverlayTileCachePolicy {
    private const val CACHE_CONTROL = "cache-control"
    private const val EXPIRES = "expires"
    private const val HTTP_OK = 200
    private const val HTTP_NOT_MODIFIED = 304
    private const val NO_STORE = "no-store"
    private val maxAgeDirectives = setOf("max-age", "s-maxage")

    private val urlPrefixes: List<Pair<String, Duration>> =
        OverlayLayer.entries.mapNotNull { it.raster }.flatMap { raster ->
            val cacheMaxAge = raster.cacheMaxAge ?: return@flatMap emptyList()
            raster.allTiles.map { it.substringBefore("{") to cacheMaxAge }
        }

    /**
     * Returns [headers] with a `Cache-Control: max-age` for overlay tile responses, or null if unchanged. A lifetime
     * the server sends wins, one without (e.g. `no-cache`) is replaced to skip a revalidation request per tile.
     * Never throws: it runs on every Mapbox response, and a Kotlin exception crashes iOS.
     */
    fun headersWithCacheControl(url: String, code: Int, headers: Map<String, String>): Map<String, String>? =
        runCatching { cacheHeaders(url, code, headers) }
            .onFailure { Logger.e(it) { "Map: Failed to apply overlay tile cache headers." } }
            .getOrNull()

    private fun cacheHeaders(url: String, code: Int, headers: Map<String, String>): Map<String, String>? {
        if (code != HTTP_OK && code != HTTP_NOT_MODIFIED) return null
        val cacheMaxAge = urlPrefixes.firstOrNull { (prefix, _) -> url.startsWith(prefix) }?.second ?: return null
        if (headers.any { (key, value) -> isServerLifetime(key, value) }) return null
        return headers.filterKeys { !it.equals(CACHE_CONTROL, ignoreCase = true) } +
            (CACHE_CONTROL to "max-age=${cacheMaxAge.inWholeSeconds}")
    }

    private fun isServerLifetime(key: String, value: String): Boolean =
        when {
            key.equals(EXPIRES, ignoreCase = true) -> true
            key.equals(CACHE_CONTROL, ignoreCase = true) -> value.split(",").any(::isLifetimeDirective)
            else -> false
        }

    private fun isLifetimeDirective(directive: String): Boolean {
        val name = directive.substringBefore("=").trim().lowercase()
        val seconds = directive.substringAfter("=", missingDelimiterValue = "").trim().toLongOrNull()
        return name == NO_STORE || (name in maxAgeDirectives && seconds != null && seconds > 0)
    }
}
