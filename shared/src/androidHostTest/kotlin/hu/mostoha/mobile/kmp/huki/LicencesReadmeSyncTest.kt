package hu.mostoha.mobile.kmp.huki

import hu.mostoha.mobile.kmp.huki.model.domain.Licence
import io.kotest.matchers.shouldBe
import java.io.File
import kotlin.test.Test

class LicencesReadmeSyncTest {

    @Test
    fun `Given README licence resources - When compared to Licence entries - Then both list the same links`() {
        val readme = findReadme().readText()
        val section = readme.substringAfter("## Licence resources").substringBefore("\n## ")

        val actual = URL_REGEX.findAll(section).map { it.value }.toSet()

        actual shouldBe Licence.entries.map { it.url }.toSet()
    }

    private fun findReadme(): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "README.md") }
            .first { it.isFile && it.parentFile.resolve("settings.gradle.kts").isFile }

    companion object {
        private val URL_REGEX = Regex("""https?://\S+""")
    }
}
