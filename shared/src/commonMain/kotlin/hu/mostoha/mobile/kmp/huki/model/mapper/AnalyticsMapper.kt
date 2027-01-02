package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.analytics.BlueTrail
import hu.mostoha.mobile.kmp.huki.model.analytics.HikeRecommender
import hu.mostoha.mobile.kmp.huki.model.analytics.Layer
import hu.mostoha.mobile.kmp.huki.model.analytics.MyLocationMode
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineAnalyticsLayer
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineDownloadOrigin
import hu.mostoha.mobile.kmp.huki.model.analytics.OfflineLayerOutcome
import hu.mostoha.mobile.kmp.huki.model.analytics.RestoredFeature
import hu.mostoha.mobile.kmp.huki.model.analytics.RouteProfile
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.analytics.SupporterLevel
import hu.mostoha.mobile.kmp.huki.model.analytics.Theme
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.FeatureSession
import hu.mostoha.mobile.kmp.huki.model.domain.HikeRecommendation
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OktType
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerMode
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerProfile
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.model.domain.SupporterState
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode

fun BaseLayer.toLayer(): Layer =
    when (this) {
        BaseLayer.OUTDOORS -> Layer.OUTDOORS
        BaseLayer.CITY -> Layer.CITY
        BaseLayer.SATELLITE -> Layer.SATELLITE
        BaseLayer.TUHU -> Layer.TUHU
        BaseLayer.MAPNIK -> Layer.MAPNIK
        BaseLayer.OPEN_TOPO -> Layer.OPEN_TOPO
    }

fun MyLocationStatus.toMyLocationMode(): MyLocationMode? =
    when (this) {
        MyLocationStatus.Following -> MyLocationMode.FOLLOWING
        MyLocationStatus.FollowingLiveCompass -> MyLocationMode.LIVE_COMPASS
        MyLocationStatus.Default, MyLocationStatus.NotAvailable -> null
    }

fun RoutePlannerProfile.toRouteProfile(): RouteProfile =
    when (this) {
        RoutePlannerProfile.ON_TRAILS -> RouteProfile.ON_TRAILS
        RoutePlannerProfile.SHORTEST_ROUTE -> RouteProfile.SHORTEST_ROUTE
        RoutePlannerProfile.BIKE -> RouteProfile.BIKE
    }

fun ThemeMode.toTheme(): Theme =
    when (this) {
        ThemeMode.SYSTEM -> Theme.SYSTEM
        ThemeMode.LIGHT -> Theme.LIGHT
        ThemeMode.DARK -> Theme.DARK
    }

fun Sheet?.toScreen(): Screen =
    when (this) {
        null -> Screen.MAP
        Sheet.Search -> Screen.SEARCH
        Sheet.Layers -> Screen.LAYERS
        is Sheet.Gpx -> Screen.GPX_DETAILS
        Sheet.PlaceDetails -> Screen.PLACE_DETAILS
        is Sheet.RoutePlanner -> mode.toScreen()
        is Sheet.WhatsNew -> Screen.WHATS_NEW
        Sheet.Discover -> Screen.DISCOVER
        Sheet.Okt -> Screen.OKT
        Sheet.Landscapes -> Screen.LANDSCAPES
        Sheet.MapLabelScale -> Screen.MAP_LABEL_SCALE
        Sheet.HikingLayerSettings -> Screen.HIKING_LAYER_SETTINGS
        is Sheet.HikingTrails -> Screen.HIKING_TRAILS
        is Sheet.OfflineDownload -> Screen.OFFLINE_DOWNLOAD
        is Sheet.OfflineAreaDraw -> Screen.OFFLINE_AREA_DRAW
        Sheet.AiRoutePlanner -> Screen.AI_ROUTE_PLANNER
    }

private fun RoutePlannerMode.toScreen(): Screen =
    when (this) {
        RoutePlannerMode.PLANNER -> Screen.ROUTE_PLANNER
        RoutePlannerMode.ROUND_TRIP_WIZARD -> Screen.ROUND_TRIP_WIZARD
    }

fun OktType.toBlueTrail(): BlueTrail =
    when (this) {
        OktType.OKT -> BlueTrail.OKT
        OktType.RPDDK -> BlueTrail.RPDDK
        OktType.AKT -> BlueTrail.AKT
    }

fun HikeRecommendation.toHikeRecommender(): HikeRecommender =
    when (this) {
        HikeRecommendation.AKTIVKALANDOR -> HikeRecommender.AKTIVKALANDOR
        HikeRecommendation.KIRANDULASTIPPEK -> HikeRecommender.KIRANDULASTIPPEK
        HikeRecommendation.TERMESZETJARO -> HikeRecommender.TERMESZETJARO
    }

fun FeatureSession?.toRestoredFeature(): RestoredFeature =
    when (this) {
        is FeatureSession.Gpx -> RestoredFeature.GPX
        is FeatureSession.Okt -> RestoredFeature.OKT
        is FeatureSession.Landscapes -> RestoredFeature.LANDSCAPES
        is FeatureSession.RoutePlanner -> when (session.mode) {
            RoutePlannerMode.PLANNER -> RestoredFeature.ROUTE_PLANNER
            RoutePlannerMode.ROUND_TRIP_WIZARD -> RestoredFeature.ROUND_TRIP_WIZARD
        }
        null -> RestoredFeature.MAP
    }

fun SupporterState.toSupporterLevel(): SupporterLevel =
    when {
        activeSubscriptions.isNotEmpty() -> SupporterLevel.RECURRING
        oneTimePurchaseCounts.isNotEmpty() -> SupporterLevel.ONE_TIME
        else -> SupporterLevel.NONE
    }

fun OfflineAreaKind.toOfflineDownloadOrigin(): OfflineDownloadOrigin =
    when (this) {
        OfflineAreaKind.GPX -> OfflineDownloadOrigin.GPX
        OfflineAreaKind.MANUAL -> OfflineDownloadOrigin.AREA
    }

/**
 * The receiver is an `OfflineLayer.id`. Variants of a server's layer, e.g. Freemap's large tiles, share its value.
 */
fun String.toOfflineAnalyticsLayer(): OfflineAnalyticsLayer {
    if (startsWith(OfflineLayer.MAPBOX_ID_PREFIX)) return OfflineAnalyticsLayer.MAPBOX
    val layerKey = removePrefix(OfflineLayer.RASTER_ID_PREFIX).removePrefix(OfflineLayer.TILESET_ID_PREFIX)
    return when {
        layerKey == "turistautak" -> OfflineAnalyticsLayer.HIKING
        layerKey.startsWith("freemap") -> OfflineAnalyticsLayer.FREEMAP
        layerKey.contains("cycling") -> OfflineAnalyticsLayer.CYCLING
        layerKey == "tuhu" -> OfflineAnalyticsLayer.TUHU
        layerKey == "opentopo" -> OfflineAnalyticsLayer.OPENTOPO
        else -> OfflineAnalyticsLayer.OTHER
    }
}

fun OfflineLayerProgress.toOfflineLayerOutcome(): OfflineLayerOutcome =
    when (error) {
        OfflineDownloadError.RATE_LIMITED -> OfflineLayerOutcome.RATE_LIMITED
        OfflineDownloadError.REFUSED -> OfflineLayerOutcome.REFUSED
        OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED -> OfflineLayerOutcome.MAPBOX_LIMIT
        OfflineDownloadError.NO_CONNECTION -> OfflineLayerOutcome.NO_CONNECTION
        OfflineDownloadError.DISK_FULL -> OfflineLayerOutcome.DISK_FULL
        OfflineDownloadError.OTHER -> OfflineLayerOutcome.ERROR
        null -> if (isComplete) OfflineLayerOutcome.COMPLETE else OfflineLayerOutcome.INCOMPLETE
    }
