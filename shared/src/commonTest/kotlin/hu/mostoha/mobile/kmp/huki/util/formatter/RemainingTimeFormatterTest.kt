package hu.mostoha.mobile.kmp.huki.util.formatter

import dev.icerock.moko.resources.desc.ResourceFormatted
import dev.icerock.moko.resources.desc.StringDesc
import hu.mostoha.mobile.huki.shared.SharedRes
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RemainingTimeFormatterTest {

    @Test
    fun `Given under a minute - When formatted - Then it shows seconds`() {
        val remaining = 25.seconds

        val actual = RemainingTimeFormatter.format(remaining)

        actual shouldBe StringDesc.ResourceFormatted(
            SharedRes.strings.offline_download_time_left,
            StringDesc.ResourceFormatted(SharedRes.strings.offline_download_seconds, 25L),
        )
    }

    @Test
    fun `Given a few minutes - When formatted - Then it shows the travel time format`() {
        val remaining = 3.minutes

        val actual = RemainingTimeFormatter.format(remaining)

        actual shouldBe StringDesc.ResourceFormatted(
            SharedRes.strings.offline_download_time_left,
            TravelTimeFormatter.formatTravelTime(remaining),
        )
    }
}
