package hu.mostoha.mobile.kmp.huki.theme

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class HikingVectorStyleTest {

    @Test
    fun `Given style image id - When jel stack request is parsed - Then jels and variant are returned`() {
        testCases().forEach { testCase ->
            val actual = HikingVectorStyle.jelStackRequest(testCase.imageId)

            actual shouldBe testCase.result
        }
    }

    companion object {
        fun testCases() =
            listOf(
                TestCase("jel-stack:k;p+", JelStackRequest(listOf("k", "p+"), preGraded = false)),
                TestCase("jel-stack-dark:k;p+", JelStackRequest(listOf("k", "p+"), preGraded = true)),
                TestCase("jel-stack:s", JelStackRequest(listOf("s"), preGraded = false)),
                TestCase("jel-stack:", null),
                TestCase("jel-stack-dark:;", null),
                TestCase("place-marker", null),
            )
    }

    data class TestCase(
        val imageId: String,
        val result: JelStackRequest?,
    )
}
