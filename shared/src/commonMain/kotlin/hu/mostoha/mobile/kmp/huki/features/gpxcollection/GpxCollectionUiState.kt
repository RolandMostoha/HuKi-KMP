package hu.mostoha.mobile.kmp.huki.features.gpxcollection

import hu.mostoha.mobile.kmp.huki.model.domain.GpxCollectionSortMode
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileSection

data class GpxCollectionUiState(
    val isLoading: Boolean = true,
    val fileCount: Int = 0,
    val sortMode: GpxCollectionSortMode = GpxCollectionSortMode.DATE,
    val sections: List<GpxFileSection> = emptyList(),
    val pendingDelete: GpxFileItem? = null,
    val pendingRename: GpxFileItem? = null,
) {
    companion object {
        val Default = GpxCollectionUiState()
    }
}
