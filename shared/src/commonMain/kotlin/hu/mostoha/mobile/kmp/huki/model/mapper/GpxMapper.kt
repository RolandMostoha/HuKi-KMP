package hu.mostoha.mobile.kmp.huki.model.mapper

import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.data.GpxMetadataEntry
import hu.mostoha.mobile.kmp.huki.model.domain.GpxDetails
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.model.domain.JelSymbol
import hu.mostoha.mobile.kmp.huki.model.domain.RouteStats
import hu.mostoha.mobile.kmp.huki.model.domain.WaypointType
import hu.mostoha.mobile.kmp.huki.util.toInstantFromIsoOffset
import hu.mostoha.mobile.kmp.huki.util.toIsoOffsetString
import org.maplibre.spatialk.gpx.Document
import org.maplibre.spatialk.units.extensions.inMeters
import org.maplibre.spatialk.units.extensions.meters
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The track `<type>` holds the trail marking as an OSM `jel` value.
 */
fun Document.toJelSymbol(): JelSymbol? =
    tracks.firstNotNullOfOrNull { it.type }?.let { JelSymbol.fromOsmValue(it.trim()) }

fun GpxDetails.toGpxFileItem(
    trackId: String,
    lastModified: Instant,
    lastOpened: Instant?,
    landscapeId: String? = null,
): GpxFileItem {
    val origin = GpxOrigin.fromPath(fileUri)
    return GpxFileItem(
        fileName = fileName,
        fileUri = fileUri,
        trackId = trackId,
        title = title,
        totalDistance = totalDistance,
        travelTime = travelTime,
        incline = incline,
        decline = decline,
        lastModified = lastModified,
        lastOpened = lastOpened,
        origin = origin,
        landscapeId = landscapeId,
        isReplannable = isHukiAuthored || origin == GpxOrigin.ROUTE_PLANNER,
        isRoundTrip = waypoints.any { it.type == WaypointType.ROUND_TRIP },
    )
}

fun GpxDetails.toRouteStats(): RouteStats =
    RouteStats(
        travelTime = travelTime,
        distance = totalDistance,
        incline = incline,
        decline = decline,
    )

fun GpxDetails.toMetadataEntry(trackId: String, lastModified: Instant, openedAt: Instant): GpxMetadataEntry =
    GpxMetadataEntry(
        trackId = trackId,
        lastOpened = openedAt.toIsoOffsetString(),
        lastModified = lastModified.toIsoOffsetString(),
        fileName = fileName,
        title = title,
        distanceMeters = totalDistance.inMeters,
        travelTimeSeconds = travelTime.inWholeSeconds,
        incline = incline,
        decline = decline,
    )

fun GpxMetadataEntry.toGpxFileItem(fileUri: String): GpxFileItem? {
    val openedAt = lastOpened.toInstantFromIsoOffset() ?: return null
    return GpxFileItem(
        fileName = fileName,
        fileUri = fileUri,
        trackId = trackId,
        title = title,
        totalDistance = distanceMeters.meters,
        travelTime = travelTimeSeconds.seconds,
        incline = incline,
        decline = decline,
        lastModified = lastModified.toInstantFromIsoOffset() ?: openedAt,
        lastOpened = openedAt,
        origin = GpxOrigin.fromPath(fileUri),
    )
}

fun GpxOrigin.toLabel(): StringResource =
    when (this) {
        GpxOrigin.EXTERNAL -> SharedRes.strings.gpx_collection_origin_external
        GpxOrigin.ROUTE_PLANNER -> SharedRes.strings.gpx_collection_origin_route_planner
        GpxOrigin.BUNDLED -> SharedRes.strings.gpx_collection_origin_bundled
    }

fun GpxOrigin.toShortLabel(): StringResource =
    when (this) {
        GpxOrigin.EXTERNAL -> SharedRes.strings.gpx_collection_origin_external_short
        GpxOrigin.ROUTE_PLANNER -> SharedRes.strings.gpx_collection_origin_route_planner_short
        GpxOrigin.BUNDLED -> SharedRes.strings.gpx_collection_origin_bundled_short
    }
