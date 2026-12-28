package hu.mostoha.mobile.kmp.huki.features.offlineareadraw

import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OfflineAreaFrameTest {

    @Test
    fun `Given a rectangle - When scaled past the frame - Then it stops at the frame keeping its shape`() {
        val frame = OfflineAreaFrame(left = 0.2f, top = 0.4f, right = 0.2f, bottom = 0.1f)

        val actual = frame.scaled(2f)

        actual.top shouldBe (OfflineAreaFrame.MAX_EDGE plusOrMinus 1e-6f)
        actual.left shouldBe (0.25f plusOrMinus 1e-6f)
        actual.bottom shouldBe (0.125f plusOrMinus 1e-6f)
    }

    @Test
    fun `Given a rectangle - When shrunk past the minimum - Then its smallest edge stops at the minimum`() {
        val frame = OfflineAreaFrame(left = 0.2f, top = 0.4f, right = 0.2f, bottom = 0.2f)

        val actual = frame.scaled(0.1f)

        actual.left shouldBe (OfflineAreaFrame.MIN_EDGE plusOrMinus 1e-6f)
        actual.top shouldBe (0.2f plusOrMinus 1e-6f)
    }

    @Test
    fun `Given a rectangle - When one edge moves - Then the other edges stay`() {
        val frame = OfflineAreaFrame()

        val actual = frame.withEdge(OfflineAreaEdge.BOTTOM, 0.3f)

        actual shouldBe frame.copy(bottom = 0.3f)
    }

    @Test
    fun `Given a frame below the limit - When scaled past the frame - Then it is past the limit`() {
        val frame = OfflineAreaFrame(left = 0.4f, top = 0.2f, right = 0.2f, bottom = 0.2f)

        frame.isScaledPastLimit(1.2f) shouldBe false
        frame.isScaledPastLimit(1.3f) shouldBe true
    }

    @Test
    fun `Given an edge distance - When checked - Then only a distance beyond the frame is past the limit`() {
        OfflineAreaFrame.isEdgePastLimit(OfflineAreaFrame.MAX_EDGE) shouldBe false
        OfflineAreaFrame.isEdgePastLimit(0.6f) shouldBe true
    }
}
