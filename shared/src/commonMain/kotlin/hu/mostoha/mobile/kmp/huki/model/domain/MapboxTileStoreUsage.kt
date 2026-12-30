package hu.mostoha.mobile.kmp.huki.model.domain

data class MapboxTileStoreUsage(
    val bytes: Long,
    val tilePacks: Long,
)

/**
 * A downloaded tile pack: its [tile] is the pack's own zoom and position, the tiles below it are in the pack.
 */
data class MapboxStoredPack(
    val tile: MapTile,
    val bytes: Long,
)
