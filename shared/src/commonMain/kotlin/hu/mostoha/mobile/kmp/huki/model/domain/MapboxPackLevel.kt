package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * One zoom at which Mapbox bundles a layer's tiles into packs. Every map tile of [zoom] has [packsPerTile] packs, one
 * for each of the layer's tilesets with data there, [averagePackBytes] on average on disk.
 */
data class MapboxPackLevel(
    val zoom: Int,
    val packsPerTile: Long,
    val averagePackBytes: Long,
)
