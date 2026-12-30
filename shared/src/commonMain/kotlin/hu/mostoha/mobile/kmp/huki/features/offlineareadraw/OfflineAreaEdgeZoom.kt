package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

import kotlin.math.log2
import kotlin.math.min

/**
 * Zooms the map out while a handle is held past the frame's limit, so an area can grow beyond the screen without a
 * pinch: the frame keeps its size on screen while the map shrinks under it.
 */
object OfflineAreaEdgeZoom {
    /**
     * How long a handle stays past the limit before the map starts zooming out.
     */
    const val HOLD_DELAY_MILLIS = 400L

    const val ZOOM_LEVELS_PER_SECOND = 0.5

    /**
     * Kept just under the size limit, so the area stays downloadable.
     */
    private const val TARGET_AREA_RATIO = 0.99

    /**
     * The zoom-out for [elapsedSeconds] of holding, at most what grows the area to the size limit: 0 once it is
     * there. One zoom level out grows the area four times.
     */
    fun zoomOutStep(elapsedSeconds: Double, areaSquareKilometers: Double?, maxAreaSquareKilometers: Double): Double {
        val area = areaSquareKilometers?.takeIf { it > 0.0 } ?: return 0.0
        val untilLimit = log2(maxAreaSquareKilometers * TARGET_AREA_RATIO / area) / 2
        return min(ZOOM_LEVELS_PER_SECOND * elapsedSeconds, untilLimit).coerceAtLeast(0.0)
    }
}
