package hu.mostoha.mobile.kmp.huki.model.domain

import kotlin.math.roundToInt

/**
 * Style-only user settings of the vector hiking layer: the tiles stay the same.
 */
data class HikingLayerSettings(
    val lineWidthFactor: Float,
    val signScaleFactor: Float,
    val colorByJel: Boolean,
    val showMtbRoutes: Boolean,
) {
    val lineWidthPercent: Int
        get() = toPercent(lineWidthFactor)

    val signScalePercent: Int
        get() = toPercent(signScaleFactor)

    companion object {
        const val MIN_FACTOR = 0.75f
        const val MAX_FACTOR = 2f
        const val FACTOR_STEP = 0.25f
        private const val PERCENT = 100

        val DEFAULT = HikingLayerSettings(
            lineWidthFactor = 1f,
            signScaleFactor = 1f,
            colorByJel = false,
            showMtbRoutes = true,
        )

        /**
         * Clamps a factor into [MIN_FACTOR]..[MAX_FACTOR], rounded to [FACTOR_STEP].
         */
        fun coerceFactor(factor: Float): Float {
            val index = ((factor.coerceIn(MIN_FACTOR, MAX_FACTOR) - MIN_FACTOR) / FACTOR_STEP).roundToInt()
            return MIN_FACTOR + index * FACTOR_STEP
        }

        /**
         * The number of [FACTOR_STEP] steps between [MIN_FACTOR] and [MAX_FACTOR].
         */
        val stepCount: Int = ((MAX_FACTOR - MIN_FACTOR) / FACTOR_STEP).roundToInt()

        fun toPercent(factor: Float): Int = (factor * PERCENT).roundToInt()
    }
}
