package hu.mostoha.mobile.kmp.huki.model.mapper

import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.data.TEST_GPX_DETAILS
import hu.mostoha.mobile.kmp.huki.model.data.GpxMetadataEntry
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.model.domain.GpxWaypoint
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.WaypointType
import hu.mostoha.mobile.kmp.huki.util.toIsoOffsetString
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.maplibre.spatialk.units.extensions.inMeters
import org.maplibre.spatialk.units.extensions.meters
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class GpxMapperTest {

    @Test
    fun `Given gpx details - When toGpxFileItem - Then attributes and recency fields are mapped`() {
        val details = TEST_GPX_DETAILS
        val lastModified = Instant.fromEpochSeconds(1_700_000_000)
        val lastOpened = Instant.fromEpochSeconds(1_700_086_400)

        val actual = details.toGpxFileItem(
            trackId = "track-1",
            lastModified = lastModified,
            lastOpened = lastOpened,
        )

        actual.fileName shouldBe details.fileName
        actual.fileUri shouldBe details.fileUri
        actual.trackId shouldBe "track-1"
        actual.title shouldBe details.title
        actual.totalDistance shouldBe details.totalDistance
        actual.travelTime shouldBe details.travelTime
        actual.incline shouldBe details.incline
        actual.decline shouldBe details.decline
        actual.lastModified shouldBe lastModified
        actual.lastOpened shouldBe lastOpened
        actual.origin shouldBe GpxOrigin.EXTERNAL
    }

    @Test
    fun `Given route planner gpx details - When toGpxFileItem - Then origin is resolved from the sandbox path`() {
        val details = TEST_GPX_DETAILS.copy(fileUri = "/files/gpx/routeplanner/dobogoko.gpx")

        val actual = details.toGpxFileItem(
            trackId = "track-1",
            lastModified = Instant.fromEpochSeconds(1_700_000_000),
            lastOpened = null,
        )

        actual.origin shouldBe GpxOrigin.ROUTE_PLANNER
    }

    @Test
    fun `Given gpx details - When toGpxFileItem - Then only HuKi route plans are replannable`() {
        replannableTestCases().forEach { testCase ->
            val details = TEST_GPX_DETAILS.copy(fileUri = testCase.input.first, isHukiAuthored = testCase.input.second)

            val actual = details.toGpxFileItem(
                trackId = "track-1",
                lastModified = Instant.fromEpochSeconds(1_700_000_000),
                lastOpened = null,
            )

            actual.isReplannable shouldBe testCase.result
        }
    }

    @Test
    fun `Given gpx details - When toGpxFileItem - Then only closed tracks are round trips`() {
        roundTripTestCases().forEach { testCase ->
            val details = TEST_GPX_DETAILS.copy(
                waypoints = testCase.input.map { type -> GpxWaypoint(Location(47.7193, 18.8961), type) },
            )

            val actual = details.toGpxFileItem(
                trackId = "track-1",
                lastModified = Instant.fromEpochSeconds(1_700_000_000),
                lastOpened = null,
            )

            actual.isRoundTrip shouldBe testCase.result
        }
    }

    @Test
    fun `Given gpx details - When toMetadataEntry - Then attributes are serialized to the cache entry`() {
        val details = TEST_GPX_DETAILS
        val lastModified = Instant.fromEpochSeconds(1_700_000_000)
        val openedAt = Instant.fromEpochSeconds(1_700_086_400)

        val actual = details.toMetadataEntry(
            trackId = "track-1",
            lastModified = lastModified,
            openedAt = openedAt,
        )

        actual.trackId shouldBe "track-1"
        actual.lastOpened shouldBe openedAt.toIsoOffsetString()
        actual.lastModified shouldBe lastModified.toIsoOffsetString()
        actual.fileName shouldBe details.fileName
        actual.title shouldBe details.title
        actual.distanceMeters shouldBe details.totalDistance.inMeters
        actual.travelTimeSeconds shouldBe details.travelTime.inWholeSeconds
        actual.incline shouldBe details.incline
        actual.decline shouldBe details.decline
    }

    @Test
    fun `Given valid metadata entry - When toGpxFileItem - Then it maps back to a gpx file item`() {
        val lastModified = Instant.fromEpochSeconds(1_700_000_000)
        val lastOpened = Instant.fromEpochSeconds(1_700_086_400)
        val entry = metadataEntry(
            lastOpened = lastOpened.toIsoOffsetString(),
            lastModified = lastModified.toIsoOffsetString(),
        )

        val actual = entry.toGpxFileItem(fileUri = "gpx/external/dera_szurdok.gpx")

        requireNotNull(actual)
        actual.fileName shouldBe entry.fileName
        actual.fileUri shouldBe "gpx/external/dera_szurdok.gpx"
        actual.trackId shouldBe entry.trackId
        actual.title shouldBe entry.title
        actual.totalDistance shouldBe entry.distanceMeters.meters
        actual.travelTime shouldBe entry.travelTimeSeconds.seconds
        actual.incline shouldBe entry.incline
        actual.decline shouldBe entry.decline
        actual.lastModified shouldBe lastModified
        actual.lastOpened shouldBe lastOpened
        actual.origin shouldBe GpxOrigin.EXTERNAL
    }

    @Test
    fun `Given metadata entry with malformed lastOpened - When toGpxFileItem - Then null returns`() {
        val entry = metadataEntry(
            lastOpened = "not-a-date",
            lastModified = Instant.fromEpochSeconds(1_700_000_000).toIsoOffsetString(),
        )

        entry.toGpxFileItem(fileUri = "gpx/external/dera_szurdok.gpx").shouldBeNull()
    }

    @Test
    fun `Given malformed lastModified - When toGpxFileItem - Then lastModified falls back to lastOpened`() {
        val lastOpened = Instant.fromEpochSeconds(1_700_086_400)
        val entry = metadataEntry(
            lastOpened = lastOpened.toIsoOffsetString(),
            lastModified = "not-a-date",
        )

        val actual = entry.toGpxFileItem(fileUri = "gpx/external/dera_szurdok.gpx")

        requireNotNull(actual)
        actual.lastModified shouldBe lastOpened
        actual.lastOpened shouldBe lastOpened
    }

    private fun metadataEntry(lastOpened: String, lastModified: String) =
        GpxMetadataEntry(
            trackId = "track-1",
            lastOpened = lastOpened,
            lastModified = lastModified,
            fileName = "dera_szurdok.gpx",
            title = "OKT 5 - Rozália téglagyár - Dobogókő",
            distanceMeters = 15_000.0,
            travelTimeSeconds = 7_200,
            incline = 500,
            decline = 300,
        )

    private data class ReplannableTestCase(
        val input: Pair<String, Boolean>,
        val result: Boolean,
    )

    @Test
    fun `Given GPX origin - When mapped to labels - Then it returns the full and short origin labels`() {
        originLabelTestCases().forEach { testCase ->
            val actual = testCase.input.toLabel() to testCase.input.toShortLabel()

            actual shouldBe testCase.result
        }
    }

    private data class OriginLabelTestCase(
        val input: GpxOrigin,
        val result: Pair<StringResource, StringResource>,
    )

    private data class RoundTripTestCase(
        val input: List<WaypointType>,
        val result: Boolean,
    )

    companion object {
        private fun originLabelTestCases() =
            listOf(
                OriginLabelTestCase(
                    input = GpxOrigin.EXTERNAL,
                    result = SharedRes.strings.gpx_collection_origin_external to
                        SharedRes.strings.gpx_collection_origin_external_short,
                ),
                OriginLabelTestCase(
                    input = GpxOrigin.ROUTE_PLANNER,
                    result = SharedRes.strings.gpx_collection_origin_route_planner to
                        SharedRes.strings.gpx_collection_origin_route_planner_short,
                ),
                OriginLabelTestCase(
                    input = GpxOrigin.BUNDLED,
                    result = SharedRes.strings.gpx_collection_origin_bundled to
                        SharedRes.strings.gpx_collection_origin_bundled_short,
                ),
            )

        private fun roundTripTestCases() =
            listOf(
                RoundTripTestCase(input = listOf(WaypointType.ROUND_TRIP), result = true),
                RoundTripTestCase(
                    input = listOf(WaypointType.ROUND_TRIP, WaypointType.INTERMEDIATE),
                    result = true,
                ),
                RoundTripTestCase(input = listOf(WaypointType.START, WaypointType.END), result = false),
                RoundTripTestCase(input = emptyList(), result = false),
            )

        private fun replannableTestCases() =
            listOf(
                ReplannableTestCase(input = "/files/gpx/routeplanner/dobogoko.gpx" to false, result = true),
                ReplannableTestCase(input = "/files/gpx/external/dobogoko.gpx" to true, result = true),
                ReplannableTestCase(input = "/files/gpx/external/dobogoko.gpx" to false, result = false),
                ReplannableTestCase(input = "/files/gpx/bundled/okt_01.gpx" to false, result = false),
            )
    }
}
