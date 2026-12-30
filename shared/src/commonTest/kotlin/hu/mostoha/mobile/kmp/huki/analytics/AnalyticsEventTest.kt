package hu.mostoha.mobile.kmp.huki.analytics

import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxSource
import hu.mostoha.mobile.kmp.huki.model.analytics.HikeRecommender
import hu.mostoha.mobile.kmp.huki.model.analytics.Layer
import hu.mostoha.mobile.kmp.huki.model.analytics.MenuLink
import hu.mostoha.mobile.kmp.huki.model.analytics.MyLocationMode
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.analytics.SearchSection
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AnalyticsEventTest {

    @Test
    fun `Given analytics event - When read - Then it has expected name and params`() {
        testCases().forEach { testCase ->
            testCase.event.name shouldBe testCase.name
            testCase.event.params shouldBe testCase.params
        }
    }

    @Test
    fun `Given analytics event - When read - Then name and params obey Firebase limits`() {
        testCases().forEach { testCase ->
            val event = testCase.event
            (event.name.length <= EVENT_NAME_MAX_LENGTH) shouldBe true
            event.params.all { (key, value) ->
                key.length <= PARAM_NAME_MAX_LENGTH && value.length <= PARAM_VALUE_MAX_LENGTH
            } shouldBe true
        }
    }

    companion object {
        private const val EVENT_NAME_MAX_LENGTH = 40
        private const val PARAM_NAME_MAX_LENGTH = 40
        private const val PARAM_VALUE_MAX_LENGTH = 100

        fun testCases() =
            listOf(
                TestCase(AnalyticsEvent.SearchOpened, "search_opened", emptyMap()),
                TestCase(AnalyticsEvent.SearchFailed, "search_failed", emptyMap()),
                TestCase(AnalyticsEvent.SearchEmpty, "search_empty", emptyMap()),
                TestCase(AnalyticsEvent.SearchRateLimited, "search_rate_limited", emptyMap()),
                TestCase(AnalyticsEvent.SearchNoInternet, "search_no_internet", emptyMap()),
                TestCase(AnalyticsEvent.SearchTimeout, "search_timeout", emptyMap()),
                TestCase(AnalyticsEvent.SearchBadRequest, "search_bad_request", emptyMap()),
                TestCase(AnalyticsEvent.SearchServerError, "search_server_error", emptyMap()),
                TestCase(
                    AnalyticsEvent.SearchSerializationError,
                    "search_serialization_error",
                    emptyMap(),
                ),
                TestCase(AnalyticsEvent.SearchPlaceSelected, "search_place_selected", emptyMap()),
                TestCase(
                    AnalyticsEvent.SearchPlaceHistorySelected,
                    "search_place_history_selected",
                    emptyMap(),
                ),
                TestCase(AnalyticsEvent.SearchSeeAllClicked(SearchSection.PLACES), "search_see_all_places", emptyMap()),
                TestCase(AnalyticsEvent.SearchSeeAllClicked(SearchSection.GPX), "search_see_all_gpx", emptyMap()),
                TestCase(
                    AnalyticsEvent.SearchSeeAllClicked(SearchSection.DESTINATIONS),
                    "search_see_all_destinations",
                    emptyMap(),
                ),
                TestCase(AnalyticsEvent.HistoryPlaceSelected, "history_place_selected", emptyMap()),
                TestCase(AnalyticsEvent.HistoryGpxSelected, "history_gpx_selected", emptyMap()),
                TestCase(
                    AnalyticsEvent.DestinationSelected("pilisszentkereszt_dobogoko"),
                    "destination_selected",
                    mapOf("selected_destination" to "pilisszentkereszt_dobogoko"),
                ),
                TestCase(
                    AnalyticsEvent.SearchDestinationSelected("pilisszentkereszt_dobogoko"),
                    "search_destination_selected",
                    mapOf("selected_destination" to "pilisszentkereszt_dobogoko"),
                ),
                TestCase(
                    AnalyticsEvent.DestinationWebsiteOpened("zselic_csillagpark"),
                    "destination_website_opened",
                    mapOf("selected_destination" to "zselic_csillagpark"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.MAP),
                    "screen_view",
                    mapOf("screen_name" to "map"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.SEARCH),
                    "screen_view",
                    mapOf("screen_name" to "search"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.LAYERS),
                    "screen_view",
                    mapOf("screen_name" to "layers"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.GPX_DETAILS),
                    "screen_view",
                    mapOf("screen_name" to "gpx_details"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.WHATS_NEW),
                    "screen_view",
                    mapOf("screen_name" to "whats_new"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.MENU),
                    "screen_view",
                    mapOf("screen_name" to "menu"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.SETTINGS),
                    "screen_view",
                    mapOf("screen_name" to "settings"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.DESTINATIONS),
                    "screen_view",
                    mapOf("screen_name" to "destinations"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.GPX_HISTORY),
                    "screen_view",
                    mapOf("screen_name" to "gpx_history"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.GPX_GUIDE),
                    "screen_view",
                    mapOf("screen_name" to "gpx_guide"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.OFFLINE_GUIDE),
                    "screen_view",
                    mapOf("screen_name" to "offline_guide"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.PLACE_HISTORY),
                    "screen_view",
                    mapOf("screen_name" to "place_history"),
                ),
                TestCase(
                    AnalyticsEvent.ScreenView(Screen.LOCATION_IQ),
                    "screen_view",
                    mapOf("screen_name" to "location_iq"),
                ),
                TestCase(AnalyticsEvent.LayerSelected(Layer.OUTDOORS), "layer_selected_outdoors", emptyMap()),
                TestCase(AnalyticsEvent.LayerSelected(Layer.CITY), "layer_selected_city", emptyMap()),
                TestCase(AnalyticsEvent.LayerSelected(Layer.SATELLITE), "layer_selected_satellite", emptyMap()),
                TestCase(AnalyticsEvent.LayerSelected(Layer.HIKING), "layer_selected_hiking", emptyMap()),
                TestCase(AnalyticsEvent.MyLocationFollowed(MyLocationMode.FOLLOWING), "my_location_following", emptyMap()),
                TestCase(
                    AnalyticsEvent.MyLocationFollowed(MyLocationMode.LIVE_COMPASS),
                    "my_location_live_compass",
                    emptyMap(),
                ),
                TestCase(AnalyticsEvent.GpxImported(GpxSource.FILES), "gpx_imported_files", emptyMap()),
                TestCase(AnalyticsEvent.GpxImported(GpxSource.LAYERS), "gpx_imported_layers", emptyMap()),
                TestCase(AnalyticsEvent.GpxImportFailed, "gpx_import_failed", emptyMap()),
                TestCase(AnalyticsEvent.GpxNavigationStarted, "gpx_navigation_started", emptyMap()),
                TestCase(AnalyticsEvent.GpxMapsNavigationOpened, "gpx_maps_navigation_opened", emptyMap()),
                TestCase(
                    AnalyticsEvent.GpxRouteVisibilityToggled,
                    "gpx_route_visibility_toggled",
                    emptyMap(),
                ),
                TestCase(AnalyticsEvent.GpxDistancesToggled, "gpx_distances_toggled", emptyMap()),
                TestCase(AnalyticsEvent.GpxOverviewClicked, "gpx_overview_clicked", emptyMap()),
                TestCase(AnalyticsEvent.GpxClosed, "gpx_closed", emptyMap()),
                TestCase(AnalyticsEvent.GpxRenamed, "gpx_renamed", emptyMap()),
                TestCase(AnalyticsEvent.GpxDeleted, "gpx_deleted", emptyMap()),
                TestCase(
                    AnalyticsEvent.HikeRecommendationSelected(HikeRecommender.AKTIVKALANDOR),
                    "hike_recommendation_aktivkalandor",
                    emptyMap(),
                ),
                TestCase(
                    AnalyticsEvent.HikeRecommendationSelected(HikeRecommender.KIRANDULASTIPPEK),
                    "hike_recommendation_kirandulastippek",
                    emptyMap(),
                ),
                TestCase(
                    AnalyticsEvent.HikeRecommendationSelected(HikeRecommender.TERMESZETJARO),
                    "hike_recommendation_termeszetjaro",
                    emptyMap(),
                ),
                TestCase(
                    AnalyticsEvent.HikeRecommendationsInfoOpened,
                    "hike_recommendations_info_opened",
                    emptyMap(),
                ),
                TestCase(
                    AnalyticsEvent.HikeRecommendationsGpxGuideClicked,
                    "hike_recommendations_gpx_guide_clicked",
                    emptyMap(),
                ),
                TestCase(
                    AnalyticsEvent.DiscoverBrowseDestinationsClicked,
                    "discover_browse_destinations_clicked",
                    emptyMap(),
                ),
                TestCase(AnalyticsEvent.MenuLinkClicked(MenuLink.EMAIL), "menu_link_email", emptyMap()),
                TestCase(AnalyticsEvent.MenuLinkClicked(MenuLink.FACEBOOK), "menu_link_facebook", emptyMap()),
                TestCase(AnalyticsEvent.MenuLinkClicked(MenuLink.GITHUB), "menu_link_github", emptyMap()),
                TestCase(AnalyticsEvent.RoutingGraphhopperReserveReached, "routing_gh_reserve_reached", emptyMap()),
                TestCase(AnalyticsEvent.RoutingGraphhopperLimitHit, "routing_gh_limit_hit", emptyMap()),
                TestCase(AnalyticsEvent.RoutingHukiServed, "routing_huki_served", emptyMap()),
                TestCase(AnalyticsEvent.RoutingHukiFailed, "routing_huki_failed", emptyMap()),
                TestCase(AnalyticsEvent.RoutingGraphhopperAfterHukiFailure, "routing_gh_after_huki_failure", emptyMap()),
                TestCase(
                    AnalyticsEvent.SettingsZoomControlsToggled,
                    "settings_zoom_controls_toggled",
                    emptyMap(),
                ),
                TestCase(
                    AnalyticsEvent.SettingsMapRotationToggled,
                    "settings_map_rotation_toggled",
                    emptyMap(),
                ),
            )
    }

    data class TestCase(
        val event: AnalyticsEvent,
        val name: String,
        val params: Map<String, String>,
    )
}
