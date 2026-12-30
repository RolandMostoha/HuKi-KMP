package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

sealed interface OfflineAreaDrawUiEvents {
    data object Opened : OfflineAreaDrawUiEvents

    /**
     * [sidePoints] is the side of the largest square the frame fits, in dp / points.
     */
    data class FrameMeasured(val sidePoints: Double) : OfflineAreaDrawUiEvents

    /**
     * A corner or an edge was dragged.
     */
    data class FrameChanged(val frame: OfflineAreaFrame) : OfflineAreaDrawUiEvents

    /**
     * The selected layers changed the largest area they allow.
     */
    data class MaxAreaChanged(val squareKilometers: Double) : OfflineAreaDrawUiEvents

    /**
     * The drawing left the screen.
     */
    data object Dismissed : OfflineAreaDrawUiEvents
}
