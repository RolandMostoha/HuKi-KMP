package hu.mostoha.mobile.kmp.huki.util

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.WhatsNewContent
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer

object TileUserAgentPolicy {
    private const val USER_AGENT = "user-agent"

    /**
     * Community tile servers (OSM, Freemap, OpenTopoMap) ask apps to identify themselves with a contact URL.
     */
    val userAgent by lazy { userAgent(product = "HuKi") }

    val offlineUserAgent by lazy { userAgent(product = "HuKi-O") }

    private fun userAgent(product: String) =
        "$product/${WhatsNewContent.currentVersion} ($platformName; +https://huki.hu)"

    private val urlPrefixes: List<String> by lazy {
        val overlayTiles = OverlayLayer.entries.flatMap { it.raster?.tiles.orEmpty() }
        val baseMapTiles = BaseLayer.entries.flatMap { it.rasterBaseMap?.tiles.orEmpty() }
        (overlayTiles + baseMapTiles).map { it.substringBefore("{") }
    }

    /**
     * Returns [headers] with HuKi's `User-Agent` for third-party tile requests, or null if unchanged. Mapbox fails a
     * request with duplicate headers, so any casing is replaced.
     * Never throws: it runs on every Mapbox request, and a Kotlin exception crashes iOS.
     */
    fun headersWithUserAgent(url: String, headers: Map<String, String>): Map<String, String>? =
        runCatching { userAgentHeaders(url, headers) }
            .onFailure { Logger.e(it) { "Map: Failed to apply tile User-Agent header." } }
            .getOrNull()

    private fun userAgentHeaders(url: String, headers: Map<String, String>): Map<String, String>? {
        if (urlPrefixes.none { url.startsWith(it) }) return null
        return headers.filterKeys { !it.equals(USER_AGENT, ignoreCase = true) } + (USER_AGENT to userAgent)
    }
}
