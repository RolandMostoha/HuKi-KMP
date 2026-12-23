package hu.mostoha.mobile.kmp.huki.model.mapper

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.data.TrailRouteEntry
import hu.mostoha.mobile.kmp.huki.model.domain.JelSymbol
import hu.mostoha.mobile.kmp.huki.model.domain.TrailRoute
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.maplibre.spatialk.units.extensions.kilometers

private val trailRoutesJson = Json { ignoreUnknownKeys = true }

/**
 * A whole trail is many times longer than its sections, while different routes sharing a sign, like neighbouring
 * sections or the educational trails of a village, stay within this ratio of each other.
 */
private const val WHOLE_TRAIL_LENGTH_RATIO = 3.0

/**
 * The routes of a tapped trail line, in the tiles' sign order. A route mapped twice with the same jel and ref, like the
 * Kéktúra as a section and as the whole trail, shows only its sections.
 */
fun String.toTrailRoutes(): List<TrailRoute> {
    val entries = try {
        trailRoutesJson.decodeFromString<List<TrailRouteEntry>>(this)
    } catch (exception: SerializationException) {
        Logger.e(exception) { "HikingTrails: Failed to parse the routes property" }
        return emptyList()
    }
    val distinctEntries = entries.distinctBy { it.id }
    val wholeTrailIds = distinctEntries
        .groupBy { entry -> if (entry.jel != null && entry.ref != null) "${entry.jel}|${entry.ref}" else "${entry.id}" }
        .values
        .flatMap { group -> group.wholeTrails() }
        .map { it.id }
        .toSet()
    return distinctEntries
        .filterNot { it.id in wholeTrailIds }
        .map { it.toTrailRoute() }
}

private fun List<TrailRouteEntry>.wholeTrails(): List<TrailRouteEntry> {
    val shortestKm = mapNotNull { it.km }.minOrNull() ?: return emptyList()
    return filter { entry -> entry.km.let { it != null && it >= shortestKm * WHOLE_TRAIL_LENGTH_RATIO } }
}

fun TrailRouteEntry.toTrailRoute(): TrailRoute =
    TrailRoute(
        id = id,
        jel = jel,
        jelSymbol = jel?.let { JelSymbol.fromOsmValue(it) },
        name = name ?: ref ?: jel.orEmpty(),
        length = km?.kilometers,
        continuesAbroad = partial,
    )

/**
 * The formatted [TrailRoute.length], which reaches Swift only as a String: a nullable value class is untyped there.
 */
fun TrailRoute.toLengthText(): String? = length?.let { DistanceFormatter.formatDistance(it) }
