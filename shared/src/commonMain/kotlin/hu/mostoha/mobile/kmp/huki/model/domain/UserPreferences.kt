package hu.mostoha.mobile.kmp.huki.model.domain

data class UserPreferences(
    val mapZoomControlsVisible: Boolean,
    val mapRotationEnabled: Boolean,
    val themeMode: ThemeMode,
    val baseLayer: BaseLayer,
    val mapLabelScale: MapLabelScale,
    val mapTileScale: MapTileScale,
    val gpxDistancesVisible: Boolean,
    val gpxSlopeColorsVisible: Boolean,
    val showOnLockScreen: Boolean,
) {
    companion object {
        val DEFAULTS = UserPreferences(
            mapZoomControlsVisible = false,
            mapRotationEnabled = true,
            themeMode = ThemeMode.SYSTEM,
            baseLayer = BaseLayer.OUTDOORS,
            mapLabelScale = MapLabelScale.DEFAULT,
            mapTileScale = MapTileScale.NORMAL,
            gpxDistancesVisible = true,
            gpxSlopeColorsVisible = true,
            showOnLockScreen = true,
        )
    }
}
