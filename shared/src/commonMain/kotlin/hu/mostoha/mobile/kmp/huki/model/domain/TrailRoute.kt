package hu.mostoha.mobile.kmp.huki.model.domain

import org.maplibre.spatialk.units.Length

/**
 * A marked route on a tapped hiking layer line.
 */
data class TrailRoute(
    val id: Long,
    val jel: String?,
    val jelSymbol: JelSymbol?,
    val name: String,
    /**
     * Null when the route continues abroad: the tiles only sum its Hungarian ways.
     */
    val length: Length?,
    val continuesAbroad: Boolean,
)
