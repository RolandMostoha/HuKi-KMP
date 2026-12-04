package hu.mostoha.mobile.kmp.huki.util

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ScreenshotSceneTest {
    @Test
    fun `Given a scene with compact bounds - When the layout is resolved - Then the side panel keeps the full bounds`() {
        val scene = ScreenshotScene.GPX_TRACKS

        val sidePanel = scene.boundsFor(usesSidePanel = true)
        val bottomSheet = scene.boundsFor(usesSidePanel = false)

        sidePanel shouldBe scene.bounds
        bottomSheet shouldBe scene.compactBounds
    }

    @Test
    fun `Given a scene without compact bounds - When the bottom sheet layout is resolved - Then the bounds are used`() {
        val scene = ScreenshotScene.DANUBE_BEND

        val bottomSheet = scene.boundsFor(usesSidePanel = false)

        bottomSheet shouldBe scene.bounds
    }
}
