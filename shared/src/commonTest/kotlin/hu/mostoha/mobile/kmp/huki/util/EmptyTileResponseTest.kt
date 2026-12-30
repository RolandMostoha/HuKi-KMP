package hu.mostoha.mobile.kmp.huki.util

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class EmptyTileResponseTest {

    @Test
    fun `Given tile request headers - When placeholder validators are removed - Then only a placeholder's revalidation loses them`() {
        testCases().forEach { testCase ->
            val actual = EmptyTileResponse.headersWithoutPlaceholderValidators(testCase.headers)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given empty tile response - When its headers are read - Then it carries its own validators`() {
        val headers = EmptyTileResponse.headers

        headers["etag"] shouldBe EmptyTileResponse.ETAG
        headers["last-modified"] shouldBe "Thu, 01 Jan 1970 00:00:00 GMT"
    }

    @Test
    fun `Given empty tile response - When its lifetime is read - Then a deleted area shows network tiles again in 30 seconds`() {
        EmptyTileResponse.headers["cache-control"] shouldBe "max-age=30"
    }

    companion object {
        private const val SERVER_ETAG = "\"427b-65e6d6065e280\""
        private const val MODIFIED_SINCE = "Thu, 22 Oct 2026 12:55:22 GMT"

        fun testCases() =
            listOf(
                TestCase(
                    headers = mapOf(
                        "if-none-match" to EmptyTileResponse.ETAG,
                        "if-modified-since" to MODIFIED_SINCE,
                        "user-agent" to "MapboxCommon",
                    ),
                    result = mapOf("user-agent" to "MapboxCommon"),
                ),
                TestCase(
                    headers = mapOf("If-None-Match" to EmptyTileResponse.ETAG, "If-Modified-Since" to MODIFIED_SINCE),
                    result = emptyMap(),
                ),
                TestCase(
                    headers = mapOf("if-none-match" to SERVER_ETAG, "if-modified-since" to MODIFIED_SINCE),
                    result = null,
                ),
                TestCase(
                    headers = mapOf("if-modified-since" to MODIFIED_SINCE),
                    result = null,
                ),
                TestCase(
                    headers = emptyMap(),
                    result = null,
                ),
            )
    }

    data class TestCase(
        val headers: Map<String, String>,
        val result: Map<String, String>?,
    )
}
