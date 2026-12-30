package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.pow
import kotlin.test.Test

class OfflineAreaEdgeZoomTest {

    @Test
    fun `Given a small area - When held for a while - Then it zooms out at the constant speed`() {
        val elapsedSeconds = 0.1

        val actual = OfflineAreaEdgeZoom.zoomOutStep(elapsedSeconds, areaSquareKilometers = 10.0, maxAreaSquareKilometers = MAX_AREA)

        actual shouldBe (OfflineAreaEdgeZoom.ZOOM_LEVELS_PER_SECOND * elapsedSeconds plusOrMinus 1e-9)
    }

    @Test
    fun `Given an area close to the limit - When held - Then the step stops the area under the limit`() {
        val area = MAX_AREA * 0.95

        val actual = OfflineAreaEdgeZoom.zoomOutStep(elapsedSeconds = 1.0, areaSquareKilometers = area, maxAreaSquareKilometers = MAX_AREA)

        val grownArea = area * 4.0.pow(actual)
        grownArea shouldBe (MAX_AREA * 0.99 plusOrMinus 1e-6)
    }

    @Test
    fun `Given an area at the limit or unknown - When held - Then it does not zoom`() {
        OfflineAreaEdgeZoom.zoomOutStep(
            elapsedSeconds = 1.0,
            areaSquareKilometers = MAX_AREA,
            maxAreaSquareKilometers = MAX_AREA,
        ) shouldBe 0.0
        OfflineAreaEdgeZoom.zoomOutStep(elapsedSeconds = 1.0, areaSquareKilometers = null, maxAreaSquareKilometers = MAX_AREA) shouldBe 0.0
    }

    private companion object {
        const val MAX_AREA = OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS
    }
}
