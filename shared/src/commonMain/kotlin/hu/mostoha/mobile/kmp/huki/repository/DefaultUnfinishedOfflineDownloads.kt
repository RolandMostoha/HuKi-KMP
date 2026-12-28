package hu.mostoha.mobile.kmp.huki.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.datastore.OfflinePreferenceKeys
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.util.gpxOfflineSourceReference
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import okio.IOException

class DefaultUnfinishedOfflineDownloads(
    private val downloadManager: OfflineDownloadManager,
    private val gpxRepository: GpxRepository,
    private val dataStore: DataStore<Preferences>,
) : UnfinishedOfflineDownloads {

    override suspend fun takeUnoffered(): List<OfflineArea> {
        val areas = downloadManager.areas.first()
        val inSession = downloadManager.progress.value.keys
        val offered = offeredAreaIds()
        val unfinished = areas.filter {
            it.status != OfflineAreaStatus.COMPLETE && it.id !in inSession && it.id !in offered
        }
        if (unfinished.isNotEmpty()) {
            // Deleted areas drop out, so the set never outgrows the areas
            val kept = offered intersect areas.map { it.id }.toSet()
            try {
                dataStore.edit { it[OfflinePreferenceKeys.OFFERED_UNFINISHED_AREA_IDS] = kept + unfinished.ids() }
            } catch (exception: IOException) {
                Logger.e(exception) { "Offline: failed to save the offered unfinished areas." }
            }
        }
        return unfinished
    }

    override suspend fun showPaused(areaIds: List<String>): List<OfflineArea> {
        val areas = downloadManager.areas.first().filter { it.id in areaIds }
        areas.forEach { downloadManager.showPaused(it.id) }
        return areas
    }

    override suspend fun gpxFileUri(area: OfflineArea): String? =
        if (area.kind == OfflineAreaKind.GPX) gpxFileUris()[area.sourceReference] else null

    private suspend fun offeredAreaIds(): Set<String> =
        dataStore.data
            .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
            .first()[OfflinePreferenceKeys.OFFERED_UNFINISHED_AREA_IDS]
            .orEmpty()

    private suspend fun gpxFileUris(): Map<String, String> =
        gpxRepository.getGpxFiles().associate { gpxOfflineSourceReference(it.fileUri) to it.fileUri }
}

private fun List<OfflineArea>.ids(): Set<String> = map { it.id }.toSet()
