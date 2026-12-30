package hu.mostoha.mobile.kmp.huki.model.domain

import hu.mostoha.mobile.kmp.huki.util.HikingOfflineStyle
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

enum class OverlayLayer(
    val layerId: String,
    val provider: String,
    /**
     * Tiles of a raster overlay, `null` for one drawn from a vector tileset.
     */
    val raster: RasterOverlay? = null,
    /**
     * The style whose style pack and tiles make a vector overlay available offline, `null` for a raster one.
     */
    val offlineStyleUri: String? = null,
) {
    TURISTAUTAK(
        layerId = "turistautak",
        provider = "HuKi-Tiles",
        offlineStyleUri = HikingOfflineStyle.URL,
    ),
    FREEMAP_HIKING(
        layerId = "freemap-hiking",
        provider = "freemap.sk",
        raster = RasterOverlay(
            // 512 px tiles drawn at double scale, so trails stay the same size but sharp on high-density screens. The
            // server's 4x tiles look barely sharper and take twice the graphics memory
            tiles = listOf("https://outdoor.tiles.freemap.sk/o/hiking/{z}/{x}/{y}@2x"),
            tileSize = 256,
            // Empty tiles below zoom 9
            minZoom = 9,
            // From zoom 19 the server needs a Freemap premium token
            maxZoom = 18,
            cacheMaxAge = 14.days,
            attribution = "<a href=\"https://www.freemap.sk/\">© Freemap Slovakia</a> " +
                "<a href=\"https://www.openstreetmap.org/copyright\">© OpenStreetMap</a>",
        ),
    ),
    WAYMARKED_CYCLING(
        layerId = "waymarked-cycling",
        provider = "Waymarked Trails",
        raster = RasterOverlay(
            tiles = listOf("https://tile.waymarkedtrails.org/cycling/{z}/{x}/{y}.png"),
            tileSize = 256,
            minZoom = 5,
            maxZoom = 18,
            cacheMaxAge = null,
            attribution = "<a href=\"https://waymarkedtrails.org/\">© Waymarked Trails (CC BY-SA 3.0)</a> " +
                "<a href=\"https://www.openstreetmap.org/copyright\">© OpenStreetMap</a>",
        ),
    ),
    ;

    val offlinePolicy: OfflinePolicy
        get() = raster?.offlinePolicy ?: OfflinePolicy.MAPBOX_TILESTORE

    /**
     * A source's tile size can't change, so every scale of a raster overlay gets its own source and layer.
     */
    fun sourceId(tileScale: MapTileScale): String =
        if (raster == null || tileScale == MapTileScale.NORMAL) {
            layerId
        } else {
            "$layerId-${raster.scaledTileSize(tileScale)}"
        }
}

data class RasterOverlay(
    val tiles: List<String>,
    val tileSize: Long,
    val minZoom: Long,
    val maxZoom: Long,
    /**
     * 0 requests only tiles of the current zoom level, no lower-zoom tiles loaded ahead as a quick preview.
     */
    val prefetchZoomDelta: Long = 0,
    /**
     * Limits how much an already loaded lower-zoom tile can be scaled up to fill in for a loading tile.
     */
    val maxOverscaleFactorForParentTiles: Long = 1,
    /**
     * Added when the tile server sends no cache headers, `null` keeps the server's own.
     */
    val cacheMaxAge: Duration?,
    /**
     * Listed in the Mapbox attribution dialog, which opens HTML links.
     */
    val attribution: String? = null,
    val offlinePolicy: OfflinePolicy = OfflinePolicy.ALLOWED,
) {
    fun scaledTileSize(tileScale: MapTileScale): Long = tileSize * tileScale.factor
}
