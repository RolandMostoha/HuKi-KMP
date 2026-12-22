package hu.mostoha.mobile.kmp.huki.theme

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OutdoorsDarkStyleTest {

    @Test
    fun `Given an Outdoors layer property - When recolored - Then only its known colours are swapped`() {
        testCases().forEach { testCase ->
            val actual = OutdoorsDarkStyle.recolor(testCase.layerId, testCase.input)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given layer ids - When checked - Then only roads and water labels and hillshade are recolored`() {
        val recolored = listOf(
            "road-primary",
            "bridge-path",
            "tunnel-street",
            "turning-feature",
            "water-line-label",
            "hillshade",
        )
        val layerIds = recolored + listOf("water", "poi-label")

        val actual = layerIds.filter(OutdoorsDarkStyle::isRecolored)

        actual shouldBe recolored
    }

    data class TestCase(
        val layerId: String,
        val input: String,
        val result: String?,
    )

    companion object {
        fun testCases() =
            listOf(
                TestCase(
                    layerId = "road-primary",
                    input = "\"hsl(0, 0%, 95%)\"",
                    result = "\"rgba(134, 137, 156, 1.0)\"",
                ),
                TestCase(
                    layerId = "road-primary",
                    input = "[\"rgba\",242,242,242,1]",
                    result = "[\"rgba\",134,137,156,1.0]",
                ),
                TestCase(
                    layerId = "road-primary",
                    input = "\"rgba(242.25, 241.8, 242, 1)\"",
                    result = "\"rgba(134, 137, 156, 1.0)\"",
                ),
                TestCase(
                    layerId = "road-path-bg",
                    input = "[\"match\",[\"get\",\"type\"],\"piste\",\"hsl(215, 80%, 48%)\",\"hsl(60, 1%, 64%)\"]",
                    result = "[\"match\",[\"get\",\"type\"],\"piste\",\"hsl(215, 80%, 48%)\"," +
                        "\"rgba(102, 109, 125, 1.0)\"]",
                ),
                TestCase(
                    layerId = "water-line-label",
                    input = "[\"match\",[\"get\",\"class\"],\"sea\",\"hsl(205, 71%, 90%)\",\"hsl(205, 43%, 90%)\"]",
                    result = "[\"match\",[\"get\",\"class\"],\"sea\",\"rgba(65, 168, 236, 1.0)\",\"rgba(65, 168, 236, 1.0)\"]",
                ),
                TestCase(
                    layerId = "hillshade",
                    input = "[\"step\",[\"zoom\"],\"hsla(66, 38%, 17%, 0.08)\",16,\"hsla(66, 38%, 17%, 0)\"]",
                    result = "[\"step\",[\"zoom\"],\"rgba(255, 253, 253, 0.24)\",16,\"rgba(255, 253, 253, 0.0)\"]",
                ),
                TestCase(
                    layerId = "road-number-shield",
                    input = "\"hsl(0, 0%, 100%)\"",
                    result = null,
                ),
                TestCase(
                    layerId = "water",
                    input = "\"hsl(0, 0%, 95%)\"",
                    result = null,
                ),
                TestCase(
                    layerId = "road-primary",
                    input = "not json",
                    result = null,
                ),
            )
    }
}
