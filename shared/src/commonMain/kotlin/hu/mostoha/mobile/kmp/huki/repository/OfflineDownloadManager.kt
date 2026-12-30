package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Runs offline downloads for as long as the app process lives, independent of the screen that started them.
 */
interface OfflineDownloadManager {
    val areas: Flow<List<OfflineArea>>

    /**
     * The latest progress of every download started or shown paused in this process, by area id. A finished download
     * keeps its last progress; a cancelled one is removed.
     */
    val progress: StateFlow<Map<String, OfflineDownloadProgress>>

    /**
     * Creates the area and starts downloading it, returns its id.
     */
    suspend fun start(
        kind: OfflineAreaKind,
        sourceReference: String,
        name: String,
        layers: List<OfflineLayer>,
        geometry: OfflineAreaGeometry,
    ): String

    /**
     * Downloads what the area is still missing, a paused download continues as it was started. Does nothing while it
     * is running. [geometry] adds the tiles the first start may not have listed yet, e.g. when the app was killed
     * before; without it the area keeps the tiles of its first start.
     */
    fun resume(areaId: String, geometry: OfflineAreaGeometry?)

    /**
     * Stops the download and keeps what it stored, until [resume].
     */
    suspend fun pause(areaId: String)

    /**
     * Lists a download an earlier app session left unfinished as paused, with what it stored, until [resume]. Does
     * nothing for a download of this session.
     */
    suspend fun showPaused(areaId: String)

    /**
     * Downloads the complete area again, so its map is up to date. Does nothing while it is running.
     */
    fun refresh(areaId: String)

    /**
     * Stops the download and deletes the area with everything it stored.
     */
    suspend fun cancel(areaId: String)
}
