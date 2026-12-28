package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * The size limits of offline downloads, in one place to revise them. The sheets show the values they read here.
 */
object OfflineLimits {
    /**
     * The smallest hand-drawn area.
     */
    const val MIN_AREA_SQUARE_KILOMETERS = 1.0

    /**
     * The largest area of Mapbox layers, drawn or around a track: ~110 of the device's 750 tile packs with Outdoors and
     * hiking trails.
     */
    const val MAX_AREA_SQUARE_KILOMETERS = 1_000.0

    /**
     * The largest area with a raster layer, about 100 km of GPX track. Keep its tiles under
     * [MAX_RASTER_TILES_PER_LAYER]: up to 11,100 per layer at 300.
     */
    const val MAX_RASTER_AREA_SQUARE_KILOMETERS = 300.0

    /**
     * Tiles one raster layer may request in one download at zoom 8–17. Protects the volunteer-run tile servers if an
     * area within the limits above still needs more.
     */
    const val MAX_RASTER_TILES_PER_LAYER = 11_500L

    /**
     * Kept free on the device after a download: sizes are averages, 1,000 km² around Budapest takes ~60 MB more.
     */
    const val STORAGE_RESERVE_BYTES = 100_000_000L
}
