package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea

class FakeUnfinishedOfflineDownloads(var unoffered: List<OfflineArea> = emptyList()) : UnfinishedOfflineDownloads {
    val shownPaused = mutableListOf<List<String>>()
    var gpxFileUri: String? = null
    private var offered = emptyList<OfflineArea>()

    override suspend fun takeUnoffered(): List<OfflineArea> {
        offered = unoffered
        unoffered = emptyList()
        return offered
    }

    override suspend fun showPaused(areaIds: List<String>): List<OfflineArea> {
        shownPaused += areaIds
        return offered.filter { it.id in areaIds }
    }

    override suspend fun gpxFileUri(area: OfflineArea): String? = gpxFileUri
}
