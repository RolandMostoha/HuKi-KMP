package hu.mostoha.mobile.kmp.huki.features.main

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds

sealed interface OfflineAreaUiEvents : MainUiEvents {
    data object PlaceDetailsOfflineAreaClicked : OfflineAreaUiEvents
    data object OfflineAreaDrawClicked : OfflineAreaUiEvents
    data class OfflineAreaDrawDownloadStarted(val bounds: OfflineAreaBounds) : OfflineAreaUiEvents

    /**
     * The drawing's panel was measured again for a new orientation: the camera pads it like at the start.
     */
    data object OfflineAreaDrawLayoutChanged : OfflineAreaUiEvents
    data object OfflineAreaDrawClosed : OfflineAreaUiEvents
    data class ManualOfflineAreaOpened(
        val name: String,
        val sourceReference: String,
    ) : OfflineAreaUiEvents

    data object UnfinishedDownloadsContinueClicked : OfflineAreaUiEvents
    data object UnfinishedDownloadsDismissed : OfflineAreaUiEvents
}
