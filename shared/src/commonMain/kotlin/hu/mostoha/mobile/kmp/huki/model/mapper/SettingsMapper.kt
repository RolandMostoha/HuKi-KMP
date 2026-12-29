package hu.mostoha.mobile.kmp.huki.model.mapper

import androidx.datastore.preferences.core.Preferences
import hu.mostoha.mobile.kmp.huki.datastore.SettingsPreferenceKeys
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.HikingLayerSettings
import hu.mostoha.mobile.kmp.huki.model.domain.MapLabelScale
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.model.domain.UserPreferences

fun Preferences.toUserPreferences(): UserPreferences {
    val mapLabelScale = MapLabelScale(
        followSystem = this[SettingsPreferenceKeys.MAP_LABEL_SCALE_FOLLOW_SYSTEM]
            ?: UserPreferences.DEFAULTS.mapLabelScale.followSystem,
        factor = this[SettingsPreferenceKeys.MAP_LABEL_SCALE_FACTOR]?.let(MapLabelScale::coerceFactor)
            ?: UserPreferences.DEFAULTS.mapLabelScale.factor,
    )
    return UserPreferences(
        mapZoomControlsVisible = this[SettingsPreferenceKeys.MAP_ZOOM_CONTROLS_VISIBLE]
            ?: UserPreferences.DEFAULTS.mapZoomControlsVisible,
        mapRotationEnabled = this[SettingsPreferenceKeys.MAP_ROTATION_ENABLED]
            ?: UserPreferences.DEFAULTS.mapRotationEnabled,
        themeMode = this[SettingsPreferenceKeys.THEME_MODE].toThemeMode(),
        baseLayer = this[SettingsPreferenceKeys.BASE_LAYER].toBaseLayer(),
        mapLabelScale = mapLabelScale,
        mapTileScale = this[SettingsPreferenceKeys.MAP_TILE_SCALE].toMapTileScale(mapLabelScale),
        hikingLayerSettings = HikingLayerSettings(
            lineWidthFactor = this[SettingsPreferenceKeys.HIKING_LINE_WIDTH_FACTOR]
                ?.let(HikingLayerSettings::coerceFactor)
                ?: UserPreferences.DEFAULTS.hikingLayerSettings.lineWidthFactor,
            signScaleFactor = this[SettingsPreferenceKeys.HIKING_SIGN_SCALE_FACTOR]
                ?.let(HikingLayerSettings::coerceFactor)
                ?: UserPreferences.DEFAULTS.hikingLayerSettings.signScaleFactor,
            colorByJel = this[SettingsPreferenceKeys.HIKING_COLOR_BY_JEL]
                ?: UserPreferences.DEFAULTS.hikingLayerSettings.colorByJel,
            showMtbRoutes = this[SettingsPreferenceKeys.HIKING_SHOW_MTB_ROUTES]
                ?: UserPreferences.DEFAULTS.hikingLayerSettings.showMtbRoutes,
        ),
        gpxDistancesVisible = this[SettingsPreferenceKeys.GPX_DISTANCES_VISIBLE]
            ?: UserPreferences.DEFAULTS.gpxDistancesVisible,
        gpxSlopeColorsVisible = this[SettingsPreferenceKeys.GPX_SLOPE_COLORS_VISIBLE]
            ?: UserPreferences.DEFAULTS.gpxSlopeColorsVisible,
        showOnLockScreen = this[SettingsPreferenceKeys.SHOW_ON_LOCK_SCREEN]
            ?: UserPreferences.DEFAULTS.showOnLockScreen,
    )
}

fun String?.toThemeMode(): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == this } ?: UserPreferences.DEFAULTS.themeMode

fun String?.toBaseLayer(): BaseLayer =
    BaseLayer.entries.firstOrNull { it.name == this } ?: UserPreferences.DEFAULTS.baseLayer

/**
 * Without a saved tile scale, a custom label scale that doubled the raster tiles before keeps them large.
 */
fun String?.toMapTileScale(mapLabelScale: MapLabelScale): MapTileScale =
    MapTileScale.entries.firstOrNull { it.name == this }
        ?: if (!mapLabelScale.followSystem && mapLabelScale.factor >= MapTileScale.LEGACY_LARGE_LABEL_SCALE_FACTOR) {
            MapTileScale.LARGE
        } else {
            UserPreferences.DEFAULTS.mapTileScale
        }
