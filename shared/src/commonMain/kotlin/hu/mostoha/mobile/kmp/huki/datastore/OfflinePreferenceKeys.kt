package hu.mostoha.mobile.kmp.huki.datastore

import androidx.datastore.preferences.core.stringSetPreferencesKey

internal object OfflinePreferenceKeys {
    val OFFERED_UNFINISHED_AREA_IDS = stringSetPreferencesKey("offline_offered_unfinished_area_ids")
}
