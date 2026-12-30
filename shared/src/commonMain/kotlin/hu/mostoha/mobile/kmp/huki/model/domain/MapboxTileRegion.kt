package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * [polygons] are closed outer rings, together the region's MultiPolygon. Without them, the stored region keeps its
 * geometry. With [acceptsExpired], stored packs are kept even when expired: only a refresh updates them.
 */
data class MapboxTileRegionRequest(
    val regionId: String,
    val styleUris: List<String>,
    val polygons: List<List<Location>>?,
    val minZoom: Int,
    val maxZoom: Int,
    val acceptsExpired: Boolean = true,
)

data class MapboxTileRegionProgress(
    val completedResourceCount: Long,
    val requiredResourceCount: Long,
    val completedResourceSize: Long,
)

/**
 * A stored region. [requiredResourceCount] approximates the tile packs it uses, Mapbox doesn't count them.
 */
data class MapboxTileRegion(
    val id: String,
    val completedResourceCount: Long,
    val requiredResourceCount: Long,
    val completedResourceSize: Long,
)

data class MapboxOfflineError(
    val type: MapboxOfflineErrorType,
    val message: String,
)

enum class MapboxOfflineErrorType {
    CANCELED,

    /**
     * The 750 tile packs per device are used up.
     */
    TILE_COUNT_EXCEEDED,
    DISK_FULL,
    OTHER,
}
