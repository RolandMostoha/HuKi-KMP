package hu.mostoha.mobile.kmp.huki.model.analytics

import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant
import hu.mostoha.mobile.kmp.huki.model.domain.GpxCollectionSortMode
import hu.mostoha.mobile.kmp.huki.model.domain.Licence
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.SupportAnimal
import hu.mostoha.mobile.kmp.huki.model.domain.SupportSection

/**
 * Analytics event, following the Google Analytics way of sending a [name] and optional [params].
 *
 * Convention: low-cardinality, enumerable variants are flattened into the event [name]
 * (e.g. `layer_selected_satellite`) so they are filterable by event name with no console setup.
 * Reserve [params] for high-cardinality or continuous values (distances, counts, free identifiers).
 */
sealed interface AnalyticsEvent {
    val name: String
    val params: Map<String, String> get() = emptyMap()

    /**
     * Sent as numbers, so GA4 can register them as custom metrics and sum them.
     */
    val metrics: Map<String, Long> get() = emptyMap()

    data object SearchOpened : AnalyticsEvent {
        override val name = "search_opened"
    }

    data object SearchFailed : AnalyticsEvent {
        override val name = "search_failed"
    }

    data object SearchRateLimited : AnalyticsEvent {
        override val name = "search_rate_limited"
    }

    data object SearchNoInternet : AnalyticsEvent {
        override val name = "search_no_internet"
    }

    data object SearchTimeout : AnalyticsEvent {
        override val name = "search_timeout"
    }

    data object SearchBadRequest : AnalyticsEvent {
        override val name = "search_bad_request"
    }

    data object SearchServerError : AnalyticsEvent {
        override val name = "search_server_error"
    }

    data object SearchSerializationError : AnalyticsEvent {
        override val name = "search_serialization_error"
    }

    data object SearchEmpty : AnalyticsEvent {
        override val name = "search_empty"
    }

    data object SearchPlaceSelected : AnalyticsEvent {
        override val name = "search_place_selected"
    }

    data object SearchPlaceHistorySelected : AnalyticsEvent {
        override val name = "search_place_history_selected"
    }

    data class SearchSeeAllClicked(val section: SearchSection) : AnalyticsEvent {
        override val name = "search_see_all_${section.value}"
    }

    data object HistoryPlaceSelected : AnalyticsEvent {
        override val name = "history_place_selected"
    }

    data object HistoryGpxSelected : AnalyticsEvent {
        override val name = "history_gpx_selected"
    }

    data class DestinationSelected(val destinationId: String) : AnalyticsEvent {
        override val name = "destination_selected"
        override val params = mapOf("selected_destination" to destinationId)
    }

    data class SearchDestinationSelected(val destinationId: String) : AnalyticsEvent {
        override val name = "search_destination_selected"
        override val params = mapOf("selected_destination" to destinationId)
    }

    data class ScreenView(val screen: Screen) : AnalyticsEvent {
        override val name = "screen_view"
        override val params = mapOf("screen_name" to screen.value)
    }

    data class LayerSelected(val layer: Layer) : AnalyticsEvent {
        override val name = "layer_selected_${layer.value}"
    }

    data class MyLocationFollowed(val mode: MyLocationMode) : AnalyticsEvent {
        override val name = "my_location_${mode.value}"
    }

    data object LocationPermissionGranted : AnalyticsEvent {
        override val name = "location_permission_granted"
    }

    data class LocationPermissionDenied(val deniedAlways: Boolean) : AnalyticsEvent {
        override val name = if (deniedAlways) "location_permission_denied_always" else "location_permission_denied"
    }

    data class GpxImported(val gpxSource: GpxSource) : AnalyticsEvent {
        override val name = "gpx_imported_${gpxSource.value}"
    }

    data object GpxImportFailed : AnalyticsEvent {
        override val name = "gpx_import_failed"
    }

    data object GpxNavigationStarted : AnalyticsEvent {
        override val name = "gpx_navigation_started"
    }

    data object GpxMapsNavigationOpened : AnalyticsEvent {
        override val name = "gpx_maps_navigation_opened"
    }

    data object GpxRouteVisibilityToggled : AnalyticsEvent {
        override val name = "gpx_route_visibility_toggled"
    }

    data object GpxDistancesToggled : AnalyticsEvent {
        override val name = "gpx_distances_toggled"
    }

    data object GpxSlopeColorsToggled : AnalyticsEvent {
        override val name = "gpx_slope_colors_toggled"
    }

    data object GpxDirectionReversed : AnalyticsEvent {
        override val name = "gpx_direction_reversed"
    }

    data object GpxOverviewClicked : AnalyticsEvent {
        override val name = "gpx_overview_clicked"
    }

    data object GpxClosed : AnalyticsEvent {
        override val name = "gpx_closed"
    }

    data object GpxLayerMenuOpened : AnalyticsEvent {
        override val name = "gpx_layer_menu_opened"
    }

    data object GpxLayerMenuFileSelected : AnalyticsEvent {
        override val name = "gpx_layer_menu_file_selected"
    }

    data object GpxLayerMenuShowAllClicked : AnalyticsEvent {
        override val name = "gpx_layer_menu_show_all_clicked"
    }

    data object GpxLayerMenuImportClicked : AnalyticsEvent {
        override val name = "gpx_layer_menu_import_clicked"
    }

    data object GpxLayerRemoved : AnalyticsEvent {
        override val name = "gpx_layer_removed"
    }

    data object GpxRenamed : AnalyticsEvent {
        override val name = "gpx_renamed"
    }

    data object GpxDeleted : AnalyticsEvent {
        override val name = "gpx_deleted"
    }

    data object OfflineAreaOpened : AnalyticsEvent {
        override val name = "offline_area_opened"
    }

    data object OfflineAreaDeleted : AnalyticsEvent {
        override val name = "offline_area_deleted"
    }

    data object OfflineAreaRefreshed : AnalyticsEvent {
        override val name = "offline_area_refreshed"
    }

    data object OfflineAreaRenamed : AnalyticsEvent {
        override val name = "offline_area_renamed"
    }

    data object OfflineAreasAllDeleted : AnalyticsEvent {
        override val name = "offline_areas_all_deleted"
    }

    data object OfflineAreaDrawFromList : AnalyticsEvent {
        override val name = "offline_area_draw_from_list"
    }

    data object OfflineAreaDrawFromPlace : AnalyticsEvent {
        override val name = "offline_area_draw_from_place"
    }

    data object OfflineAreaDrawDownloadStarted : AnalyticsEvent {
        override val name = "offline_area_draw_download_started"
    }

    data object OfflineDownloadPaused : AnalyticsEvent {
        override val name = "offline_download_paused"
    }

    data object OfflineDownloadResumed : AnalyticsEvent {
        override val name = "offline_download_resumed"
    }

    data class OfflineDownloadFinished(
        val outcome: OfflineDownloadOutcome,
        val origin: OfflineDownloadOrigin,
        val sizeMegabytes: Long,
        val durationSeconds: Long,
        val failedTiles: Long,
    ) : AnalyticsEvent {
        override val name = "offline_download_${outcome.value}_${origin.value}"
        override val metrics = mapOf(
            "size_mb" to sizeMegabytes,
            "duration_s" to durationSeconds,
            "failed_tiles" to failedTiles,
        )
    }

    /**
     * For Mapbox, [tiles] and [failedTiles] count tile packs.
     */
    data class OfflineLayerFinished(
        val layer: OfflineAnalyticsLayer,
        val outcome: OfflineLayerOutcome,
        val tiles: Long,
        val failedTiles: Long,
    ) : AnalyticsEvent {
        override val name = "offline_layer_${layer.value}_${outcome.value}"
        override val metrics = mapOf("tiles" to tiles, "failed_tiles" to failedTiles)
    }

    data class OfflineLimitReached(val limit: OfflineLimitHit) : AnalyticsEvent {
        override val name = "offline_limit_hit_${limit.value}"
    }

    data object GpxReplanClicked : AnalyticsEvent {
        override val name = "gpx_replan_clicked"
    }

    data object GpxReplanFailed : AnalyticsEvent {
        override val name = "gpx_replan_failed"
    }

    data class GpxShared(val source: GpxShareSource) : AnalyticsEvent {
        override val name = "gpx_shared_${source.value}"
    }

    data class GpxCollectionSorted(val sortMode: GpxCollectionSortMode) : AnalyticsEvent {
        override val name = "gpx_collection_sorted_${sortMode.value}"
    }

    data class PlaceDetailsOpened(val source: PlaceDetailsSource) : AnalyticsEvent {
        override val name = "place_details_opened_${source.value}"
    }

    data object PlaceDetailsUnresolved : AnalyticsEvent {
        override val name = "place_details_unresolved"
    }

    data object LocationLinkUnsupported : AnalyticsEvent {
        override val name = "location_link_unsupported"
    }

    data object PlaceDetailsClosed : AnalyticsEvent {
        override val name = "place_details_closed"
    }

    data object PlaceDetailsMapsNavigationOpened : AnalyticsEvent {
        override val name = "place_details_maps_navigation_opened"
    }

    data object PlaceDetailsRoutePlanClicked : AnalyticsEvent {
        override val name = "place_details_route_plan_clicked"
    }

    data object MenuRoutePlanClicked : AnalyticsEvent {
        override val name = "menu_route_plan_clicked"
    }

    data class RoutePlanCreated(val routeProfile: RouteProfile) : AnalyticsEvent {
        override val name = "route_plan_created_${routeProfile.value}"
    }

    data class RoutePlanSaved(val routeProfile: RouteProfile) : AnalyticsEvent {
        override val name = "route_plan_saved_${routeProfile.value}"
    }

    data object RoutePlanSaveFailed : AnalyticsEvent {
        override val name = "route_plan_save_failed"
    }

    data object RoutePlanFailed : AnalyticsEvent {
        override val name = "route_plan_failed"
    }

    data object MenuRoundTripWizardClicked : AnalyticsEvent {
        override val name = "menu_round_trip_wizard_clicked"
    }

    data object MenuAiRoutePlannerClicked : AnalyticsEvent {
        override val name = "menu_ai_route_planner_clicked"
    }

    data class AiRoutePlannerAssistantOpened(
        val assistant: AiAssistant,
        val isWeb: Boolean,
    ) : AnalyticsEvent {
        override val name = "ai_route_planner_opened_${assistant.value}" + if (isWeb) "_web" else ""
    }

    data object AiRoutePlannerPromptCopied : AnalyticsEvent {
        override val name = "ai_route_planner_prompt_copied"
    }

    data class RouteLinkOpened(val source: RouteLinkSource) : AnalyticsEvent {
        override val name = "route_link_opened_${source.value}"
    }

    data object RouteLinkImportMissing : AnalyticsEvent {
        override val name = "route_link_import_missing"
    }

    data class RoundTripCreated(val routeProfile: RouteProfile) : AnalyticsEvent {
        override val name = "round_trip_created_${routeProfile.value}"
    }

    data class RoundTripSaved(val routeProfile: RouteProfile) : AnalyticsEvent {
        override val name = "round_trip_saved_${routeProfile.value}"
    }

    data object RoundTripRegenerated : AnalyticsEvent {
        override val name = "round_trip_regenerated"
    }

    data class RoundTripDistanceChanged(val distanceKm: Int) : AnalyticsEvent {
        override val name = "round_trip_distance_changed"
        override val params = mapOf("distance_km" to distanceKm.toString())
    }

    data object RoundTripFailed : AnalyticsEvent {
        override val name = "round_trip_failed"
    }

    data object RoutePlanNoInternet : AnalyticsEvent {
        override val name = "route_plan_no_internet"
    }

    data object RoutePlanDailyLimitReached : AnalyticsEvent {
        override val name = "route_plan_daily_limit_reached"
    }

    data object RoutingGraphhopperReserveReached : AnalyticsEvent {
        override val name = "routing_gh_reserve_reached"
    }

    data object RoutingGraphhopperLimitHit : AnalyticsEvent {
        override val name = "routing_gh_limit_hit"
    }

    data object RoutingHukiServed : AnalyticsEvent {
        override val name = "routing_huki_served"
    }

    data object RoutingHukiFailed : AnalyticsEvent {
        override val name = "routing_huki_failed"
    }

    data object RoutingGraphhopperAfterHukiFailure : AnalyticsEvent {
        override val name = "routing_gh_after_huki_failure"
    }

    data object RoutePlanStopMoveClicked : AnalyticsEvent {
        override val name = "route_plan_stop_move_clicked"
    }

    data object RoutePlanStopDragged : AnalyticsEvent {
        override val name = "route_plan_stop_dragged"
    }

    data object RoutePlanMoveHintDismissed : AnalyticsEvent {
        override val name = "route_plan_move_hint_dismissed"
    }

    data object RoutePlanStopReplaceClicked : AnalyticsEvent {
        override val name = "route_plan_stop_replace_clicked"
    }

    data object RoutePlanStopRenameClicked : AnalyticsEvent {
        override val name = "route_plan_stop_rename_clicked"
    }

    data object RoutePlanStopRenamed : AnalyticsEvent {
        override val name = "route_plan_stop_renamed"
    }

    data object RoutePlanStopSelected : AnalyticsEvent {
        override val name = "route_plan_stop_selected"
    }

    data object RoutePlanStopMarkerClicked : AnalyticsEvent {
        override val name = "route_plan_stop_marker_clicked"
    }

    data object RoutePlanEmptyStopAdded : AnalyticsEvent {
        override val name = "route_plan_empty_stop_added"
    }

    data object RoutePlanAddStopFromSearchClicked : AnalyticsEvent {
        override val name = "route_plan_add_stop_from_search_clicked"
    }

    data object RoutePlanStopAddedFromSearch : AnalyticsEvent {
        override val name = "route_plan_stop_added_from_search"
    }

    data object RoutePlanMyLocationAdded : AnalyticsEvent {
        override val name = "route_plan_my_location_added"
    }

    data object RoutePlanPickOnMapClicked : AnalyticsEvent {
        override val name = "route_plan_pick_on_map_clicked"
    }

    data object RoutePlanWaypointLongTapped : AnalyticsEvent {
        override val name = "route_plan_waypoint_long_tapped"
    }

    data object RoutePlanWaypointRemoved : AnalyticsEvent {
        override val name = "route_plan_waypoint_removed"
    }

    data object RoutePlanLongPressHintDismissed : AnalyticsEvent {
        override val name = "route_plan_long_press_hint_dismissed"
    }

    data class HikeRecommendationSelected(val recommender: HikeRecommender) : AnalyticsEvent {
        override val name = "hike_recommendation_${recommender.value}"
    }

    data object HikeRecommendationsInfoOpened : AnalyticsEvent {
        override val name = "hike_recommendations_info_opened"
    }

    data object HikeRecommendationsGpxGuideClicked : AnalyticsEvent {
        override val name = "hike_recommendations_gpx_guide_clicked"
    }

    data object DiscoverBrowseDestinationsClicked : AnalyticsEvent {
        override val name = "discover_browse_destinations_clicked"
    }

    data class OktOpened(val trail: BlueTrail) : AnalyticsEvent {
        override val name = "okt_opened_${trail.value}"
    }

    data object OktLoadFailed : AnalyticsEvent {
        override val name = "okt_load_failed"
    }

    data class OktSectionSelected(val sectionId: String) : AnalyticsEvent {
        override val name = "okt_section_selected"
        override val params = mapOf("okt_section" to sectionId)
    }

    data class OktSectionStarted(val sectionId: String) : AnalyticsEvent {
        override val name = "okt_section_started"
        override val params = mapOf("okt_section" to sectionId)
    }

    data class OktSectionReversed(val sectionId: String) : AnalyticsEvent {
        override val name = "okt_section_reversed"
        override val params = mapOf("okt_section" to sectionId)
    }

    data class OktSectionLinkClicked(val sectionId: String) : AnalyticsEvent {
        override val name = "okt_section_link_clicked"
        override val params = mapOf("okt_section" to sectionId)
    }

    data object OktStampClicked : AnalyticsEvent {
        override val name = "okt_stamp_clicked"
    }

    data object OktLineClicked : AnalyticsEvent {
        override val name = "okt_line_clicked"
    }

    data object OktInfoClicked : AnalyticsEvent {
        override val name = "okt_info_clicked"
    }

    data object OktClosed : AnalyticsEvent {
        override val name = "okt_closed"
    }

    data object LandscapesOpened : AnalyticsEvent {
        override val name = "landscapes_opened"
    }

    data class LandscapeSelected(val landscapeId: String) : AnalyticsEvent {
        override val name = "landscape_selected"
        override val params = mapOf("selected_landscape" to landscapeId)
    }

    data class LandscapesDestinationClicked(val destinationId: String) : AnalyticsEvent {
        override val name = "landscapes_destination_clicked"
        override val params = mapOf("selected_destination" to destinationId)
    }

    data class DestinationEduTrailOpened(val destinationId: String) : AnalyticsEvent {
        override val name = "destination_edutrail_opened"
        override val params = mapOf("selected_destination" to destinationId)
    }

    data class DestinationWebsiteOpened(val destinationId: String) : AnalyticsEvent {
        override val name = "destination_website_opened"
        override val params = mapOf("selected_destination" to destinationId)
    }

    data object CategoriesOpened : AnalyticsEvent {
        override val name = "categories_opened"
    }

    data class CategorySelected(val categoryId: String) : AnalyticsEvent {
        override val name = "category_selected"
        override val params = mapOf("selected_category" to categoryId)
    }

    data class MenuLinkClicked(val link: MenuLink) : AnalyticsEvent {
        override val name = "menu_link_${link.value}"
    }

    data object SettingsMapCacheCleared : AnalyticsEvent {
        override val name = "settings_map_cache_cleared"
    }

    data object SettingsZoomControlsToggled : AnalyticsEvent {
        override val name = "settings_zoom_controls_toggled"
    }

    data object SettingsMapRotationToggled : AnalyticsEvent {
        override val name = "settings_map_rotation_toggled"
    }

    data object SettingsGpxDistancesToggled : AnalyticsEvent {
        override val name = "settings_gpx_distances_toggled"
    }

    data object SettingsGpxSlopeColorsToggled : AnalyticsEvent {
        override val name = "settings_gpx_slope_colors_toggled"
    }

    data class SettingsShowOnLockScreenToggled(val enabled: Boolean) : AnalyticsEvent {
        override val name = "settings_show_on_lock_screen_${if (enabled) "enabled" else "disabled"}"
    }

    data class SettingsThemeSelected(val theme: Theme) : AnalyticsEvent {
        override val name = "settings_theme_selected_${theme.value}"
    }

    data object SettingsMapLabelScaleClicked : AnalyticsEvent {
        override val name = "settings_map_label_scale_clicked"
    }

    data object SettingsHikingLayerSettingsClicked : AnalyticsEvent {
        override val name = "settings_hiking_layer_settings_clicked"
    }

    data class MapLabelScaleSelected(val percent: Int) : AnalyticsEvent {
        override val name = "map_label_scale_$percent"
    }

    data class LicenceClicked(val licence: Licence) : AnalyticsEvent {
        override val name = "licence_clicked_${licence.name.lowercase()}"
    }

    data class MapTileScaleSelected(val tileScale: MapTileScale) : AnalyticsEvent {
        override val name = "map_tile_scale_${tileScale.name.lowercase()}"
    }

    data class HikingLineWidthSelected(val percent: Int) : AnalyticsEvent {
        override val name = "hiking_line_width_$percent"
    }

    data class HikingSignSizeSelected(val percent: Int) : AnalyticsEvent {
        override val name = "hiking_sign_size_$percent"
    }

    data class HikingColorByJelChanged(val enabled: Boolean) : AnalyticsEvent {
        override val name = if (enabled) "hiking_color_by_jel_on" else "hiking_color_by_jel_off"
    }

    data class HikingMtbRoutesChanged(val visible: Boolean) : AnalyticsEvent {
        override val name = if (visible) "hiking_mtb_routes_on" else "hiking_mtb_routes_off"
    }

    data object HikingTrailClicked : AnalyticsEvent {
        override val name = "hiking_trail_clicked"
    }

    data object HikingTrailRouteClicked : AnalyticsEvent {
        override val name = "hiking_trail_route_clicked"
    }

    data object HikingTrailSymbolClicked : AnalyticsEvent {
        override val name = "hiking_trail_symbol_clicked"
    }

    data class SessionRestored(val feature: RestoredFeature) : AnalyticsEvent {
        override val name = "session_restored_${feature.value}"
    }

    data class SupportPurchaseStarted(val animal: SupportAnimal) : AnalyticsEvent {
        override val name = "support_purchase_started_${animal.name.lowercase()}"
    }

    data class SupportPurchaseCompleted(val animal: SupportAnimal) : AnalyticsEvent {
        override val name = "support_purchase_completed_${animal.name.lowercase()}"
    }

    data class SupportPurchaseScheduled(val animal: SupportAnimal) : AnalyticsEvent {
        override val name = "support_purchase_scheduled_${animal.name.lowercase()}"
    }

    data class SupportPurchaseCancelled(val animal: SupportAnimal) : AnalyticsEvent {
        override val name = "support_purchase_cancelled_${animal.name.lowercase()}"
    }

    data object SupportPurchasePending : AnalyticsEvent {
        override val name = "support_purchase_pending"
    }

    data object SupportPurchaseFailed : AnalyticsEvent {
        override val name = "support_purchase_failed"
    }

    data class SupportSectionOpened(val section: SupportSection) : AnalyticsEvent {
        override val name = "support_section_opened_${section.name.lowercase()}"
    }

    data object SearchBarSupportClicked : AnalyticsEvent {
        override val name = "search_bar_support_clicked"
    }

    data object SupportPricesUnavailable : AnalyticsEvent {
        override val name = "support_prices_unavailable"
    }

    data object SupportManageSubscriptionsClicked : AnalyticsEvent {
        override val name = "support_manage_subscriptions_clicked"
    }

    data object SupportRestoreClicked : AnalyticsEvent {
        override val name = "support_restore_clicked"
    }

    data object SupportRestoreCompleted : AnalyticsEvent {
        override val name = "support_restore_completed"
    }

    data object SupportRestoreNothingToRestore : AnalyticsEvent {
        override val name = "support_restore_nothing_to_restore"
    }

    data object SupportRestoreFailed : AnalyticsEvent {
        override val name = "support_restore_failed"
    }
}
