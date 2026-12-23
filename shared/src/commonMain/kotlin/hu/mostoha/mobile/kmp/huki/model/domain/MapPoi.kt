package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * A point of interest label of the base map style, read from its vector tiles.
 */
data class MapPoi(
    val name: String,
    val location: Location,
    val maki: String? = null,
    val poiClass: String? = null,
    val elevation: Int? = null,
)
