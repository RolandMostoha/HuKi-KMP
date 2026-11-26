package hu.mostoha.mobile.kmp.huki.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import hu.mostoha.mobile.kmp.huki.model.domain.OsmType
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore
import hu.mostoha.mobile.kmp.huki.ui.features.destinations.DestinationsScreen
import hu.mostoha.mobile.kmp.huki.ui.features.gpxcollection.GpxCollectionScreen
import hu.mostoha.mobile.kmp.huki.ui.features.gpxguide.GpxGuideScreen
import hu.mostoha.mobile.kmp.huki.ui.features.licences.LicencesScreen
import hu.mostoha.mobile.kmp.huki.ui.features.locationiq.LocationIqScreen
import hu.mostoha.mobile.kmp.huki.ui.features.main.MainScreen
import hu.mostoha.mobile.kmp.huki.ui.features.menu.MenuScreen
import hu.mostoha.mobile.kmp.huki.ui.features.placehistory.PlaceHistoryScreen
import hu.mostoha.mobile.kmp.huki.ui.features.quickguide.QuickGuideScreen
import hu.mostoha.mobile.kmp.huki.ui.features.settings.SettingsScreen
import hu.mostoha.mobile.kmp.huki.ui.features.support.SupportScreen
import hu.mostoha.mobile.kmp.huki.ui.features.trailsymbolsguide.TrailSymbolsGuideScreen
import hu.mostoha.mobile.kmp.huki.util.AnimationConstants.NAVIGATION_TRANSITION_DURATION
import hu.mostoha.mobile.kmp.huki.util.millis
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
private data object Main

private object Routes {
    const val MENU = "menu"
    const val SETTINGS = "settings"
    const val DESTINATIONS = "destinations"
    const val GPX_COLLECTION = "gpx_collection"
    const val GPX_GUIDE = "gpx_guide"
    const val TRAIL_SYMBOLS_GUIDE = "trail_symbols_guide"
    const val QUICK_GUIDE = "quick_guide"
    const val PLACE_HISTORY = "place_history"
    const val LOCATION_IQ = "location_iq"
    const val LICENCES = "licences"
    const val SUPPORT = "support"
    const val EXTRA_OPEN_ROUTE_PLANNER_KEY = "extra_open_route_planner"
    const val EXTRA_OPEN_ROUND_TRIP_WIZARD_KEY = "extra_open_round_trip_wizard"
    const val EXTRA_OPEN_DISCOVER_KEY = "extra_open_discover"
    const val EXTRA_OPEN_AI_ROUTE_PLANNER_KEY = "extra_open_ai_route_planner"
    const val EXTRA_OPEN_MAP_LABEL_SCALE_KEY = "extra_open_map_label_scale"
    const val EXTRA_GPX_URI_KEY = "extra_gpx_uri"
    const val EXTRA_REPLAN_GPX_URI_KEY = "extra_replan_gpx_uri"
    const val EXTRA_PLACE_OSM_TYPE_KEY = "extra_place_osm_type"
    const val EXTRA_PLACE_OSM_ID_KEY = "extra_place_osm_id"
    const val EXTRA_DESTINATION_ID_KEY = "extra_destination_id"
    const val EXTRA_DESTINATION_ROUTE_ID_KEY = "extra_destination_route_id"
}

@Composable
fun RootNavHost(incomingLinkStore: IncomingLinkStore = koinInject()) {
    val navController = rememberNavController()
    LaunchedEffect(navController) {
        incomingLinkStore.linkOpened.collect {
            navController.popBackStack(route = Main, inclusive = false)
        }
    }
    NavHost(
        navController = navController,
        startDestination = Main,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
            )
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
            )
        },
    ) {
        composable<Main> { entry ->
            val openGpxUri by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_GPX_URI_KEY, null)
                .collectAsStateWithLifecycle()
            val replanGpxUri by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_REPLAN_GPX_URI_KEY, null)
                .collectAsStateWithLifecycle()
            val openPlaceOsmType by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_PLACE_OSM_TYPE_KEY, null)
                .collectAsStateWithLifecycle()
            val openPlaceOsmId by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_PLACE_OSM_ID_KEY, null)
                .collectAsStateWithLifecycle()
            val openPlace = openPlaceOsmType?.let { type ->
                openPlaceOsmId?.let { id -> OsmType.valueOf(type) to id }
            }
            val openDestinationId by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_DESTINATION_ID_KEY, null)
                .collectAsStateWithLifecycle()
            val openDestinationRouteId by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_DESTINATION_ROUTE_ID_KEY, null)
                .collectAsStateWithLifecycle()
            val openRoutePlanner by entry.savedStateHandle
                .getStateFlow(Routes.EXTRA_OPEN_ROUTE_PLANNER_KEY, false)
                .collectAsStateWithLifecycle()
            val openRoundTripWizard by entry.savedStateHandle
                .getStateFlow(Routes.EXTRA_OPEN_ROUND_TRIP_WIZARD_KEY, false)
                .collectAsStateWithLifecycle()
            val openDiscover by entry.savedStateHandle
                .getStateFlow(Routes.EXTRA_OPEN_DISCOVER_KEY, false)
                .collectAsStateWithLifecycle()
            val openAiRoutePlanner by entry.savedStateHandle
                .getStateFlow(Routes.EXTRA_OPEN_AI_ROUTE_PLANNER_KEY, false)
                .collectAsStateWithLifecycle()
            val openMapLabelScale by entry.savedStateHandle
                .getStateFlow(Routes.EXTRA_OPEN_MAP_LABEL_SCALE_KEY, false)
                .collectAsStateWithLifecycle()
            MainScreen(
                onMenuClicked = { navController.navigate(Routes.MENU) },
                onSupportClicked = { navController.navigate(Routes.SUPPORT) },
                onLocationIqClicked = { navController.navigate(Routes.LOCATION_IQ) },
                onGpxCollectionClicked = { navController.navigate(Routes.GPX_COLLECTION) },
                onPlaceHistoryClicked = { navController.navigate(Routes.PLACE_HISTORY) },
                onDestinationsClicked = { navController.navigate(Routes.DESTINATIONS) },
                onGpxGuideClicked = { navController.navigate(Routes.GPX_GUIDE) },
                openGpxUri = openGpxUri,
                onOpenGpxConsumed = { entry.savedStateHandle[Routes.EXTRA_GPX_URI_KEY] = null },
                replanGpxUri = replanGpxUri,
                onReplanGpxConsumed = { entry.savedStateHandle[Routes.EXTRA_REPLAN_GPX_URI_KEY] = null },
                openPlace = openPlace,
                onOpenPlaceConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_PLACE_OSM_TYPE_KEY] = null
                    entry.savedStateHandle[Routes.EXTRA_PLACE_OSM_ID_KEY] = null
                },
                openDestinationId = openDestinationId,
                onOpenDestinationConsumed = { entry.savedStateHandle[Routes.EXTRA_DESTINATION_ID_KEY] = null },
                openDestinationRouteId = openDestinationRouteId,
                onOpenDestinationRouteConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_DESTINATION_ROUTE_ID_KEY] = null
                },
                openRoutePlanner = openRoutePlanner,
                onOpenRoutePlannerConsumed = { entry.savedStateHandle[Routes.EXTRA_OPEN_ROUTE_PLANNER_KEY] = false },
                openRoundTripWizard = openRoundTripWizard,
                onOpenRoundTripWizardConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_OPEN_ROUND_TRIP_WIZARD_KEY] = false
                },
                openDiscover = openDiscover,
                onOpenDiscoverConsumed = { entry.savedStateHandle[Routes.EXTRA_OPEN_DISCOVER_KEY] = false },
                openAiRoutePlanner = openAiRoutePlanner,
                onOpenAiRoutePlannerConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_OPEN_AI_ROUTE_PLANNER_KEY] = false
                },
                openMapLabelScale = openMapLabelScale,
                onOpenMapLabelScaleConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_OPEN_MAP_LABEL_SCALE_KEY] = false
                },
            )
        }
        composable(Routes.MENU) {
            MenuScreen(
                onBack = { navController.popBackStack() },
                onSettingsClicked = { navController.navigate(Routes.SETTINGS) },
                onRoutePlannerClicked = {
                    navController.getBackStackEntry<Main>().savedStateHandle[Routes.EXTRA_OPEN_ROUTE_PLANNER_KEY] = true
                    navController.popBackStack<Main>(inclusive = false)
                },
                onRoundTripWizardClicked = {
                    navController.getBackStackEntry<Main>()
                        .savedStateHandle[Routes.EXTRA_OPEN_ROUND_TRIP_WIZARD_KEY] = true
                    navController.popBackStack<Main>(inclusive = false)
                },
                onAiRoutePlannerClicked = {
                    navController.getBackStackEntry<Main>()
                        .savedStateHandle[Routes.EXTRA_OPEN_AI_ROUTE_PLANNER_KEY] = true
                    navController.popBackStack<Main>(inclusive = false)
                },
                onDiscoverClicked = {
                    navController.getBackStackEntry<Main>().savedStateHandle[Routes.EXTRA_OPEN_DISCOVER_KEY] = true
                    navController.popBackStack<Main>(inclusive = false)
                },
                onGpxCollectionClicked = { navController.navigate(Routes.GPX_COLLECTION) },
                onGpxGuideClicked = { navController.navigate(Routes.GPX_GUIDE) },
                onTrailSymbolsGuideClicked = { navController.navigate(Routes.TRAIL_SYMBOLS_GUIDE) },
                onQuickGuideClicked = { navController.navigate(Routes.QUICK_GUIDE) },
                onPlaceHistoryClicked = { navController.navigate(Routes.PLACE_HISTORY) },
                onLicencesClicked = { navController.navigate(Routes.LICENCES) },
                onSupportClicked = { navController.navigate(Routes.SUPPORT) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onMapLabelScaleClicked = {
                    val mainEntry = navController.getBackStackEntry<Main>()
                    mainEntry.savedStateHandle[Routes.EXTRA_OPEN_MAP_LABEL_SCALE_KEY] = true
                    navController.popBackStack<Main>(inclusive = false)
                },
            )
        }
        composable(Routes.DESTINATIONS) {
            DestinationsScreen(
                onBack = { navController.popBackStack() },
                onShowOnMap = { destination ->
                    navController.getBackStackEntry<Main>().savedStateHandle[Routes.EXTRA_DESTINATION_ID_KEY] =
                        destination.id
                    navController.popBackStack<Main>(inclusive = false)
                },
                onOpenRoute = { destination ->
                    navController.getBackStackEntry<Main>().savedStateHandle[Routes.EXTRA_DESTINATION_ROUTE_ID_KEY] =
                        destination.id
                    navController.popBackStack<Main>(inclusive = false)
                },
            )
        }
        composable(Routes.GPX_COLLECTION) {
            GpxCollectionScreen(
                isEnterTransitionSettled = rememberIsEnterTransitionSettled(),
                onBack = { navController.popBackStack() },
                onOpenTutorial = { navController.navigate(Routes.GPX_GUIDE) },
                onOpenGpx = { uri ->
                    navController.getBackStackEntry<Main>().savedStateHandle[Routes.EXTRA_GPX_URI_KEY] = uri
                    navController.popBackStack<Main>(inclusive = false)
                },
                onOpenRoutePlanner = { uri ->
                    navController.getBackStackEntry<Main>().savedStateHandle[Routes.EXTRA_REPLAN_GPX_URI_KEY] = uri
                    navController.popBackStack<Main>(inclusive = false)
                },
            )
        }
        composable(Routes.PLACE_HISTORY) {
            PlaceHistoryScreen(
                onBack = { navController.popBackStack() },
                onOpenPlace = { osmType, osmId ->
                    val mainStateHandle = navController.getBackStackEntry<Main>().savedStateHandle
                    mainStateHandle[Routes.EXTRA_PLACE_OSM_TYPE_KEY] = osmType.name
                    mainStateHandle[Routes.EXTRA_PLACE_OSM_ID_KEY] = osmId
                    navController.popBackStack<Main>(inclusive = false)
                },
            )
        }
        composable(Routes.GPX_GUIDE) {
            GpxGuideScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.QUICK_GUIDE) {
            QuickGuideScreen(
                onBack = { navController.popBackStack() },
                onGpxGuideClicked = { navController.navigate(Routes.GPX_GUIDE) },
            )
        }
        composable(Routes.TRAIL_SYMBOLS_GUIDE) {
            TrailSymbolsGuideScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.LICENCES) {
            LicencesScreen(
                onBack = { navController.popBackStack() },
                onLocationIqClicked = { navController.navigate(Routes.LOCATION_IQ) },
            )
        }
        composable(Routes.LOCATION_IQ) {
            LocationIqScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SUPPORT) {
            SupportScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}

/**
 * Turns `true` once the destination's enter transition has finished, and stays `true` while it exits, so heavy
 * content can wait for the slide instead of dropping its frames.
 */
@Composable
private fun AnimatedContentScope.rememberIsEnterTransitionSettled(): Boolean {
    var isSettled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(transition) {
        snapshotFlow { transition.currentState == EnterExitState.Visible && !transition.isRunning }.first { it }
        isSettled = true
    }
    return isSettled
}
