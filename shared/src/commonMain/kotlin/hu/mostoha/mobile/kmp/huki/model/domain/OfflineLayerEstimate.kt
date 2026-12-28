package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * What downloading a layer would add: tiles or Mapbox tile packs not stored yet, and their estimated size.
 */
data class OfflineLayerEstimate(
    val count: Long,
    val unit: OfflineCountUnit,
    val sizeBytes: Long,
)

enum class OfflineCountUnit {
    TILES,

    /**
     * Mapbox counts its downloads in tile packs, each a bundle of many tiles.
     */
    PACKS,
}
