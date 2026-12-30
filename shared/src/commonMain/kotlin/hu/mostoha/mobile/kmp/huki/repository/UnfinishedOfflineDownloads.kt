package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea

/**
 * Offline areas an earlier app session left unfinished. They never continue by themselves: the user is offered to
 * continue them once per area.
 */
interface UnfinishedOfflineDownloads {
    /**
     * The unfinished areas not offered before, from now on marked as offered.
     */
    suspend fun takeUnoffered(): List<OfflineArea>

    /**
     * Shows the downloads of the areas as paused, for the user to continue. Returns the ones still stored.
     */
    suspend fun showPaused(areaIds: List<String>): List<OfflineArea>

    /**
     * Null for a hand-drawn area and for a GPX file removed since.
     */
    suspend fun gpxFileUri(area: OfflineArea): String?
}
