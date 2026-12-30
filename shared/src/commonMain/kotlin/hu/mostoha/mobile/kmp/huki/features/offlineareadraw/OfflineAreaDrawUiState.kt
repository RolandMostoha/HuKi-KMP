package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits

data class OfflineAreaDrawUiState(
    val frame: OfflineAreaFrame = OfflineAreaFrame(),
    /**
     * Null until the frame is measured.
     */
    val bounds: OfflineAreaBounds? = null,
    val areaSquareKilometers: Double? = null,
    /**
     * Depends on the selected layers.
     */
    val maxAreaSquareKilometers: Double = OfflineLimits.MAX_AREA_SQUARE_KILOMETERS,
) {
    val isTooLarge: Boolean
        get() = (areaSquareKilometers ?: 0.0) > maxAreaSquareKilometers

    val isTooSmall: Boolean
        get() = (areaSquareKilometers ?: OfflineLimits.MIN_AREA_SQUARE_KILOMETERS) <
            OfflineLimits.MIN_AREA_SQUARE_KILOMETERS

    companion object {
        val Default = OfflineAreaDrawUiState()
    }
}
