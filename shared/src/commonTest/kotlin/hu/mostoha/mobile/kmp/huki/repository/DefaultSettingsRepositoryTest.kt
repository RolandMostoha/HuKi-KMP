package hu.mostoha.mobile.kmp.huki.repository

import androidx.datastore.preferences.core.preferencesOf
import hu.mostoha.mobile.kmp.huki.datastore.SettingsPreferenceKeys
import hu.mostoha.mobile.kmp.huki.model.domain.MapLabelScale
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DefaultSettingsRepositoryTest {

    @Test
    fun `Given no saved tile scale - When label scale is enlarged - Then tile scale stays normal`() {
        runTest {
            val repository = DefaultSettingsRepository(FakeDataStore())

            repository.setMapLabelScale(MapLabelScale(followSystem = false, factor = 1.8f))

            repository.settings.first().mapTileScale shouldBe MapTileScale.NORMAL
        }
    }

    @Test
    fun `Given legacy large label scale - When label scale is reduced - Then tile scale stays large`() {
        runTest {
            val dataStore = FakeDataStore(
                preferencesOf(
                    SettingsPreferenceKeys.MAP_LABEL_SCALE_FOLLOW_SYSTEM to false,
                    SettingsPreferenceKeys.MAP_LABEL_SCALE_FACTOR to 1.6f,
                ),
            )
            val repository = DefaultSettingsRepository(dataStore)

            repository.setMapLabelScale(MapLabelScale(followSystem = false, factor = 1.0f))

            repository.settings.first().mapTileScale shouldBe MapTileScale.LARGE
        }
    }

    @Test
    fun `Given saved tile scale - When label scale changes - Then saved tile scale is kept`() {
        runTest {
            val repository = DefaultSettingsRepository(FakeDataStore())
            repository.setMapTileScale(MapTileScale.LARGE)

            repository.setMapLabelScale(MapLabelScale(followSystem = false, factor = 1.0f))

            repository.settings.first().mapTileScale shouldBe MapTileScale.LARGE
        }
    }
}
