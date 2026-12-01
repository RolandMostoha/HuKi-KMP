package hu.mostoha.mobile.kmp.huki.model.mapper

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import hu.mostoha.mobile.kmp.huki.datastore.SettingsPreferenceKeys
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.MapLabelScale
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.model.domain.UserPreferences
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SettingsMapperTest {

    @Test
    fun `Given empty preferences - When toUserPreferences - Then default preferences are returned`() {
        val preferences = emptyPreferences()

        val actual = preferences.toUserPreferences()

        actual shouldBe UserPreferences.DEFAULTS
    }

    @Test
    fun `Given stored map zoom controls flag - When toUserPreferences - Then the flag is returned`() {
        val preferences = preferencesOf(SettingsPreferenceKeys.MAP_ZOOM_CONTROLS_VISIBLE to true)

        val actual = preferences.toUserPreferences()

        actual.mapZoomControlsVisible shouldBe true
    }

    @Test
    fun `Given stored map rotation flag - When toUserPreferences - Then the flag is returned`() {
        val preferences = preferencesOf(SettingsPreferenceKeys.MAP_ROTATION_ENABLED to false)

        val actual = preferences.toUserPreferences()

        actual.mapRotationEnabled shouldBe false
    }

    @Test
    fun `Given stored GPX distances flag - When toUserPreferences - Then the flag is returned`() {
        val preferences = preferencesOf(SettingsPreferenceKeys.GPX_DISTANCES_VISIBLE to false)

        val actual = preferences.toUserPreferences()

        actual.gpxDistancesVisible shouldBe false
    }

    @Test
    fun `Given stored GPX slope colors flag - When toUserPreferences - Then the flag is returned`() {
        val preferences = preferencesOf(SettingsPreferenceKeys.GPX_SLOPE_COLORS_VISIBLE to false)

        val actual = preferences.toUserPreferences()

        actual.gpxSlopeColorsVisible shouldBe false
    }

    @Test
    fun `Given stored show on lock screen flag - When toUserPreferences - Then the flag is returned`() {
        val preferences = preferencesOf(SettingsPreferenceKeys.SHOW_ON_LOCK_SCREEN to false)

        val actual = preferences.toUserPreferences()

        actual.showOnLockScreen shouldBe false
    }

    @Test
    fun `Given stored theme mode - When toUserPreferences - Then the theme mode is returned`() {
        testCases().forEach { testCase ->
            val preferences = if (testCase.input != null) {
                preferencesOf(SettingsPreferenceKeys.THEME_MODE to testCase.input)
            } else {
                emptyPreferences()
            }

            val actual = preferences.toUserPreferences()

            actual.themeMode shouldBe testCase.expected
        }
    }

    @Test
    fun `Given stored base layer - When toUserPreferences - Then the base layer is returned`() {
        baseLayerTestCases().forEach { testCase ->
            val preferences = if (testCase.input != null) {
                preferencesOf(SettingsPreferenceKeys.BASE_LAYER to testCase.input)
            } else {
                emptyPreferences()
            }

            val actual = preferences.toUserPreferences()

            actual.baseLayer shouldBe testCase.expected
        }
    }

    @Test
    fun `Given stored map label scale - When toUserPreferences - Then the clamped scale is returned`() {
        mapLabelScaleTestCases().forEach { testCase ->
            val preferences = preferencesOf(
                SettingsPreferenceKeys.MAP_LABEL_SCALE_FOLLOW_SYSTEM to false,
                SettingsPreferenceKeys.MAP_LABEL_SCALE_FACTOR to testCase.input,
            )

            val actual = preferences.toUserPreferences()

            actual.mapLabelScale shouldBe MapLabelScale(followSystem = false, factor = testCase.expected)
        }
    }

    @Test
    fun `Given stored tile scale or legacy label scale - When toUserPreferences - Then the tile scale is returned`() {
        mapTileScaleTestCases().forEach { testCase ->
            val actual = testCase.preferences.toUserPreferences()

            actual.mapTileScale shouldBe testCase.expected
        }
    }

    companion object {
        fun mapTileScaleTestCases() =
            listOf(
                MapTileScaleTestCase(
                    preferences = preferencesOf(SettingsPreferenceKeys.MAP_TILE_SCALE to "LARGE"),
                    expected = MapTileScale.LARGE,
                ),
                MapTileScaleTestCase(
                    preferences = preferencesOf(
                        SettingsPreferenceKeys.MAP_TILE_SCALE to "NORMAL",
                        SettingsPreferenceKeys.MAP_LABEL_SCALE_FOLLOW_SYSTEM to false,
                        SettingsPreferenceKeys.MAP_LABEL_SCALE_FACTOR to 1.8f,
                    ),
                    expected = MapTileScale.NORMAL,
                ),
                MapTileScaleTestCase(
                    preferences = preferencesOf(
                        SettingsPreferenceKeys.MAP_LABEL_SCALE_FOLLOW_SYSTEM to false,
                        SettingsPreferenceKeys.MAP_LABEL_SCALE_FACTOR to 1.5f,
                    ),
                    expected = MapTileScale.LARGE,
                ),
                MapTileScaleTestCase(
                    preferences = preferencesOf(
                        SettingsPreferenceKeys.MAP_LABEL_SCALE_FOLLOW_SYSTEM to false,
                        SettingsPreferenceKeys.MAP_LABEL_SCALE_FACTOR to 1.4f,
                    ),
                    expected = MapTileScale.NORMAL,
                ),
                MapTileScaleTestCase(
                    preferences = preferencesOf(SettingsPreferenceKeys.MAP_TILE_SCALE to "HUGE"),
                    expected = MapTileScale.NORMAL,
                ),
                MapTileScaleTestCase(preferences = emptyPreferences(), expected = MapTileScale.NORMAL),
            )

        fun mapLabelScaleTestCases() =
            listOf(
                MapLabelScaleTestCase(input = 0.85f, expected = 1.0f),
                MapLabelScaleTestCase(input = 1.0f, expected = 1.0f),
                MapLabelScaleTestCase(input = 1.3f, expected = 1.3f),
                MapLabelScaleTestCase(input = 1.34f, expected = 1.3f),
                MapLabelScaleTestCase(input = 1.36f, expected = 1.4f),
                MapLabelScaleTestCase(input = 2.0f, expected = 2.0f),
                MapLabelScaleTestCase(input = 2.5f, expected = 2.0f),
            )

        fun baseLayerTestCases() =
            listOf(
                BaseLayerTestCase(input = "OUTDOORS", expected = BaseLayer.OUTDOORS),
                BaseLayerTestCase(input = "CITY", expected = BaseLayer.CITY),
                BaseLayerTestCase(input = "SATELLITE", expected = BaseLayer.SATELLITE),
                BaseLayerTestCase(input = "TUHU", expected = BaseLayer.TUHU),
                BaseLayerTestCase(input = "MAPNIK", expected = BaseLayer.MAPNIK),
                BaseLayerTestCase(input = "OPEN_TOPO", expected = BaseLayer.OPEN_TOPO),
                BaseLayerTestCase(input = "satellite", expected = BaseLayer.OUTDOORS),
                BaseLayerTestCase(input = "REMOVED_LAYER", expected = BaseLayer.OUTDOORS),
                BaseLayerTestCase(input = "", expected = BaseLayer.OUTDOORS),
                BaseLayerTestCase(input = null, expected = BaseLayer.OUTDOORS),
            )

        fun testCases() =
            listOf(
                TestCase(input = "SYSTEM", expected = ThemeMode.SYSTEM),
                TestCase(input = "LIGHT", expected = ThemeMode.LIGHT),
                TestCase(input = "DARK", expected = ThemeMode.DARK),
                TestCase(input = "light", expected = ThemeMode.SYSTEM),
                TestCase(input = "REMOVED_MODE", expected = ThemeMode.SYSTEM),
                TestCase(input = "", expected = ThemeMode.SYSTEM),
                TestCase(input = null, expected = ThemeMode.SYSTEM),
            )
    }

    data class TestCase(
        val input: String?,
        val expected: ThemeMode,
    )

    data class BaseLayerTestCase(
        val input: String?,
        val expected: BaseLayer,
    )

    data class MapLabelScaleTestCase(
        val input: Float,
        val expected: Float,
    )

    data class MapTileScaleTestCase(
        val preferences: Preferences,
        val expected: MapTileScale,
    )
}
