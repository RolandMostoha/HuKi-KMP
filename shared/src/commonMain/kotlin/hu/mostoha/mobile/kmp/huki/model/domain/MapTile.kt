package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * A slippy-map tile: zoom, column and row in the Web Mercator grid.
 */
data class MapTile(
    val z: Int,
    val x: Int,
    val y: Int,
) {
    /**
     * The tile containing this one [levels] zoom levels lower.
     */
    fun parent(levels: Int = 1): MapTile = MapTile(z = z - levels, x = x shr levels, y = y shr levels)
}
