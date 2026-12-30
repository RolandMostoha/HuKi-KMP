package hu.mostoha.mobile.kmp.huki.model.domain

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class OfflineAreaAgeTest {

    @Test
    fun `Given time since the last download - When of - Then fresh up to three months aging up to six months then old`() {
        testCases().forEach { testCase ->
            val actual = OfflineAreaAge.of(testCase.input)

            actual shouldBe testCase.result
        }
    }

    private data class TestCase(
        val input: Duration,
        val result: OfflineAreaAge,
    )

    companion object {
        private fun testCases() =
            listOf(
                TestCase(Duration.ZERO, OfflineAreaAge.FRESH),
                TestCase((-1).days, OfflineAreaAge.FRESH),
                TestCase(90.days, OfflineAreaAge.FRESH),
                TestCase(90.days + 1.hours, OfflineAreaAge.AGING),
                TestCase(180.days, OfflineAreaAge.AGING),
                TestCase(180.days + 1.hours, OfflineAreaAge.OLD),
                TestCase(400.days, OfflineAreaAge.OLD),
            )
    }
}
