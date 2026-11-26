package hu.mostoha.mobile.kmp.huki.model.domain

import hu.mostoha.mobile.kmp.huki.model.domain.WhatsNew as WhatsNewModel

sealed class Sheet {
    /**
     * Search is expanded to a full-screen Standard Sheet.
     */
    data object Search : Sheet()

    /**
     * Layers Modal Sheet is shown.
     */
    data object Layers : Sheet()

    /**
     * GPX Details Standard Sheet is shown.
     */
    data class Gpx(val gpxDetails: GpxDetails) : Sheet()

    /**
     * Place Details Standard Sheet is shown.
     */
    data object PlaceDetails : Sheet()

    /**
     * Route Planner Standard Sheet is shown.
     */
    data class RoutePlanner(
        val stops: List<RoutePlannerWaypoint> = emptyList(),
        val restored: RoutePlannerSession? = null,
        val mode: RoutePlannerMode = RoutePlannerMode.PLANNER,
    ) : Sheet()

    /**
     * WhatsNew Modal Sheet is shown after the app is updated.
     */
    data class WhatsNew(val whatsNew: WhatsNewModel) : Sheet()

    /**
     * Discover Modal Sheet is shown.
     */
    data object Discover : Sheet()

    /**
     * OKT Standard Sheet is shown with the sections of the Blue Trail.
     */
    data object Okt : Sheet()

    /**
     * Landscapes Standard Sheet is shown with the landscapes and their destinations.
     */
    data object Landscapes : Sheet()

    /**
     * Map Label Scale Modal Sheet is shown above the live map.
     */
    data object MapLabelScale : Sheet()

    /**
     * Hiking Layer Settings Modal Sheet is shown above the live map, opened from the Map Label Scale Sheet.
     */
    data object HikingLayerSettings : Sheet()

    /**
     * Hiking Trails Sheet is shown with the routes of a tapped hiking layer line, [selectedRouteId] highlighted.
     */
    data class HikingTrails(
        val routes: List<TrailRoute>,
        val selectedRouteId: Long? = null,
    ) : Sheet()

    /**
     * The map is framed for a hand-drawn offline area: [name] is the place's it is drawn around.
     * Its [highlight] replaces the frame once the download starts.
     */
    data class OfflineAreaDraw(
        val name: String?,
        val highlight: OfflineAreaHighlight? = null,
    ) : Sheet()

    /**
     * Offline Download Modal Sheet is shown above the map, which highlights the area once it is traced.
     */
    data class OfflineDownload(
        val source: OfflineDownloadSource,
        val highlight: OfflineAreaHighlight? = null,
    ) : Sheet()

    /**
     * AI Route Planner Modal Sheet is shown expanded above the map.
     */
    data object AiRoutePlanner : Sheet()
}

fun Sheet.isStandard(): Boolean =
    this is Sheet.Gpx ||
        this is Sheet.Search ||
        this is Sheet.PlaceDetails ||
        this is Sheet.RoutePlanner ||
        this is Sheet.Okt ||
        this is Sheet.Landscapes ||
        this is Sheet.HikingTrails

fun Sheet.isModal(): Boolean =
    this is Sheet.Layers ||
        this is Sheet.WhatsNew ||
        this is Sheet.Discover ||
        this is Sheet.MapLabelScale ||
        this is Sheet.HikingLayerSettings ||
        this is Sheet.OfflineDownload ||
        this is Sheet.AiRoutePlanner
