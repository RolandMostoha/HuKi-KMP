package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.GpxDetails
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.util.gpxOfflineSourceReference
import hu.mostoha.mobile.kmp.huki.util.manualOfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.util.manualOfflineSourceReference

/**
 * A track without points (a waypoint-only GPX file) covers its waypoints.
 */
fun GpxDetails.toOfflineDownloadSource(): OfflineDownloadSource.Gpx =
    OfflineDownloadSource.Gpx(
        fileUri = fileUri,
        name = title ?: fileName,
        path = locations.ifEmpty { waypoints.map { it.location } },
    )

/**
 * Null for a GPX area, which is opened from its file, and for unreadable bounds.
 */
fun OfflineArea.toManualOfflineDownloadSource(): OfflineDownloadSource.Manual? {
    if (kind != OfflineAreaKind.MANUAL) return null
    val bounds = manualOfflineAreaBounds(sourceReference) ?: return null
    return OfflineDownloadSource.Manual(name = name, bounds = bounds)
}

fun OfflineDownloadSource.toOfflineAreaGeometry(): OfflineAreaGeometry =
    when (this) {
        is OfflineDownloadSource.Gpx -> OfflineAreaGeometry.Corridor(path, OfflineArea.GPX_CORRIDOR_RADIUS)
        is OfflineDownloadSource.Manual -> OfflineAreaGeometry.Rectangle(bounds)
    }

fun OfflineDownloadSource.toOfflineAreaKind(): OfflineAreaKind =
    when (this) {
        is OfflineDownloadSource.Gpx -> OfflineAreaKind.GPX
        is OfflineDownloadSource.Manual -> OfflineAreaKind.MANUAL
    }

fun OfflineDownloadSource.toOfflineSourceReference(): String =
    when (this) {
        is OfflineDownloadSource.Gpx -> gpxOfflineSourceReference(fileUri)
        is OfflineDownloadSource.Manual -> manualOfflineSourceReference(bounds)
    }
