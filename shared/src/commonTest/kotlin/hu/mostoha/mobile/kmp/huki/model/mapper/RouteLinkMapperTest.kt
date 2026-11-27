package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLink
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLinkStop
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerProfile
import hu.mostoha.mobile.kmp.huki.repository.DefaultDestinationRepository
import hu.mostoha.mobile.kmp.huki.util.RoutePlanConstants
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class RouteLinkMapperTest {

    private val destinationRepository = DefaultDestinationRepository()
    private val findDestinations = { name: String -> destinationRepository.searchDestinations(name, Int.MAX_VALUE) }

    @Test
    fun `Given AI coordinates near a same-named destination - When mapped - Then the destination location wins`() {
        val routeLink = routeLink(RouteLinkStop("Három-kő", HAROM_KO_AI), RouteLinkStop("Muflon-kő", MUFLON_KO))

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.routeProfile shouldBe RoutePlannerProfile.ON_TRAILS
        actual.waypoints.map { it.placeName } shouldBe listOf("Három-kő", "Muflon-kő", null)
        actual.waypoints.map { it.location } shouldBe listOf(HAROM_KO_DESTINATION, MUFLON_KO, null)
    }

    @Test
    fun `Given AI coordinates far from a same-named destination - When mapped - Then the AI coordinates are kept`() {
        val elsewhere = Location(47.5, 19.0)
        val routeLink = routeLink(RouteLinkStop("Három-kő", elsewhere), RouteLinkStop("Muflon-kő", MUFLON_KO))

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.first().location shouldBe elsewhere
    }

    @Test
    fun `Given a name-only stop of a bundled destination - When mapped - Then it stays empty`() {
        val routeLink = routeLink(RouteLinkStop("Három-kő", null), RouteLinkStop("Muflon-kő", MUFLON_KO))

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.first().isEmpty shouldBe true
        actual.waypoints.map { it.location } shouldBe listOf(null, MUFLON_KO, null)
    }

    @Test
    fun `Given a coordinate-only stop - When mapped - Then it keeps the coordinates`() {
        val routeLink = routeLink(RouteLinkStop(null, MUFLON_KO), RouteLinkStop("Három-kő", HAROM_KO_AI))

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.first().location shouldBe MUFLON_KO
        actual.waypoints.first().placeName shouldBe null
    }

    @Test
    fun `Given a stop written longitude first - When mapped - Then it is swapped back into Hungary`() {
        val swapped = Location(MUFLON_KO.longitude, MUFLON_KO.latitude)
        val routeLink = routeLink(RouteLinkStop(null, swapped), RouteLinkStop("Három-kő", HAROM_KO_AI))

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.first().location shouldBe MUFLON_KO
    }

    @Test
    fun `Given a stop outside Hungary either way - When mapped - Then it is kept as written`() {
        val prague = Location(50.08804, 14.42076)
        val routeLink = routeLink(RouteLinkStop(null, prague), RouteLinkStop("Három-kő", HAROM_KO_AI))

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.first().location shouldBe prague
    }

    @Test
    fun `Given a loop link - When mapped - Then the route closes back to its start`() {
        val routeLink = routeLink(
            RouteLinkStop("Muflon-kő", MUFLON_KO),
            RouteLinkStop("Három-kő", HAROM_KO_AI),
            isLoop = true,
        )

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.map { it.location } shouldBe listOf(MUFLON_KO, HAROM_KO_DESTINATION, MUFLON_KO, null)
    }

    @Test
    fun `Given a loop link already ending at its start - When mapped - Then no extra end is added`() {
        val routeLink = routeLink(
            RouteLinkStop("Muflon-kő", MUFLON_KO),
            RouteLinkStop("Három-kő", HAROM_KO_AI),
            RouteLinkStop("Muflon-kő", MUFLON_KO),
            isLoop = true,
        )

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.map { it.location } shouldBe listOf(MUFLON_KO, HAROM_KO_DESTINATION, MUFLON_KO, null)
    }

    @Test
    fun `Given a loop link ending close to its start - When mapped - Then no extra end is added`() {
        val nearStart = Location(MUFLON_KO.latitude + 0.0001, MUFLON_KO.longitude + 0.0001)
        val routeLink = routeLink(
            RouteLinkStop(null, MUFLON_KO),
            RouteLinkStop("Három-kő", HAROM_KO_AI),
            RouteLinkStop(null, nearStart),
            isLoop = true,
        )

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.map { it.location } shouldBe listOf(MUFLON_KO, HAROM_KO_DESTINATION, nearStart, null)
    }

    @Test
    fun `Given more stops than the planner allows - When mapped as a loop - Then the stops are capped`() {
        val stops = (1..20).map { RouteLinkStop("Stop $it", Location(47.0 + it / 100.0, 19.0)) }
        val routeLink = RouteLink(name = null, stops = stops, isLoop = true)

        val actual = routeLink.toRoutePlannerSession(findDestinations)

        actual.waypoints.size shouldBe RoutePlanConstants.MAX_WAYPOINT_COUNT + 1
        actual.waypoints[RoutePlanConstants.MAX_WAYPOINT_COUNT - 1].location shouldBe stops.first().location
    }

    private fun routeLink(vararg stops: RouteLinkStop, isLoop: Boolean = false) = RouteLink(name = null, stops = stops.toList(), isLoop = isLoop)

    private companion object {
        val MUFLON_KO = Location(48.0575, 20.48208)
        val HAROM_KO_AI = Location(48.06032, 20.47315)
        val HAROM_KO_DESTINATION = Location(48.0602517, 20.4733218)
    }
}
