package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * A raster tile kept for offline use, identified by its layer variant and tile.
 */
data class StoredTile(
    val layerKey: String,
    val tile: MapTile,
    /**
     * Transparent: kept as a record only, there is no file to draw.
     */
    val isEmpty: Boolean,
)
