package hu.mostoha.mobile.kmp.huki.features.gpxcollection

import hu.mostoha.mobile.kmp.huki.model.domain.GpxCollectionSortMode
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem

sealed interface GpxCollectionUiEvents {
    data object ScreenViewed : GpxCollectionUiEvents
    data object BackClicked : GpxCollectionUiEvents
    data object HelpClicked : GpxCollectionUiEvents
    data class SortModeSelected(val sortMode: GpxCollectionSortMode) : GpxCollectionUiEvents
    data class FileClicked(val file: GpxFileItem) : GpxCollectionUiEvents
    data class ShareClicked(val file: GpxFileItem) : GpxCollectionUiEvents
    data class ReplanClicked(val file: GpxFileItem) : GpxCollectionUiEvents
    data class RenameClicked(val file: GpxFileItem) : GpxCollectionUiEvents
    data class RenameConfirmed(val name: String) : GpxCollectionUiEvents
    data object RenameDismissed : GpxCollectionUiEvents
    data class DeleteClicked(val file: GpxFileItem) : GpxCollectionUiEvents
    data object DeleteConfirmed : GpxCollectionUiEvents
    data object DeleteDismissed : GpxCollectionUiEvents
}
