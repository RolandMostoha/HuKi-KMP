package hu.mostoha.mobile.kmp.huki.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

internal object SettingsPreferenceKeys {
    val MAP_ZOOM_CONTROLS_VISIBLE = booleanPreferencesKey("map_zoom_controls_visible")
    val MAP_ROTATION_ENABLED = booleanPreferencesKey("map_rotation_enabled")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val BASE_LAYER = stringPreferencesKey("base_layer")
    val MAP_LABEL_SCALE_FOLLOW_SYSTEM = booleanPreferencesKey("map_label_scale_follow_system")
    val MAP_LABEL_SCALE_FACTOR = floatPreferencesKey("map_label_scale_factor")
    val MAP_TILE_SCALE = stringPreferencesKey("map_tile_scale")
    val HIKING_LINE_WIDTH_FACTOR = floatPreferencesKey("hiking_line_width_factor")
    val HIKING_SIGN_SCALE_FACTOR = floatPreferencesKey("hiking_sign_scale_factor")
    val HIKING_COLOR_BY_JEL = booleanPreferencesKey("hiking_color_by_jel")
    val HIKING_SHOW_MTB_ROUTES = booleanPreferencesKey("hiking_show_mtb_routes")
    val GPX_DISTANCES_VISIBLE = booleanPreferencesKey("gpx_distances_visible")
    val GPX_SLOPE_COLORS_VISIBLE = booleanPreferencesKey("gpx_slope_colors_visible")
    val SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
    val WHATS_NEW_LAST_SEEN_VERSION = stringPreferencesKey("whats_new_last_seen_version")
}
