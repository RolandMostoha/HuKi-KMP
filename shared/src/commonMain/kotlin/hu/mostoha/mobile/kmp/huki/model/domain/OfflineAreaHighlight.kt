package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * The map highlight of the area an offline download covers: the rest of the map is dimmed.
 */
data class OfflineAreaHighlight(
    /**
     * Polygons dimming everything outside the area.
     */
    val maskGeoJson: String,
    /**
     * Line strings of the area's border.
     */
    val outlineGeoJson: String,
    /**
     * The border's vertices, to frame the camera.
     */
    val bounds: List<Location>,
    /**
     * Below the area's southern edge, centered on it: where its size label hangs.
     */
    val labelLocation: Location,
    val areaSquareKilometers: Double,
) {
    override fun toString(): String =
        "OfflineAreaHighlight(bounds=${bounds.size}, areaSquareKilometers=$areaSquareKilometers)"
}
