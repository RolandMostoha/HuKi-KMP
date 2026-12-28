package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

/**
 * The drawn rectangle: each edge's distance from the map's center, relative to the side of the largest square the
 * frame fits, so an edge reaches the frame at [MAX_EDGE].
 */
data class OfflineAreaFrame(
    val left: Float = DEFAULT_EDGE,
    val top: Float = DEFAULT_EDGE,
    val right: Float = DEFAULT_EDGE,
    val bottom: Float = DEFAULT_EDGE,
) {
    val width: Float
        get() = left + right

    val height: Float
        get() = top + bottom

    /**
     * Scales every edge's distance from the center by [factor], as far as the frame allows: the shape is kept.
     */
    fun scaled(factor: Float): OfflineAreaFrame {
        val largest = maxOf(left, top, right, bottom)
        val smallest = minOf(left, top, right, bottom)
        val allowed = factor.coerceIn(MIN_EDGE / smallest, MAX_EDGE / largest)
        return OfflineAreaFrame(left * allowed, top * allowed, right * allowed, bottom * allowed)
    }

    /**
     * Whether scaling by [factor] would push the frame past [MAX_EDGE], the edge of the screen region it fits.
     */
    fun isScaledPastLimit(factor: Float): Boolean = maxOf(left, top, right, bottom) * factor > MAX_EDGE

    fun withEdge(edge: OfflineAreaEdge, distance: Float): OfflineAreaFrame {
        val clamped = distance.coerceIn(MIN_EDGE, MAX_EDGE)
        return when (edge) {
            OfflineAreaEdge.LEFT -> copy(left = clamped)
            OfflineAreaEdge.TOP -> copy(top = clamped)
            OfflineAreaEdge.RIGHT -> copy(right = clamped)
            OfflineAreaEdge.BOTTOM -> copy(bottom = clamped)
        }
    }

    fun coerced(): OfflineAreaFrame =
        OfflineAreaFrame(
            left.coerceIn(MIN_EDGE, MAX_EDGE),
            top.coerceIn(MIN_EDGE, MAX_EDGE),
            right.coerceIn(MIN_EDGE, MAX_EDGE),
            bottom.coerceIn(MIN_EDGE, MAX_EDGE),
        )

    companion object {
        const val MIN_EDGE = 0.1f
        const val MAX_EDGE = 0.5f
        const val DEFAULT_EDGE = 0.425f

        /**
         * Whether an edge dragged to [distance] is pushed past [MAX_EDGE].
         */
        fun isEdgePastLimit(distance: Float): Boolean = distance > MAX_EDGE

        /**
         * The size change of one accessibility increment, and its inverse for a decrement.
         */
        const val ACCESSIBILITY_SCALE_STEP = 1.2f
    }
}

enum class OfflineAreaEdge {
    LEFT,
    TOP,
    RIGHT,
    BOTTOM,
}
