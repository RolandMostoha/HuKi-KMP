package hu.mostoha.mobile.kmp.huki.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import hu.mostoha.mobile.kmp.huki.model.domain.OsmType
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.ui.components.usesSidePanel
import hu.mostoha.mobile.kmp.huki.ui.features.destinations.DestinationsScreen
import hu.mostoha.mobile.kmp.huki.ui.features.gpxcollection.GpxCollectionScreen
import hu.mostoha.mobile.kmp.huki.ui.features.gpxguide.GpxGuideScreen
import hu.mostoha.mobile.kmp.huki.ui.features.licences.LicencesScreen
import hu.mostoha.mobile.kmp.huki.ui.features.locationiq.LocationIqScreen
import hu.mostoha.mobile.kmp.huki.ui.features.main.MainScreen
import hu.mostoha.mobile.kmp.huki.ui.features.main.SidePanelList
import hu.mostoha.mobile.kmp.huki.ui.features.main.isShortWindow
import hu.mostoha.mobile.kmp.huki.ui.features.menu.MenuScreen
import hu.mostoha.mobile.kmp.huki.ui.features.offlineareas.OfflineAreasScreen
import hu.mostoha.mobile.kmp.huki.ui.features.offlineguide.OfflineGuideScreen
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
    const val MENU_SHEET = "menu_sheet"
    const val SETTINGS = "settings"
    const val DESTINATIONS = "destinations"
    const val GPX_COLLECTION = "gpx_collection"
    const val OFFLINE_AREAS = "offline_areas"
    const val GPX_GUIDE = "gpx_guide"
    const val OFFLINE_GUIDE = "offline_guide"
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
    const val EXTRA_OPEN_HIKING_LAYER_SETTINGS_KEY = "extra_open_hiking_layer_settings"
    const val EXTRA_GPX_URI_KEY = "extra_gpx_uri"
    const val EXTRA_REPLAN_GPX_URI_KEY = "extra_replan_gpx_uri"
    const val EXTRA_OFFLINE_AREA_GPX_URI_KEY = "extra_offline_area_gpx_uri"
    const val EXTRA_OFFLINE_AREA_MANUAL_KEY = "extra_offline_area_manual"
    const val EXTRA_OPEN_OFFLINE_AREA_DRAW_KEY = "extra_open_offline_area_draw"
    const val EXTRA_PLACE_OSM_TYPE_KEY = "extra_place_osm_type"
    const val EXTRA_PLACE_OSM_ID_KEY = "extra_place_osm_id"
    const val EXTRA_DESTINATION_ID_KEY = "extra_destination_id"
    const val EXTRA_DESTINATION_ROUTE_ID_KEY = "extra_destination_route_id"
    const val EXTRA_OPEN_PANEL_LIST_KEY = "extra_open_panel_list"
}

@Composable
fun RootNavHost(incomingLinkStore: IncomingLinkStore = koinInject()) {
    val navController = rememberNavController()
    val usesSidePanel = usesSidePanel()
    LaunchedEffect(navController) {
        incomingLinkStore.linkOpened.collect {
            navController.popBackStack(route = Main, inclusive = false)
        }
    }
    NavHost(
        navController = navController,
        startDestination = Main,
        enterTransition = navigationEnterTransition,
        exitTransition = navigationExitTransition,
        popEnterTransition = navigationPopEnterTransition,
        popExitTransition = navigationPopExitTransition,
    ) {
        composable<Main> { entry ->
            val openGpxUri by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_GPX_URI_KEY, null)
                .collectAsStateWithLifecycle()
            val replanGpxUri by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_REPLAN_GPX_URI_KEY, null)
                .collectAsStateWithLifecycle()
            val openOfflineAreaGpxUri by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_OFFLINE_AREA_GPX_URI_KEY, null)
                .collectAsStateWithLifecycle()
            val openManualOfflineArea by entry.savedStateHandle
                .getStateFlow<Array<String>?>(Routes.EXTRA_OFFLINE_AREA_MANUAL_KEY, null)
                .collectAsStateWithLifecycle()
            val openOfflineAreaDraw by entry.savedStateHandle
                .getStateFlow(Routes.EXTRA_OPEN_OFFLINE_AREA_DRAW_KEY, false)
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
            val openHikingLayerSettings by entry.savedStateHandle
                .getStateFlow(Routes.EXTRA_OPEN_HIKING_LAYER_SETTINGS_KEY, false)
                .collectAsStateWithLifecycle()
            val openPanelList by entry.savedStateHandle
                .getStateFlow<String?>(Routes.EXTRA_OPEN_PANEL_LIST_KEY, null)
                .collectAsStateWithLifecycle()
            MainScreen(
                // Wide windows open the Menu over the map, with its pages inside it
                onMenuClicked = { navController.navigate(if (usesSidePanel) Routes.MENU_SHEET else Routes.MENU) },
                onSupportClicked = { navController.navigate(Routes.SUPPORT) },
                onLocationIqClicked = { navController.navigate(Routes.LOCATION_IQ) },
                onGpxCollectionClicked = { navController.navigate(Routes.GPX_COLLECTION) },
                onPlaceHistoryClicked = { navController.navigate(Routes.PLACE_HISTORY) },
                onDestinationsClicked = { navController.navigate(Routes.DESTINATIONS) },
                onGpxGuideClicked = { navController.navigate(Routes.GPX_GUIDE) },
                onOfflineAreasClicked = { navController.navigate(Routes.OFFLINE_AREAS) },
                openGpxUri = openGpxUri,
                onOpenGpxConsumed = { entry.savedStateHandle[Routes.EXTRA_GPX_URI_KEY] = null },
                replanGpxUri = replanGpxUri,
                onReplanGpxConsumed = { entry.savedStateHandle[Routes.EXTRA_REPLAN_GPX_URI_KEY] = null },
                openOfflineAreaGpxUri = openOfflineAreaGpxUri,
                onOpenOfflineAreaConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_OFFLINE_AREA_GPX_URI_KEY] = null
                },
                openManualOfflineArea = openManualOfflineArea?.let { (name, reference) -> name to reference },
                onOpenManualOfflineAreaConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_OFFLINE_AREA_MANUAL_KEY] = null
                },
                openOfflineAreaDraw = openOfflineAreaDraw,
                onOpenOfflineAreaDrawConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_OPEN_OFFLINE_AREA_DRAW_KEY] = false
                },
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
                openHikingLayerSettings = openHikingLayerSettings,
                onOpenHikingLayerSettingsConsumed = {
                    entry.savedStateHandle[Routes.EXTRA_OPEN_HIKING_LAYER_SETTINGS_KEY] = false
                },
                openPanelList = openPanelList?.let { SidePanelList.valueOf(it) },
                onOpenPanelListConsumed = { entry.savedStateHandle[Routes.EXTRA_OPEN_PANEL_LIST_KEY] = null },
            )
        }
        menuPages(pages = navController, root = navController, isInSheet = false)
        dialog(
            route = Routes.MENU_SHEET,
            dialogProperties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            MenuSheet(root = navController)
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
    }
}

private fun NavGraphBuilder.menuPages(pages: NavController, root: NavController, isInSheet: Boolean) {
    menuPage(pages = pages, root = root, isInSheet = isInSheet)
    composable(Routes.SETTINGS) {
        SettingsScreen(
            onBack = { pages.popBackStack() },
            onMapLabelScaleClicked = { root.openOnMap(Routes.EXTRA_OPEN_MAP_LABEL_SCALE_KEY, true) },
            onHikingLayerSettingsClicked = { root.openOnMap(Routes.EXTRA_OPEN_HIKING_LAYER_SETTINGS_KEY, true) },
        )
    }
    composable(Routes.OFFLINE_AREAS) {
        OfflineAreasScreen(
            onBack = { pages.popBackStack() },
            onOpenArea = { uri -> root.openOnMap(Routes.EXTRA_OFFLINE_AREA_GPX_URI_KEY, uri) },
            onOpenManualArea = { name, reference ->
                root.openOnMap(Routes.EXTRA_OFFLINE_AREA_MANUAL_KEY, arrayOf(name, reference))
            },
            onDrawArea = { root.openOnMap(Routes.EXTRA_OPEN_OFFLINE_AREA_DRAW_KEY, true) },
            onOpenGuide = { pages.navigate(Routes.OFFLINE_GUIDE) },
        )
    }
    composable(Routes.OFFLINE_GUIDE) {
        // Wide windows show the collection in the side panel, behind the pages
        val opensCollectionInPanel = isInSheet || usesSidePanel()
        OfflineGuideScreen(
            onBack = { pages.popBackStack() },
            onGpxCollectionClicked = { pages.openGpxCollection(root, isInPanel = opensCollectionInPanel) },
            onOfflineAreasClicked = {
                if (pages.previousBackStackEntry?.destination?.route == Routes.OFFLINE_AREAS) {
                    pages.popBackStack()
                } else {
                    pages.navigate(Routes.OFFLINE_AREAS)
                }
            },
        )
    }
    composable(Routes.GPX_GUIDE) {
        GpxGuideScreen(onBack = { pages.popBackStack() })
    }
    composable(Routes.QUICK_GUIDE) {
        QuickGuideScreen(onBack = { pages.popBackStack() })
    }
    composable(Routes.TRAIL_SYMBOLS_GUIDE) {
        TrailSymbolsGuideScreen(onBack = { pages.popBackStack() })
    }
    composable(Routes.LICENCES) {
        LicencesScreen(
            onBack = { pages.popBackStack() },
            onLocationIqClicked = { pages.navigate(Routes.LOCATION_IQ) },
        )
    }
    composable(Routes.LOCATION_IQ) {
        LocationIqScreen(onBack = { pages.popBackStack() })
    }
    composable(Routes.SUPPORT) {
        SupportScreen(onBack = { pages.popBackStack() })
    }
}

private fun NavController.openOnMap(key: String, value: Any) {
    getBackStackEntry<Main>().savedStateHandle[key] = value
    popBackStack<Main>(inclusive = false)
}

private fun NavController.openGpxCollection(root: NavController, isInPanel: Boolean) {
    if (isInPanel) {
        root.openOnMap(Routes.EXTRA_OPEN_PANEL_LIST_KEY, SidePanelList.GPX_COLLECTION.name)
    } else {
        navigate(Routes.GPX_COLLECTION)
    }
}

private fun NavGraphBuilder.menuPage(pages: NavController, root: NavController, isInSheet: Boolean) {
    composable(Routes.MENU) {
        MenuScreen(
            // The sheet's first page closes the sheet
            onBack = { root.popBackStack() },
            onSettingsClicked = { pages.navigate(Routes.SETTINGS) },
            onRoutePlannerClicked = { root.openOnMap(Routes.EXTRA_OPEN_ROUTE_PLANNER_KEY, true) },
            onRoundTripWizardClicked = { root.openOnMap(Routes.EXTRA_OPEN_ROUND_TRIP_WIZARD_KEY, true) },
            onAiRoutePlannerClicked = { root.openOnMap(Routes.EXTRA_OPEN_AI_ROUTE_PLANNER_KEY, true) },
            onDiscoverClicked = { root.openOnMap(Routes.EXTRA_OPEN_DISCOVER_KEY, true) },
            onGpxCollectionClicked = { pages.openGpxCollection(root, isInPanel = isInSheet) },
            onOfflineAreasClicked = { pages.navigate(Routes.OFFLINE_AREAS) },
            onGpxGuideClicked = { pages.navigate(Routes.GPX_GUIDE) },
            onOfflineGuideClicked = { pages.navigate(Routes.OFFLINE_GUIDE) },
            onTrailSymbolsGuideClicked = { pages.navigate(Routes.TRAIL_SYMBOLS_GUIDE) },
            onQuickGuideClicked = { pages.navigate(Routes.QUICK_GUIDE) },
            onPlaceHistoryClicked = {
                if (isInSheet) {
                    root.openOnMap(Routes.EXTRA_OPEN_PANEL_LIST_KEY, SidePanelList.PLACE_HISTORY.name)
                } else {
                    pages.navigate(Routes.PLACE_HISTORY)
                }
            },
            onLicencesClicked = { pages.navigate(Routes.LICENCES) },
            onSupportClicked = { pages.navigate(Routes.SUPPORT) },
            isClosable = isInSheet,
        )
    }
}

@Composable
private fun MenuSheet(root: NavController) {
    val pages = rememberNavController()
    // A window narrowed while the sheet is open, e.g. by a rotation, gets it at full size like a phone's Menu
    val isWide = usesSidePanel()
    val margin = if (isShortWindow()) Dimens.Small else Dimens.ExtraLarge
    Surface(
        modifier = if (isWide) {
            Modifier
                .padding(horizontal = Dimens.ExtraLarge, vertical = margin)
                .sizeIn(maxWidth = Dimens.MenuSheetWidth, maxHeight = Dimens.MenuSheetHeight)
                .fillMaxSize()
        } else {
            Modifier.fillMaxSize()
        },
        shape = if (isWide) RoundedCornerShape(Dimens.ExtraLarge) else RectangleShape,
    ) {
        NavHost(
            navController = pages,
            startDestination = Routes.MENU,
            enterTransition = navigationEnterTransition,
            exitTransition = navigationExitTransition,
            popEnterTransition = navigationPopEnterTransition,
            popExitTransition = navigationPopExitTransition,
        ) {
            menuPages(pages = pages, root = root, isInSheet = true)
        }
    }
}

private val navigationEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
    )
}

private val navigationExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
    )
}

private val navigationPopEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
    )
}

private val navigationPopExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(NAVIGATION_TRANSITION_DURATION.millis()),
    )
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
