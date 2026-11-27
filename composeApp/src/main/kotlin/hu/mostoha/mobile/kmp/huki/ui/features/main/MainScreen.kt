package hu.mostoha.mobile.kmp.huki.ui.features.main

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import dev.icerock.moko.permissions.compose.BindEffect
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.main.AiRoutePlannerUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.GpxUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.HikingTrailsUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.LandscapesUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.LayersUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.MainUiEffects
import hu.mostoha.mobile.kmp.huki.features.main.MainUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.MainUiState
import hu.mostoha.mobile.kmp.huki.features.main.MainViewModel
import hu.mostoha.mobile.kmp.huki.features.main.MapScaleUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.OfflineAreaUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.OktUiEvents
import hu.mostoha.mobile.kmp.huki.features.map.MapUiEffects
import hu.mostoha.mobile.kmp.huki.features.map.MapUiState
import hu.mostoha.mobile.kmp.huki.features.routeplanner.RoutePlannerUiEffects
import hu.mostoha.mobile.kmp.huki.features.routeplanner.RoutePlannerUiEvents
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxSource
import hu.mostoha.mobile.kmp.huki.model.analytics.SearchSection
import hu.mostoha.mobile.kmp.huki.model.domain.GpxMapsNavigationType
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaHighlight
import hu.mostoha.mobile.kmp.huki.model.domain.OsmType
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerHint
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerMode
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerSession
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerWaypoint
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.model.domain.isModal
import hu.mostoha.mobile.kmp.huki.model.domain.isStandard
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiAlertDialog
import hu.mostoha.mobile.kmp.huki.ui.components.MapSidePanel
import hu.mostoha.mobile.kmp.huki.ui.components.NavigationBarContrastEffect
import hu.mostoha.mobile.kmp.huki.ui.components.ShowOnLockScreenEffect
import hu.mostoha.mobile.kmp.huki.ui.components.usesSidePanel
import hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner.AiRoutePlannerBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.discover.DiscoverBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.gpx.GpxDetailsBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.hikinglayer.HikingLayerSettingsBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.hikingtrails.HikingTrailsBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.landscapes.LandscapesBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.landscapes.LandscapesSheetHeights
import hu.mostoha.mobile.kmp.huki.ui.features.landscapes.rememberLandscapesSheetHeights
import hu.mostoha.mobile.kmp.huki.ui.features.layers.LayersBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.map.MapContent
import hu.mostoha.mobile.kmp.huki.ui.features.map.MapZoomOutRequests
import hu.mostoha.mobile.kmp.huki.ui.features.maplabelscale.MapLabelScaleBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.offlineareadraw.OfflineAreaDrawOverlay
import hu.mostoha.mobile.kmp.huki.ui.features.offlinedownload.OfflineDownloadBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.okt.OktBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.okt.rememberOktSheetHeight
import hu.mostoha.mobile.kmp.huki.ui.features.placedetails.PlaceDetailsBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerDetent
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerHintCard
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerMapEvent
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerReveal
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerSheet
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.routePlannerMaxExpandedHeight
import hu.mostoha.mobile.kmp.huki.ui.features.search.SearchBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.whatsnew.WhatsNewBottomSheet
import hu.mostoha.mobile.kmp.huki.util.copyAiRoutePrompt
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.navigateToAppSettings
import hu.mostoha.mobile.kmp.huki.util.navigateToDirections
import hu.mostoha.mobile.kmp.huki.util.openAiAssistant
import hu.mostoha.mobile.kmp.huki.util.openUrl
import hu.mostoha.mobile.kmp.huki.util.rememberIsNearlyExpanded
import hu.mostoha.mobile.kmp.huki.util.shareGpxFile
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.milliseconds

private val SHEET_SETTLE_DEBOUNCE = 100.milliseconds
@Composable
fun MainScreen(
    onMenuClicked: () -> Unit,
    onSupportClicked: () -> Unit,
    onLocationIqClicked: () -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onPlaceHistoryClicked: () -> Unit,
    onDestinationsClicked: () -> Unit,
    onGpxGuideClicked: () -> Unit,
    onOfflineAreasClicked: () -> Unit,
    openGpxUri: String? = null,
    onOpenGpxConsumed: () -> Unit = {},
    replanGpxUri: String? = null,
    onReplanGpxConsumed: () -> Unit = {},
    openOfflineAreaGpxUri: String? = null,
    onOpenOfflineAreaConsumed: () -> Unit = {},
    openManualOfflineArea: Pair<String, String>? = null,
    onOpenManualOfflineAreaConsumed: () -> Unit = {},
    openOfflineAreaDraw: Boolean = false,
    onOpenOfflineAreaDrawConsumed: () -> Unit = {},
    openPlace: Pair<OsmType, String>? = null,
    onOpenPlaceConsumed: () -> Unit = {},
    openDestinationId: String? = null,
    onOpenDestinationConsumed: () -> Unit = {},
    openDestinationRouteId: String? = null,
    onOpenDestinationRouteConsumed: () -> Unit = {},
    openRoutePlanner: Boolean = false,
    onOpenRoutePlannerConsumed: () -> Unit = {},
    openRoundTripWizard: Boolean = false,
    onOpenRoundTripWizardConsumed: () -> Unit = {},
    openDiscover: Boolean = false,
    onOpenDiscoverConsumed: () -> Unit = {},
    openAiRoutePlanner: Boolean = false,
    onOpenAiRoutePlannerConsumed: () -> Unit = {},
    openMapLabelScale: Boolean = false,
    onOpenMapLabelScaleConsumed: () -> Unit = {},
    openHikingLayerSettings: Boolean = false,
    onOpenHikingLayerSettingsConsumed: () -> Unit = {},
    openPanelList: SidePanelList? = null,
    onOpenPanelListConsumed: () -> Unit = {},
    viewModel: MainViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BindEffect(viewModel.permissionsController)
    ShowOnLockScreenEffect()

    LaunchedEffect(openGpxUri) {
        openGpxUri?.let {
            viewModel.onEvent(GpxUiEvents.GpxFileReopened(it))
            onOpenGpxConsumed()
        }
    }

    LaunchedEffect(replanGpxUri) {
        replanGpxUri?.let {
            viewModel.onEvent(GpxUiEvents.GpxReplanRequested(it))
            onReplanGpxConsumed()
        }
    }

    LaunchedEffect(openOfflineAreaGpxUri) {
        openOfflineAreaGpxUri?.let {
            viewModel.onEvent(GpxUiEvents.GpxOfflineAreaOpened(it))
            onOpenOfflineAreaConsumed()
        }
    }

    LaunchedEffect(openPlace) {
        openPlace?.let { (osmType, osmId) ->
            viewModel.onEvent(MainUiEvents.HistoryPlaceSelected(osmType, osmId))
            onOpenPlaceConsumed()
        }
    }

    LaunchedEffect(openDestinationId) {
        openDestinationId?.let { id ->
            viewModel.onEvent(MainUiEvents.DestinationSelected(id))
            onOpenDestinationConsumed()
        }
    }

    LaunchedEffect(openDestinationRouteId) {
        openDestinationRouteId?.let { id ->
            viewModel.onEvent(MainUiEvents.DestinationRouteSelected(id))
            onOpenDestinationRouteConsumed()
        }
    }

    LaunchedEffect(openManualOfflineArea) {
        openManualOfflineArea?.let { (name, reference) ->
            viewModel.onEvent(OfflineAreaUiEvents.ManualOfflineAreaOpened(name, reference))
            onOpenManualOfflineAreaConsumed()
        }
    }
    LaunchedEffect(openOfflineAreaDraw) {
        if (openOfflineAreaDraw) {
            viewModel.onEvent(OfflineAreaUiEvents.OfflineAreaDrawClicked)
            onOpenOfflineAreaDrawConsumed()
        }
    }
    LaunchedEffect(openRoutePlanner) {
        if (openRoutePlanner) {
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            onOpenRoutePlannerConsumed()
        }
    }
    LaunchedEffect(openRoundTripWizard) {
        if (openRoundTripWizard) {
            viewModel.onEvent(MainUiEvents.RoundTripWizardClicked)
            onOpenRoundTripWizardConsumed()
        }
    }

    LaunchedEffect(openDiscover) {
        if (openDiscover) {
            viewModel.onEvent(MainUiEvents.DiscoverClicked)
            onOpenDiscoverConsumed()
        }
    }

    LaunchedEffect(openAiRoutePlanner) {
        if (openAiRoutePlanner) {
            viewModel.onEvent(AiRoutePlannerUiEvents.AiRoutePlannerClicked)
            onOpenAiRoutePlannerConsumed()
        }
    }

    LaunchedEffect(openMapLabelScale) {
        if (openMapLabelScale) {
            viewModel.onEvent(MapScaleUiEvents.MapLabelScaleClicked)
            onOpenMapLabelScaleConsumed()
        }
    }

    LaunchedEffect(openHikingLayerSettings) {
        if (openHikingLayerSettings) {
            viewModel.onEvent(MapScaleUiEvents.HikingLayerSettingsClicked)
            onOpenHikingLayerSettingsConsumed()
        }
    }

    MainContent(
        uiState = uiState,
        mainUiEffects = viewModel.mainUiEffects,
        mapUiEffects = viewModel.mapUiEffects,
        onEvent = viewModel::onEvent,
        onMenuClicked = onMenuClicked,
        onSupportClicked = onSupportClicked,
        onLocationIqClicked = onLocationIqClicked,
        onGpxCollectionClicked = onGpxCollectionClicked,
        onPlaceHistoryClicked = onPlaceHistoryClicked,
        onDestinationsClicked = onDestinationsClicked,
        onGpxGuideClicked = onGpxGuideClicked,
        onOfflineAreasClicked = onOfflineAreasClicked,
        openPanelList = openPanelList,
        onOpenPanelListConsumed = onOpenPanelListConsumed,
    )
}

@Composable
private fun MainContent(
    uiState: MainUiState,
    mainUiEffects: Flow<MainUiEffects>,
    mapUiEffects: Flow<MapUiEffects>,
    onEvent: (MainUiEvents) -> Unit,
    onMenuClicked: () -> Unit,
    onSupportClicked: () -> Unit,
    onLocationIqClicked: () -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onPlaceHistoryClicked: () -> Unit,
    onDestinationsClicked: () -> Unit,
    onGpxGuideClicked: () -> Unit,
    onOfflineAreasClicked: () -> Unit,
    openPanelList: SidePanelList? = null,
    onOpenPanelListConsumed: () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    val currentSheet by rememberUpdatedState(uiState.sheet)
    val modalSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var routePlannerDetent by remember { mutableStateOf(RoutePlannerDetent.EXPANDED) }
    val standardSheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.Hidden,
        skipHiddenState = false,
    )
    val standardSheetScaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = standardSheetState)
    var showModalBottomSheet by remember { mutableStateOf(false) }
    var gpxSheetPeekHeight by remember { mutableStateOf(300.dp) }
    var placeDetailsSheetPeekHeight by remember { mutableStateOf(300.dp) }
    var routePlannerPeekHeight by remember { mutableStateOf(Dimens.RoutePlannerPeekHeight) }
    var routePlannerExpandedHeight by remember { mutableStateOf(Dimens.RoutePlannerPeekHeight) }
    var routePlannerMapEvent by remember { mutableStateOf<RoutePlannerMapEvent?>(null) }
    val oktSheetHeight = rememberOktSheetHeight()
    val landscapesSheetHeights = rememberLandscapesSheetHeights()
    val usesSidePanel = usesSidePanel()
    val currentUsesSidePanel by rememberUpdatedState(usesSidePanel)
    val panelSheet = uiState.sheet?.takeIf { usesSidePanel && it.isStandard() }
    val offlineAreaHighlight = uiState.sheet.offlineAreaHighlight()
    var offlineDownloadSheetHeight by remember { mutableStateOf<Dp?>(null) }
    var offlineAreaDrawPanelHeight by remember { mutableStateOf<Dp?>(null) }
    val mapZoomOutRequests = remember { MapZoomOutRequests() }
    val panelLists = rememberSidePanelListController(
        usesSidePanel = usesSidePanel,
        sheet = uiState.sheet,
        navigate = { list ->
            when (list) {
                SidePanelList.DESTINATIONS -> onDestinationsClicked()
                SidePanelList.PLACE_HISTORY -> onPlaceHistoryClicked()
                SidePanelList.GPX_COLLECTION -> onGpxCollectionClicked()
            }
        },
    )
    val openGpxCollection = { panelLists.open(SidePanelList.GPX_COLLECTION) }
    val openPlaceHistory = { panelLists.open(SidePanelList.PLACE_HISTORY) }
    val openDestinations = { panelLists.open(SidePanelList.DESTINATIONS) }

    LaunchedEffect(openPanelList) {
        openPanelList?.let {
            panelLists.open(it)
            onOpenPanelListConsumed()
        }
    }

    val gpxFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { onEvent(GpxUiEvents.GpxFileSelected(it.toString(), GpxSource.LAYERS)) }
        },
    )

    LaunchedEffect(usesSidePanel) {
        onEvent(MainUiEvents.MapLayoutChanged(usesSidePanel))
    }

    SheetSwipeDismissEffect(
        sheetState = standardSheetState,
        sheet = { currentSheet },
        usesSidePanel = { currentUsesSidePanel },
        onEvent = onEvent,
    )

    LaunchedEffect(uiState.sheet, usesSidePanel) {
        val sheet = uiState.sheet
        if (sheet is Sheet.RoutePlanner) {
            routePlannerDetent = RoutePlannerDetent.EXPANDED
        } else {
            routePlannerMapEvent = null
        }
        showModalBottomSheet = syncSheetStates(
            sheet = sheet?.takeUnless { usesSidePanel && it.isStandard() },
            modalSheetState = modalSheetState,
            standardSheetState = standardSheetState,
        )
    }

    MainUiEffectHandler(
        mainUiEffects = mainUiEffects,
        onShowGpxFilePicker = { gpxFilePickerLauncher.launch(arrayOf("*/*")) },
        onNavigateToDestinations = openDestinations,
        onNavigateToGpxGuide = onGpxGuideClicked,
        onNavigateToGpxCollection = openGpxCollection,
        onNavigateToOfflineAreas = onOfflineAreasClicked,
        onRoutePlannerEvent = { event ->
            routePlannerMapEvent = RoutePlannerMapEvent(id = (routePlannerMapEvent?.id ?: 0L) + 1, event = event)
        },
    )

    BottomSheetScaffold(
        scaffoldState = standardSheetScaffoldState,
        sheetPeekHeight = sheetPeekHeight(
            sheet = uiState.sheet,
            gpxPeekHeight = gpxSheetPeekHeight,
            placeDetailsPeekHeight = placeDetailsSheetPeekHeight,
        ),
        sheetDragHandle = null,
        sheetSwipeEnabled = true,
        sheetContainerColor = Color.Transparent,
        sheetShadowElevation = 0.dp,
        sheetContent = {
            MainStandardBottomSheet(
                uiState = if (panelSheet == null) uiState else uiState.copy(sheet = null),
                sheetState = standardSheetState,
                onEvent = onEvent,
                onGpxCollectionClicked = openGpxCollection,
                onPlaceHistoryClicked = openPlaceHistory,
                onDestinationsClicked = openDestinations,
                onLocationIqClicked = onLocationIqClicked,
                onGpxPeekHeightMeasured = { gpxSheetPeekHeight = it },
                onPlaceDetailsPeekHeightMeasured = { placeDetailsSheetPeekHeight = it },
                oktSheetHeight = oktSheetHeight,
                landscapesSheetHeights = landscapesSheetHeights,
            )
        },
        containerColor = Color.Transparent,
    ) { _ ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
        ) {
            val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
            val routePlannerMaxHeight = routePlannerMaxExpandedHeight(
                containerHeight = maxHeight,
                statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                isLandscape = isLandscape,
            )
            val isRoutePlannerAtMaxHeight = routePlannerDetent == RoutePlannerDetent.EXPANDED &&
                routePlannerExpandedHeight >= routePlannerMaxHeight - 1.dp
            MapContent(
                mapUiState = uiState.mapUiState,
                mapUiEffects = mapUiEffects,
                onEvent = onEvent,
                zoomOutRequests = mapZoomOutRequests,
                altitude = uiState.myLocationState.altitude,
                routePlannerBottomInset = routePlannerMapInset(
                    sheet = uiState.sheet.takeUnless { usesSidePanel },
                    detent = routePlannerDetent,
                    minimizedHeight = routePlannerPeekHeight,
                    expandedHeight = routePlannerExpandedHeight,
                    isHintShown = uiState.visibleRoutePlannerHint != null && !isRoutePlannerAtMaxHeight,
                    maxInset = maxHeight * Dimens.ROUTE_PLANNER_MAX_CAMERA_INSET_FRACTION,
                ),
                listSheetHeight = if (uiState.mapUiState.landscapes != null) {
                    landscapesSheetHeights.collapsed
                } else {
                    oktSheetHeight
                },
                offlineDownloadSheetHeight = offlineSheetHeight(
                    uiState.sheet,
                    offlineDownloadSheetHeight,
                    offlineAreaDrawPanelHeight,
                ),
                sidePanelInset = if (usesSidePanel) sidePanelMapInset() else 0.dp,
                offlineAreaHighlight = offlineAreaHighlight,
            )
            SettledModalSheetHeightEffect(
                sheetState = modalSheetState,
                isShown = uiState.sheet is Sheet.OfflineDownload,
                containerHeight = maxHeight,
                onHeightChange = { offlineDownloadSheetHeight = it },
            )
            FloatingActionContainer(
                mainUiState = uiState,
                isPanelOpen = panelLists.list != null,
                onSearchClicked = {
                    onEvent(MainUiEvents.SearchClicked)
                },
                onLayersClicked = {
                    onEvent(LayersUiEvents.LayersClicked)
                },
                onDiscoverClicked = {
                    onEvent(MainUiEvents.DiscoverClicked)
                },
                onMyLocationClicked = {
                    onEvent(MainUiEvents.MyLocationClicked)
                },
                onMyLocationLongClicked = {
                    onEvent(MainUiEvents.MyLocationLongClicked)
                },
                onZoomInClicked = {
                    onEvent(MainUiEvents.ZoomInClicked)
                },
                onZoomOutClicked = {
                    onEvent(MainUiEvents.ZoomOutClicked)
                },
                onGpxToggleLineClicked = {
                    onEvent(GpxUiEvents.GpxRouteVisibilityToggled)
                },
                onGpxToggleDistancesClicked = {
                    onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
                },
                onGpxToggleSlopeColorsClicked = {
                    onEvent(GpxUiEvents.GpxSlopeColorsToggled)
                },
                onGpxReverseDirectionClicked = {
                    onEvent(GpxUiEvents.GpxDirectionReversed)
                },
                onGpxOverviewClicked = {
                    onEvent(GpxUiEvents.GpxOverviewClicked)
                },
                onGpxClearClicked = {
                    onEvent(GpxUiEvents.GpxCloseClicked)
                },
                onOktResumeClicked = {
                    onEvent(OktUiEvents.OktResumeClicked)
                },
                onLandscapesResumeClicked = {
                    onEvent(LandscapesUiEvents.LandscapesResumeClicked)
                },
                onMenuClicked = onMenuClicked,
                onSupportClicked = {
                    onEvent(MainUiEvents.SearchBarSupportClicked)
                    onSupportClicked()
                },
            )
            OfflineAreaDrawLayer(
                sheet = uiState.sheet as? Sheet.OfflineAreaDraw,
                mapUiState = uiState.mapUiState,
                onPanelHeightChange = { offlineAreaDrawPanelHeight = it },
                onEvent = onEvent,
                onZoomOut = mapZoomOutRequests::zoomOut,
                onOfflineAreasClicked = onOfflineAreasClicked,
            )
            MainSidePanelLayer(
                uiState = uiState,
                sheet = panelSheet?.takeUnless { it is Sheet.RoutePlanner },
                panelLists = panelLists,
                onEvent = onEvent,
                onLocationIqClicked = onLocationIqClicked,
                onGpxGuideClicked = onGpxGuideClicked,
            )
            RoutePlannerLayer(
                sheet = uiState.sheet as? Sheet.RoutePlanner,
                isInSidePanel = usesSidePanel,
                hint = uiState.visibleRoutePlannerHint.takeUnless { isRoutePlannerAtMaxHeight && !usesSidePanel },
                mapEvent = routePlannerMapEvent,
                detent = routePlannerDetent,
                onDetentChange = { routePlannerDetent = it },
                maxExpandedHeight = routePlannerMaxHeight,
                onEvent = onEvent,
                onLocationIqClicked = onLocationIqClicked,
                onMinimizedHeightMeasured = { routePlannerPeekHeight = it },
                onExpandedHeightMeasured = { routePlannerExpandedHeight = it },
            )
            UnfinishedDownloadsBannerLayer(
                banner = uiState.unfinishedDownloads,
                usesSidePanel = usesSidePanel,
                onEvent = onEvent,
            )
            if (showModalBottomSheet) {
                MainModalBottomSheet(
                    uiState = uiState,
                    sheetState = modalSheetState,
                    onEvent = onEvent,
                    onOfflineAreasClicked = onOfflineAreasClicked,
                )
            }
            uiState.alert?.let { alert ->
                HuKiAlertDialog(
                    title = mokoString(alert.title),
                    message = mokoString(alert.message),
                    confirmText = mokoString(SharedRes.strings.alert_ok),
                    isDestructive = false,
                    onConfirm = { onEvent(MainUiEvents.AlertDismissed) },
                    onDismiss = { onEvent(MainUiEvents.AlertDismissed) },
                )
            }
        }
    }
}

@Composable
private fun OfflineAreaDrawLayer(
    sheet: Sheet.OfflineAreaDraw?,
    mapUiState: MapUiState,
    onPanelHeightChange: (Dp?) -> Unit,
    onEvent: (MainUiEvents) -> Unit,
    onZoomOut: (Double) -> Unit,
    onOfflineAreasClicked: () -> Unit,
) {
    // Kept through the exit animation, after the sheet is gone
    var shownSheet by remember { mutableStateOf(sheet) }
    if (sheet != null) shownSheet = sheet
    AnimatedVisibility(visible = sheet != null, enter = fadeIn(), exit = fadeOut()) {
        shownSheet?.let { drawSheet ->
            OfflineAreaDrawOverlay(
                sheet = drawSheet,
                mapUiState = mapUiState,
                onPanelHeightChange = onPanelHeightChange,
                onDownloadStarted = { onEvent(OfflineAreaUiEvents.OfflineAreaDrawDownloadStarted(it)) },
                onLayoutChanged = { onEvent(OfflineAreaUiEvents.OfflineAreaDrawLayoutChanged) },
                onClose = { onEvent(OfflineAreaUiEvents.OfflineAreaDrawClosed) },
                onZoomOut = onZoomOut,
                onManageAreasClick = {
                    onEvent(OfflineAreaUiEvents.OfflineAreaDrawClosed)
                    onOfflineAreasClicked()
                },
            )
        }
    }
}

@Composable
private fun SheetSwipeDismissEffect(
    sheetState: SheetState,
    sheet: () -> Sheet?,
    usesSidePanel: () -> Boolean,
    onEvent: (MainUiEvents) -> Unit,
) {
    LaunchedEffect(Unit) {
        // Only a shown to hidden change is a swipe, the initial Hidden is a sheet that was not shown yet
        var previousValue: SheetValue? = null
        snapshotFlow { sheetState.currentValue }
            .distinctUntilChanged()
            .collect { value ->
                val previous = previousValue
                previousValue = value
                val shown = sheet() ?: return@collect
                // The sheet hides when its content moves to the side panel, which is no dismiss
                if (!shown.isStandard() || shown is Sheet.RoutePlanner || usesSidePanel()) return@collect
                val dismissed = if (shown.isPeeking()) {
                    previous != null && previous != SheetValue.Hidden && value == SheetValue.Hidden
                } else {
                    previous == SheetValue.Expanded && value != SheetValue.Expanded
                }
                if (dismissed) {
                    onEvent(MainUiEvents.SheetSwipeDismissed(shown))
                }
            }
    }
}

private fun Sheet.isPeeking(): Boolean = this is Sheet.Gpx || this is Sheet.PlaceDetails

/**
 * The modal sheet's visible height once it settles, from its top edge: its content also measures the inset below the
 * screen edge. Null while it is hidden or opening, so the camera waits for it.
 */
@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
private fun SettledModalSheetHeightEffect(
    sheetState: SheetState,
    isShown: Boolean,
    containerHeight: Dp,
    onHeightChange: (Dp?) -> Unit,
) {
    val density = LocalDensity.current
    val currentOnHeightChange by rememberUpdatedState(onHeightChange)
    LaunchedEffect(isShown, containerHeight) {
        currentOnHeightChange(null)
        if (!isShown) return@LaunchedEffect
        snapshotFlow {
            runCatching { sheetState.requireOffset() }.getOrNull()
                ?.takeIf { sheetState.currentValue == SheetValue.Expanded }
        }
            .filterNotNull()
            .debounce(SHEET_SETTLE_DEBOUNCE)
            .collect { offset -> currentOnHeightChange(containerHeight - with(density) { offset.toDp() }) }
    }
}

private fun Sheet?.offlineAreaHighlight(): OfflineAreaHighlight? =
    when (this) {
        is Sheet.OfflineDownload -> highlight
        is Sheet.OfflineAreaDraw -> highlight
        else -> null
    }

/**
 * The offline sheet the camera leaves room for: the drawing's panel or the download sheet.
 */
private fun offlineSheetHeight(sheet: Sheet?, downloadSheetHeight: Dp?, drawPanelHeight: Dp?): Dp? =
    if (sheet is Sheet.OfflineAreaDraw) drawPanelHeight else downloadSheetHeight

private fun sheetPeekHeight(sheet: Sheet?, gpxPeekHeight: Dp, placeDetailsPeekHeight: Dp): Dp =
    when (sheet) {
        is Sheet.Gpx -> gpxPeekHeight
        is Sheet.PlaceDetails -> placeDetailsPeekHeight
        else -> 0.dp
    }

@OptIn(ExperimentalMaterial3Api::class)
private suspend fun syncSheetStates(
    sheet: Sheet?,
    modalSheetState: SheetState,
    standardSheetState: SheetState,
): Boolean =
    when {
        sheet is Sheet.RoutePlanner -> {
            modalSheetState.hide()
            standardSheetState.hide()
            false
        }
        sheet != null && sheet.isStandard() -> {
            modalSheetState.hide()
            if (sheet.isPeeking()) standardSheetState.partialExpand() else standardSheetState.expand()
            false
        }
        sheet != null && sheet.isModal() -> {
            standardSheetState.hide()
            true
        }
        else -> {
            modalSheetState.hide()
            standardSheetState.hide()
            false
        }
    }

private fun routePlannerMapInset(
    sheet: Sheet?,
    detent: RoutePlannerDetent,
    minimizedHeight: Dp,
    expandedHeight: Dp,
    isHintShown: Boolean,
    maxInset: Dp,
): Dp? {
    if (sheet !is Sheet.RoutePlanner) return null
    val hintOffset = if (isHintShown) Dimens.RoutePlannerHintCameraOffset else 0.dp
    val sheetHeight = if (detent == RoutePlannerDetent.MINIMIZED) minimizedHeight else expandedHeight
    // Past this the route would only shrink into a thin strip, so it frames higher and runs under the sheet
    return minOf(sheetHeight + hintOffset, maxInset)
}

@Composable
private fun MainSidePanelLayer(
    uiState: MainUiState,
    sheet: Sheet?,
    panelLists: SidePanelListController,
    onEvent: (MainUiEvents) -> Unit,
    onLocationIqClicked: () -> Unit,
    onGpxGuideClicked: () -> Unit,
) {
    MapSidePanelHost(
        sheet = sheet,
        list = panelLists.list,
        listContent = { list, isPushed ->
            SidePanelListPage(
                list = list,
                isPushed = isPushed,
                onClose = panelLists::close,
                onEvent = onEvent,
                onGpxGuideClicked = onGpxGuideClicked,
            )
        },
    ) { shownSheet, maxHeight ->
        MainStandardBottomSheet(
            uiState = uiState.copy(sheet = shownSheet),
            sheetState = null,
            onEvent = onEvent,
            onGpxCollectionClicked = { panelLists.open(SidePanelList.GPX_COLLECTION) },
            onPlaceHistoryClicked = { panelLists.open(SidePanelList.PLACE_HISTORY) },
            onDestinationsClicked = { panelLists.open(SidePanelList.DESTINATIONS) },
            onLocationIqClicked = onLocationIqClicked,
            onGpxPeekHeightMeasured = {},
            onPlaceDetailsPeekHeightMeasured = {},
            oktSheetHeight = maxHeight,
            landscapesSheetHeights = LandscapesSheetHeights(
                collapsed = maxHeight,
                expanded = maxHeight,
                isExpandable = false,
            ),
        )
    }
}

@Composable
private fun RoutePlannerLayer(
    sheet: Sheet.RoutePlanner?,
    isInSidePanel: Boolean,
    hint: RoutePlannerHint?,
    mapEvent: RoutePlannerMapEvent?,
    detent: RoutePlannerDetent,
    onDetentChange: (RoutePlannerDetent) -> Unit,
    maxExpandedHeight: Dp,
    onEvent: (MainUiEvents) -> Unit,
    onLocationIqClicked: () -> Unit,
    onMinimizedHeightMeasured: (Dp) -> Unit,
    onExpandedHeightMeasured: (Dp) -> Unit,
) {
    AnimatedContent(
        targetState = sheet,
        transitionSpec = {
            if (isInSidePanel) {
                (sidePanelEnterTransition() togetherWith sidePanelExitTransition()).using(null)
            } else {
                (slideInVertically { it } togetherWith slideOutVertically { it }).using(null)
            }
        },
        // Each mode has its own ViewModel, so switching between them composes a new sheet
        contentKey = { it?.mode },
        label = "routePlannerSheet",
    ) { target ->
        target?.let {
            // Reset after the slide-out, so the closing sheet keeps its detent while it leaves
            DisposableEffect(Unit) {
                onDispose { onDetentChange(RoutePlannerDetent.EXPANDED) }
            }
            // A planner opened over the open one (route link, GPX replan) starts fresh: new ViewModel, new UI state
            key(it.stops, it.restored, it.mode) {
                // One owner for the sheet and the panel, so the planner keeps its session when the window resizes
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides rememberViewModelStoreOwner(),
                ) {
                    RoutePlannerSheetOverlay(
                        hint = hint,
                        stops = it.stops,
                        restored = it.restored,
                        mode = it.mode,
                        mapEvent = mapEvent,
                        detent = detent,
                        onDetentChange = onDetentChange,
                        maxExpandedHeight = maxExpandedHeight,
                        isInSidePanel = isInSidePanel,
                        onEvent = onEvent,
                        onLocationIqClicked = onLocationIqClicked,
                        onMinimizedHeightMeasured = onMinimizedHeightMeasured,
                        onExpandedHeightMeasured = onExpandedHeightMeasured,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutePlannerSheetOverlay(
    hint: RoutePlannerHint?,
    stops: List<RoutePlannerWaypoint>,
    restored: RoutePlannerSession?,
    mode: RoutePlannerMode,
    mapEvent: RoutePlannerMapEvent?,
    detent: RoutePlannerDetent,
    onDetentChange: (RoutePlannerDetent) -> Unit,
    maxExpandedHeight: Dp,
    isInSidePanel: Boolean,
    onEvent: (MainUiEvents) -> Unit,
    onLocationIqClicked: () -> Unit,
    onMinimizedHeightMeasured: (Dp) -> Unit,
    onExpandedHeightMeasured: (Dp) -> Unit,
) {
    // Keeps the last hint while it animates out
    var shownHint by remember { mutableStateOf(hint) }
    if (hint != null && hint != shownHint) shownHint = hint
    val hintCard: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = hint != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Large, vertical = Dimens.Medium),
                contentAlignment = Alignment.Center,
            ) {
                shownHint?.let {
                    RoutePlannerHintCard(
                        hint = it,
                        onDismiss = { onEvent(MainUiEvents.RoutePlannerHintDismissed) },
                    )
                }
            }
        }
    }
    val isShortPanel = isInSidePanel && isShortWindow()
    val content: @Composable (Modifier, RoutePlannerReveal) -> Unit = { contentModifier, reveal ->
        RoutePlannerSheetContent(
            stops = stops,
            restored = restored,
            mode = mode,
            mapEvent = mapEvent,
            detent = detent,
            onDetentChange = onDetentChange,
            onEvent = onEvent,
            onLocationIqClicked = onLocationIqClicked,
            onMinimizedHeightMeasured = onMinimizedHeightMeasured,
            onExpandedHeightMeasured = onExpandedHeightMeasured,
            modifier = contentModifier,
            reveal = reveal,
            isCompact = isShortPanel,
        )
    }
    if (isInSidePanel) {
        SidePanelArea {
            Column(
                modifier = Modifier.width(Dimens.SidePanelWidth),
                verticalArrangement = Arrangement.Bottom,
            ) {
                hintCard()
                MapSidePanel(
                    isFullHeight = false,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    content(Modifier, remember(detent) { RoutePlannerReveal.fixed(detent) })
                }
            }
        }
    } else {
        RoutePlannerSheet(
            detent = detent,
            onDetentChange = onDetentChange,
            maxExpandedHeight = maxExpandedHeight,
            aboveSheet = hintCard,
            content = content,
        )
    }
}

@Composable
private fun RoutePlannerSheetContent(
    stops: List<RoutePlannerWaypoint>,
    restored: RoutePlannerSession?,
    mode: RoutePlannerMode,
    mapEvent: RoutePlannerMapEvent?,
    detent: RoutePlannerDetent,
    onDetentChange: (RoutePlannerDetent) -> Unit,
    onEvent: (MainUiEvents) -> Unit,
    onLocationIqClicked: () -> Unit,
    onMinimizedHeightMeasured: (Dp) -> Unit,
    onExpandedHeightMeasured: (Dp) -> Unit,
    reveal: RoutePlannerReveal,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val context = LocalContext.current
    RoutePlannerBottomSheet(
        stops = stops,
        restored = restored,
        mode = mode,
        mapEvent = mapEvent,
        detent = detent,
        onDetentChange = onDetentChange,
        onLocationIqClick = onLocationIqClicked,
        onMinimizedHeightMeasured = onMinimizedHeightMeasured,
        onExpandedHeightMeasured = onExpandedHeightMeasured,
        modifier = modifier,
        reveal = reveal,
        isCompact = isCompact,
        onRoutePlanUpdated = { routePlan, markers, isAwaitingRoutePlan, isRoutePlanLoading ->
            onEvent(
                MainUiEvents.RoutePlanUpdated(
                    routePlan,
                    markers,
                    isAwaitingRoutePlan,
                    isRoutePlanLoading,
                    mode,
                ),
            )
        },
        onSessionChanged = { session -> onEvent(MainUiEvents.RoutePlannerStateChanged(session)) },
        onPickOnMapChanged = { onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(it)) },
        onMoveStopChanged = { onEvent(MainUiEvents.RoutePlannerMoveStopChanged(it)) },
        onSelectedStopChanged = { onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(it)) },
        onEffect = { effect ->
            when (effect) {
                is RoutePlannerUiEffects.RoutePlanSaved -> {
                    onEvent(GpxUiEvents.RoutePlanGpxSaved(effect.fileUri))
                }
                RoutePlannerUiEffects.MinimizeSheet -> onDetentChange(RoutePlannerDetent.MINIMIZED)
                RoutePlannerUiEffects.Close -> onEvent(MainUiEvents.SheetDismissed)
                RoutePlannerUiEffects.RoutePlanSaveFailed -> Unit
                is RoutePlannerUiEffects.OpenUrl -> context.openUrl(effect.url)
            }
        },
    )
}

@Composable
private fun MainStandardBottomSheet(
    uiState: MainUiState,
    sheetState: SheetState?,
    onEvent: (MainUiEvents) -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onPlaceHistoryClicked: () -> Unit,
    onDestinationsClicked: () -> Unit,
    onLocationIqClicked: () -> Unit,
    onGpxPeekHeightMeasured: (Dp) -> Unit,
    onPlaceDetailsPeekHeightMeasured: (Dp) -> Unit,
    oktSheetHeight: Dp,
    landscapesSheetHeights: LandscapesSheetHeights,
) {
    NavigationBarContrastEffect(isSheetBehindBar = sheetState != null && uiState.sheet != null)
    val coroutineScope = rememberCoroutineScope()
    // In the side panel there is no sheet to hide first
    val hideThen: (MainUiEvents?) -> Unit = { event ->
        coroutineScope.launch {
            sheetState?.hide()
            event?.let(onEvent)
        }
    }
    when (val sheet = uiState.sheet) {
        is Sheet.Gpx -> {
            GpxDetailsBottomSheet(
                gpxDetails = sheet.gpxDetails,
                isRouteVisible = uiState.mapUiState.gpxRouteVisible,
                onStartClick = {
                    onEvent(GpxUiEvents.GpxStartNavigationClicked)
                },
                onRouteVisibilityClick = {
                    onEvent(GpxUiEvents.GpxRouteVisibilityToggled)
                },
                onNavigateToStart = {
                    onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.START))
                },
                onNavigateToEnd = {
                    onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.END))
                },
                onShareClick = {
                    onEvent(GpxUiEvents.GpxShareClicked)
                },
                onReverseDirectionClick = {
                    onEvent(GpxUiEvents.GpxDirectionReversed)
                },
                onOfflineDownloadClick = { hideThen(GpxUiEvents.GpxOfflineDownloadClicked) },
                onCloseClick = { hideThen(GpxUiEvents.GpxCloseClicked) },
                onCollapsedHeightMeasured = onGpxPeekHeightMeasured,
            )
        }
        is Sheet.Okt -> {
            uiState.mapUiState.okt?.let { okt ->
                OktBottomSheet(
                    okt = okt,
                    sheetHeight = oktSheetHeight,
                    onSectionClick = { onEvent(OktUiEvents.OktSectionClicked(it)) },
                    onSectionStartClick = { onEvent(OktUiEvents.OktSectionStartClicked(it)) },
                    onSectionWebsiteClick = { onEvent(OktUiEvents.OktSectionWebsiteClicked(it)) },
                    onSectionReverseClick = { onEvent(OktUiEvents.OktSectionReverseClicked(it)) },
                    onStampClick = { onEvent(OktUiEvents.OktMarkerClicked(it)) },
                    onCloseClick = { hideThen(OktUiEvents.OktCloseClicked) },
                )
            }
        }
        is Sheet.Landscapes -> {
            uiState.mapUiState.landscapes?.let { landscapes ->
                LandscapesBottomSheet(
                    landscapes = landscapes,
                    sheetHeights = landscapesSheetHeights,
                    onLandscapeClick = { onEvent(LandscapesUiEvents.LandscapeClicked(it)) },
                    onCategoryClick = { onEvent(LandscapesUiEvents.CategoryClicked(it)) },
                    onShowAllClick = { onEvent(LandscapesUiEvents.LandscapesShowAllClicked) },
                    onDestinationClick = { onEvent(LandscapesUiEvents.LandscapesDestinationClicked(it)) },
                    onCloseClick = { hideThen(LandscapesUiEvents.LandscapesCloseClicked) },
                    onSwipeDown = { hideThen(null) },
                )
            }
        }
        is Sheet.PlaceDetails -> {
            uiState.mapUiState.placeDetails?.let { placeDetails ->
                PlaceDetailsBottomSheet(
                    placeDetails = placeDetails,
                    routePlanStopCount = uiState.mapUiState.routeStops.size,
                    onRoutePlanClick = {
                        onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)
                    },
                    onMapsNavigationClick = {
                        onEvent(MainUiEvents.PlaceDetailsMapsNavigationClicked)
                    },
                    onOfflineAreaClick = {
                        onEvent(OfflineAreaUiEvents.PlaceDetailsOfflineAreaClicked)
                    },
                    onCloseClick = { hideThen(MainUiEvents.PlaceDetailsCloseClicked) },
                    onCollapsedHeightMeasured = onPlaceDetailsPeekHeightMeasured,
                )
            }
        }
        is Sheet.Search -> {
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides rememberViewModelStoreOwner(),
            ) {
                SearchBottomSheet(
                    isSheetExpanded = sheetState?.rememberIsNearlyExpanded() ?: true,
                    // A hidden sheet reports its own swipe dismiss, the panel has none
                    onCloseClick = {
                        hideThen(MainUiEvents.SheetSwipeDismissed(sheet).takeIf { sheetState == null })
                    },
                    onPlaceSelected = { hideThen(MainUiEvents.SearchPlaceSelected(it)) },
                    onRecentPlaceSelected = { hideThen(MainUiEvents.SearchRecentPlaceSelected(it)) },
                    onSearchPlaceHistorySelected = { hideThen(MainUiEvents.SearchResultPlaceHistorySelected(it)) },
                    onDestinationSelected = { hideThen(MainUiEvents.SearchDestinationSelected(it)) },
                    onSearchDestinationSelected = { hideThen(MainUiEvents.SearchResultDestinationSelected(it)) },
                    onGpxFileSelected = { hideThen(GpxUiEvents.GpxFileReopened(it)) },
                    onSeeAllGpxClicked = {
                        onEvent(MainUiEvents.SearchSeeAllClicked(SearchSection.GPX))
                        onGpxCollectionClicked()
                    },
                    onSeeAllPlacesClicked = {
                        onEvent(MainUiEvents.SearchSeeAllClicked(SearchSection.PLACES))
                        onPlaceHistoryClicked()
                    },
                    onSeeAllDestinationsClicked = {
                        onEvent(MainUiEvents.SearchSeeAllClicked(SearchSection.DESTINATIONS))
                        onDestinationsClicked()
                    },
                    onLocationIqClicked = onLocationIqClicked,
                )
            }
        }
        is Sheet.HikingTrails -> {
            HikingTrailsBottomSheet(
                routes = sheet.routes,
                selectedRouteId = sheet.selectedRouteId,
                onRouteClick = { onEvent(HikingTrailsUiEvents.HikingTrailRouteClicked(it.id)) },
                onSymbolClick = { onEvent(HikingTrailsUiEvents.HikingTrailSymbolClicked) },
                onCloseClick = { hideThen(HikingTrailsUiEvents.HikingTrailsCloseClicked) },
            )
        }
        else -> Unit
    }
}

@Composable
private fun MainUiEffectHandler(
    mainUiEffects: Flow<MainUiEffects>,
    onShowGpxFilePicker: () -> Unit,
    onNavigateToDestinations: () -> Unit,
    onNavigateToGpxGuide: () -> Unit,
    onNavigateToGpxCollection: () -> Unit,
    onNavigateToOfflineAreas: () -> Unit,
    onRoutePlannerEvent: (RoutePlannerUiEvents) -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(mainUiEffects) {
        mainUiEffects.collect { effect ->
            when (effect) {
                MainUiEffects.NavigateToAppSettings -> context.navigateToAppSettings()
                MainUiEffects.ShowGpxFilePicker -> onShowGpxFilePicker()
                is MainUiEffects.OpenMapsNavigation -> context.navigateToDirections(effect.location)
                is MainUiEffects.RoutePlannerLocationPicked ->
                    onRoutePlannerEvent(RoutePlannerUiEvents.LocationAdded(effect.location))
                is MainUiEffects.RoutePlannerStopDragged ->
                    onRoutePlannerEvent(RoutePlannerUiEvents.StopDragged(from = effect.from, to = effect.to))
                is MainUiEffects.RoutePlannerMarkerClicked ->
                    onRoutePlannerEvent(RoutePlannerUiEvents.StopMarkerClicked(effect.location))
                MainUiEffects.RoutePlannerStopDeselected -> onRoutePlannerEvent(RoutePlannerUiEvents.StopDeselected)
                is MainUiEffects.ShareGpxFile -> context.shareGpxFile(effect.fileUri, effect.fileName)
                is MainUiEffects.OpenUrl -> context.openUrl(effect.url)
                is MainUiEffects.OpenAiAssistant -> context.openAiAssistant(effect.assistant, effect.prompt)
                is MainUiEffects.CopyAiRoutePrompt -> context.copyAiRoutePrompt(effect.prompt)
                MainUiEffects.NavigateToDestinations -> onNavigateToDestinations()
                MainUiEffects.NavigateToGpxGuide -> onNavigateToGpxGuide()
                MainUiEffects.NavigateToGpxCollection -> onNavigateToGpxCollection()
                MainUiEffects.NavigateToOfflineAreas -> onNavigateToOfflineAreas()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainModalBottomSheet(
    uiState: MainUiState,
    sheetState: SheetState,
    onEvent: (MainUiEvents) -> Unit,
    onOfflineAreasClicked: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    // A close button removes the sheet from composition without animating, unless it is hidden first
    val dismissSheet: () -> Unit = {
        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onEvent(MainUiEvents.SheetDismissed)
        }
    }

    // The menu closes first so it doesn't ride down with the sheet. An interrupted hide still sends the event,
    // but not once the screen is gone
    val dismissSheetThen: (MainUiEvents) -> Unit = { event ->
        onEvent(GpxUiEvents.GpxLayerMenuDismissed)
        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
            if (coroutineScope.isActive) onEvent(event)
        }
    }
    when (val sheet = uiState.sheet) {
        is Sheet.Layers -> {
            LayersBottomSheet(
                sheetState = sheetState,
                selectedBaseLayer = uiState.mapUiState.baseLayer,
                isHikingLayerSelected = uiState.mapUiState.hikingLayerVisible,
                isBikeLayerSelected = uiState.mapUiState.bikeLayerVisible,
                isFreemapLayerSelected = uiState.mapUiState.freemapLayerVisible,
                isGpxLayerSelected = uiState.mapUiState.gpxLayerVisible,
                isGpxLoaded = uiState.mapUiState.gpxDetails != null,
                gpxLayerMenuFiles = uiState.gpxLayerMenuFiles,
                isGpxLayerMenuVisible = uiState.isGpxLayerMenuVisible,
                onBaseLayerSelected = { onEvent(LayersUiEvents.BaseLayerSelected(it)) },
                onHikingLayerSelected = { onEvent(LayersUiEvents.HikingLayerSelected) },
                onBikeLayerSelected = { onEvent(LayersUiEvents.BikeLayerSelected) },
                onFreemapLayerSelected = { onEvent(LayersUiEvents.FreemapLayerSelected) },
                onGpxLayerSelected = { onEvent(GpxUiEvents.GpxLayerSelected) },
                onGpxLayerRemoveClick = { onEvent(GpxUiEvents.GpxLayerRemoveClicked) },
                onGpxMenuFileClick = { file ->
                    dismissSheetThen(GpxUiEvents.GpxLayerMenuFileClicked(file.fileUri))
                },
                onGpxMenuShowAllClick = { dismissSheetThen(GpxUiEvents.GpxLayerMenuShowAllClicked) },
                onGpxMenuImportClick = { dismissSheetThen(GpxUiEvents.GpxLayerMenuImportClicked) },
                onGpxMenuDismissRequest = { onEvent(GpxUiEvents.GpxLayerMenuDismissed) },
                onSettingsClick = { onEvent(MapScaleUiEvents.MapLabelScaleClicked) },
                onDismissRequest = dismissSheet,
            )
        }
        is Sheet.WhatsNew -> {
            WhatsNewBottomSheet(
                whatsNew = sheet.whatsNew,
                supporterAnimal = uiState.supporterAnimal,
                sheetState = sheetState,
                onDismissRequest = dismissSheet,
            )
        }
        Sheet.Discover -> {
            DiscoverBottomSheet(
                sheetState = sheetState,
                onHikeRecommendationClicked = { onEvent(MainUiEvents.HikeRecommendationClicked(it)) },
                onBrowseDestinationsClicked = { onEvent(MainUiEvents.DiscoverBrowseDestinationsClicked) },
                onInfoClicked = { onEvent(MainUiEvents.HikeRecommendationsInfoClicked) },
                onGpxGuideClicked = { onEvent(MainUiEvents.HikeRecommendationsGpxGuideClicked) },
                onOktTypeClicked = { onEvent(OktUiEvents.OktTypeClicked(it)) },
                onOktInfoClicked = { onEvent(OktUiEvents.OktInfoClicked) },
                onShowLandscapesClicked = { onEvent(LandscapesUiEvents.LandscapesShowClicked) },
                onShowCategoriesClicked = { onEvent(LandscapesUiEvents.CategoriesShowClicked) },
                onDismissRequest = dismissSheet,
            )
        }
        is Sheet.OfflineDownload -> {
            OfflineDownloadBottomSheet(
                source = sheet.source,
                mapUiState = uiState.mapUiState,
                sheetState = sheetState,
                onDismiss = dismissSheet,
                onManageAreasClick = {
                    dismissSheet()
                    onOfflineAreasClicked()
                },
            )
        }
        Sheet.MapLabelScale -> {
            MapLabelScaleBottomSheet(
                sheetState = sheetState,
                labelScale = uiState.mapUiState.labelScale,
                tileScale = uiState.mapUiState.tileScale,
                onFactorChanged = { onEvent(MapScaleUiEvents.MapLabelScaleChanged(it)) },
                onFactorCommitted = { onEvent(MapScaleUiEvents.MapLabelScaleCommitted(it)) },
                onTileScaleSelected = { onEvent(MapScaleUiEvents.MapTileScaleSelected(it)) },
                onHikingLayerClick = { onEvent(MapScaleUiEvents.HikingLayerSettingsClicked) },
                onDismissRequest = dismissSheet,
            )
        }
        Sheet.HikingLayerSettings -> {
            HikingLayerSettingsBottomSheet(
                sheetState = sheetState,
                settings = uiState.mapUiState.hikingLayerSettings,
                onEvent = onEvent,
                onBack = { onEvent(MapScaleUiEvents.MapLabelScaleClicked) },
                onDismissRequest = dismissSheet,
            )
        }
        Sheet.AiRoutePlanner -> {
            AiRoutePlannerBottomSheet(
                sheetState = sheetState,
                onAssistantClicked = { assistant, request, isAppInstalled ->
                    onEvent(AiRoutePlannerUiEvents.AiAssistantClicked(assistant, request, isAppInstalled))
                },
                onCopyPromptClicked = { request -> onEvent(AiRoutePlannerUiEvents.CopyPromptClicked(request)) },
                onDismissRequest = dismissSheet,
            )
        }
        else -> Unit
    }
}

@Preview
@Composable
private fun MainContentPreview() {
    HuKiTheme {
        MainContent(
            uiState = MainUiState(),
            mainUiEffects = emptyFlow(),
            mapUiEffects = emptyFlow(),
            onEvent = {},
            onMenuClicked = {},
            onSupportClicked = {},
            onLocationIqClicked = {},
            onGpxCollectionClicked = {},
            onPlaceHistoryClicked = {},
            onDestinationsClicked = {},
            onGpxGuideClicked = {},
            onOfflineAreasClicked = {},
        )
    }
}

@Preview
@Composable
private fun MainContentLoadingPreview() {
    HuKiTheme {
        MainContent(
            uiState = MainUiState(isGpxLoading = true),
            mainUiEffects = emptyFlow(),
            mapUiEffects = emptyFlow(),
            onEvent = {},
            onMenuClicked = {},
            onSupportClicked = {},
            onLocationIqClicked = {},
            onGpxCollectionClicked = {},
            onPlaceHistoryClicked = {},
            onDestinationsClicked = {},
            onGpxGuideClicked = {},
            onOfflineAreasClicked = {},
        )
    }
}
