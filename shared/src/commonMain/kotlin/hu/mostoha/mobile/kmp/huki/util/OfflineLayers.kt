package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineRasterLayer

/**
 * Zoomed further out, a hike's corridor is a few pixels wide: no need to store those tiles.
 */
const val OFFLINE_MIN_ZOOM = 8

/**
 * Raster downloads stop here: each zoom level holds 4× the tiles of the one below. Deeper zooms draw the stored tiles
 * enlarged.
 */
const val OFFLINE_RASTER_MAX_ZOOM = 17

/**
 * Stored sources cover only the downloaded areas: a missing tile would draw its stored parent enlarged over the sharp
 * network tile.
 */
const val OFFLINE_MAX_OVERSCALE_FACTOR_FOR_PARENT_TILES = 0L

/**
 * The deepest zoom of a raster layer's stored tiles: its stored source's max zoom, so Mapbox enlarges them beyond.
 */
fun offlineRasterMaxZoom(maxZoom: Long): Long = minOf(maxZoom, OFFLINE_RASTER_MAX_ZOOM.toLong())

/**
 * Average bytes of a raster tile of [layerKey], zoom 8–17 of a corridor: the Pilis tile probe (2026-12-16).
 */
fun averageRasterTileBytes(layerKey: String): Long = AVERAGE_RASTER_TILE_BYTES[layerKey] ?: DEFAULT_RASTER_TILE_BYTES

private val AVERAGE_RASTER_TILE_BYTES = mapOf(
    "freemap-hiking" to 4_700L,
    "waymarked-cycling" to 250L,
    "tuhu" to 20_700L,
    "opentopo" to 14_000L,
)

private const val DEFAULT_RASTER_TILE_BYTES = 20_000L

/**
 * Every raster layer whose offline policy allows a download.
 */
fun downloadableRasterLayers(): List<OfflineRasterLayer> {
    val overlays = OverlayLayer.entries
        .filter { it.offlinePolicy.isDownloadable }
        .mapNotNull { it.toOfflineRasterLayer() }
    val baseMaps = BaseLayer.entries
        .mapNotNull { it.rasterBaseMap }
        .filter { it.offlinePolicy.isDownloadable }
        .map { it.toOfflineRasterLayer() }
    return (overlays + baseMaps).distinctBy { it.layerKey }
}
