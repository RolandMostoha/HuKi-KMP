package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer

sealed interface OfflineDownloadUiEvents {
    /**
     * The layers shown on the map now are selected by default.
     */
    data class Opened(
        val source: OfflineDownloadSource,
        val baseLayer: BaseLayer,
        val visibleOverlays: List<OverlayLayer>,
        /**
         * An area being drawn is always a new one, even where an area was downloaded before.
         */
        val isDrawn: Boolean = false,
    ) : OfflineDownloadUiEvents

    /**
     * The hand-drawn area moved or resized, ignored once its download started.
     */
    data class AreaChanged(val bounds: OfflineAreaBounds) : OfflineDownloadUiEvents

    data class LayerToggled(val id: String) : OfflineDownloadUiEvents
    data object DownloadClicked : OfflineDownloadUiEvents
    data object PauseClicked : OfflineDownloadUiEvents
    data object ResumeClicked : OfflineDownloadUiEvents
    data object CancelClicked : OfflineDownloadUiEvents
    data object CancelConfirmed : OfflineDownloadUiEvents
    data object CancelDismissed : OfflineDownloadUiEvents
    data object RetryClicked : OfflineDownloadUiEvents
    data object DoneClicked : OfflineDownloadUiEvents

    /**
     * The hand-drawn area's panel closed: a download not started yet is dropped, the next drawing starts fresh.
     */
    data object AreaClosed : OfflineDownloadUiEvents
}
