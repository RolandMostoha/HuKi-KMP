package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * A raster layer URL variant downloaded tile by tile. Layers sharing tile URLs share [layerKey], so their tiles are
 * stored once.
 */
data class OfflineRasterLayer(
    val layerKey: String,
    val tiles: List<String>,
    val minZoom: Int,
    val maxZoom: Int,
)
