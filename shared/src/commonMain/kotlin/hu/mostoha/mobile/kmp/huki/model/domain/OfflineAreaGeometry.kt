package hu.mostoha.mobile.kmp.huki.model.domain

import org.maplibre.spatialk.units.Length

/**
 * The ground an offline area covers.
 */
sealed interface OfflineAreaGeometry {
    /**
     * Every point within [radius] of [path], e.g. a GPX track.
     */
    data class Corridor(
        val path: List<Location>,
        val radius: Length,
    ) : OfflineAreaGeometry {
        override fun toString(): String = "Corridor(path=${path.size}, radius=$radius)"
    }

    /**
     * A hand-drawn area.
     */
    data class Rectangle(val bounds: OfflineAreaBounds) : OfflineAreaGeometry
}

data class OfflineAreaBounds(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
) {
    val center: Location
        get() = Location(latitude = (south + north) / 2, longitude = (west + east) / 2)
}
