package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * Size of the raster tile layers. Mapbox picks a whole zoom level from the tile size, so only powers of two work:
 * [LARGE] loads one zoom level lower at double size.
 */
enum class MapTileScale(val factor: Int) {
    NORMAL(1),
    LARGE(2),
    ;

    companion object {
        /**
         * Raster tiles followed the label scale before, doubling from this factor.
         */
        const val LEGACY_LARGE_LABEL_SCALE_FACTOR = 1.5f
    }
}
