package hu.mostoha.mobile.kmp.huki.model.mapper

import dev.icerock.moko.resources.desc.Raw
import dev.icerock.moko.resources.desc.StringDesc
import hu.mostoha.mobile.kmp.huki.model.domain.Destination
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLink
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLinkStop
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerProfile
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerSession
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerWaypoint
import hu.mostoha.mobile.kmp.huki.model.domain.contains
import hu.mostoha.mobile.kmp.huki.util.NameNormalizer
import hu.mostoha.mobile.kmp.huki.util.RoutePlanConstants
import hu.mostoha.mobile.kmp.huki.util.distanceBetween
import org.maplibre.spatialk.units.extensions.inMeters
import kotlin.uuid.Uuid

/**
 * A bundled destination of the same name within this distance replaces the AI coordinates, which are often a bit off.
 */
private const val DESTINATION_MATCH_RADIUS_METERS = 3000.0

/**
 * Two stops this close are the same place, e.g. the start repeated at the end of a loop.
 */
private const val SAME_PLACE_RADIUS_METERS = 100.0

/**
 * Stops without coordinates break the schema and stay empty for the user to pick, names alone are ambiguous.
 * The trailing empty waypoint is the planner's add-stop row.
 */
fun RouteLink.toRoutePlannerSession(findDestinations: (name: String) -> List<Destination>): RoutePlannerSession {
    val linkStops = stops.take(RoutePlanConstants.MAX_WAYPOINT_COUNT - if (isLoop) 1 else 0)
    val resolvedStops = linkStops.map { it.toRoutePlannerWaypoint(findDestinations) }
    val start = resolvedStops.first()
    // An assistant may close the loop itself by repeating the start as the last stop, its coordinates a bit off
    val isClosed = resolvedStops.size > 1 && start.isSamePlaceAs(resolvedStops.last())
    val loopEnd = if (isLoop && start.location != null && !isClosed) {
        listOf(start.copy(id = Uuid.random().toString()))
    } else {
        emptyList()
    }

    return RoutePlannerSession(
        routeProfile = RoutePlannerProfile.ON_TRAILS,
        waypoints = resolvedStops + loopEnd + RoutePlannerWaypoint(),
    )
}

private fun RouteLinkStop.toRoutePlannerWaypoint(
    findDestinations: (name: String) -> List<Destination>,
): RoutePlannerWaypoint {
    val location = location?.inLatitudeFirstOrder() ?: return RoutePlannerWaypoint()
    val name = name ?: return location.toRoutePlannerWaypoint()
    val destination = findDestinations(name).nearbySameNamed(name, location)
    return destination?.toPlace()?.toRoutePlannerWaypoint()
        ?: RoutePlannerWaypoint(name = StringDesc.Raw(name), placeName = name, location = location)
}

private fun List<Destination>.nearbySameNamed(name: String, location: Location): Destination? {
    val normalizedName = NameNormalizer.normalize(name)
    return filter { NameNormalizer.normalize(it.name) == normalizedName }
        .map { it to it.location.distanceBetween(location).inMeters }
        .filter { (_, distance) -> distance <= DESTINATION_MATCH_RADIUS_METERS }
        .minByOrNull { (_, distance) -> distance }
        ?.first
}

/**
 * Hungary's latitudes and longitudes don't overlap: a stop that only lands in Hungary swapped was written lon,lat.
 */
private fun Location.inLatitudeFirstOrder(): Location {
    val swapped = Location(latitude = longitude, longitude = latitude)
    val hungary = RoutePlanConstants.HUKI_ROUTING_BOUNDING_BOX
    return if (!hungary.contains(this) && hungary.contains(swapped)) swapped else this
}

private fun RoutePlannerWaypoint.isSamePlaceAs(other: RoutePlannerWaypoint): Boolean {
    val location = location ?: return false
    val otherLocation = other.location ?: return false
    return location.distanceBetween(otherLocation).inMeters <= SAME_PLACE_RADIUS_METERS
}
