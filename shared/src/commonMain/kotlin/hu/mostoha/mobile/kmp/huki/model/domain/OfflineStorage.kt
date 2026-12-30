package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * What the offline areas take on the device. A tile or tile pack shared by several areas counts in each of their
 * [areas], but once in [usedBytes]. The totals are null when Mapbox's tile store can't be read.
 */
data class OfflineStorage(
    val areas: Map<String, OfflineAreaUsage>,
    val usedBytes: Long?,
    val mapboxTilePacks: Long?,
) {
    companion object {
        const val MAPBOX_TILE_PACK_LIMIT = 750L
    }
}

data class OfflineAreaUsage(
    val sizeBytes: Long,
    val rasterTiles: Int,
    val mapboxTilePacks: Long,
)
