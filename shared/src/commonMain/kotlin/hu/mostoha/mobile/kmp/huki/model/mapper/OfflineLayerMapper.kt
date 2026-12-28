package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterBaseMap
import hu.mostoha.mobile.kmp.huki.util.offlineRasterMaxZoom

/**
 * Null for a vector overlay. Every tile scale draws the same tiles, so a download serves all of them.
 */
fun OverlayLayer.toOfflineRasterLayer(): OfflineRasterLayer? {
    val raster = raster ?: return null
    return OfflineRasterLayer(
        layerKey = layerId,
        tiles = raster.tiles,
        minZoom = raster.minZoom.toInt(),
        maxZoom = offlineRasterMaxZoom(raster.maxZoom).toInt(),
    )
}

fun RasterBaseMap.toOfflineRasterLayer(): OfflineRasterLayer =
    OfflineRasterLayer(
        layerKey = id,
        tiles = tiles,
        minZoom = minZoom.toInt(),
        maxZoom = offlineRasterMaxZoom(maxZoom).toInt(),
    )

/**
 * Null when the overlay can't be downloaded.
 */
fun OverlayLayer.toOfflineLayer(): OfflineLayer? {
    if (!offlinePolicy.isDownloadable) return null
    if (offlineStyleUri != null) return OfflineLayer.MapboxTileset(this)
    return toOfflineRasterLayer()?.let { OfflineLayer.Raster(it) }
}
