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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import dev.icerock.moko.permissions.compose.BindEffect
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.main.AiRoutePlannerUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.GpxUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.LandscapesUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.MainUiEffects
import hu.mostoha.mobile.kmp.huki.features.main.MainUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.MainUiState
import hu.mostoha.mobile.kmp.huki.features.main.MainViewModel
import hu.mostoha.mobile.kmp.huki.features.main.MapScaleUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.OktUiEvents
import hu.mostoha.mobile.kmp.huki.features.map.MapUiEffects
import hu.mostoha.mobile.kmp.huki.features.routeplanner.RoutePlannerUiEffects
import hu.mostoha.mobile.kmp.huki.features.routeplanner.RoutePlannerUiEvents
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxSource
import hu.mostoha.mobile.kmp.huki.model.analytics.SearchSection
import hu.mostoha.mobile.kmp.huki.model.domain.GpxMapsNavigationType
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
import hu.mostoha.mobile.kmp.huki.ui.components.ShowOnLockScreenEffect
import hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner.AiRoutePlannerBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.discover.DiscoverBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.gpx.GpxDetailsBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.landscapes.LandscapesBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.landscapes.LandscapesSheetHeights
import hu.mostoha.mobile.kmp.huki.ui.features.landscapes.rememberLandscapesSheetHeights
import hu.mostoha.mobile.kmp.huki.ui.features.layers.LayersBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.map.MapContent
import hu.mostoha.mobile.kmp.huki.ui.features.maplabelscale.MapLabelScaleBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.okt.OktBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.okt.rememberOktSheetHeight
import hu.mostoha.mobile.kmp.huki.ui.features.placedetails.PlaceDetailsBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerDetent
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerHintCard
import hu.mostoha.mobile.kmp.huki.ui.features.routeplanner.RoutePlannerMapEvent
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MainScreen(
    onMenuClicked: () -> Unit,
    onSupportClicked: () -> Unit,
    onLocationIqClicked: () -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onPlaceHistoryClicked: () -> Unit,
    onDestinationsClicked: () -> Unit,
    onGpxGuideClicked: () -> Unit,
    openGpxUri: String? = null,
    onOpenGpxConsumed: () -> Unit = {},
    replanGpxUri: String? = null,
    onReplanGpxConsumed: () -> Unit = {},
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
    var routePlannerPeekHeight by remember { mutableStateOf(Dimens.RoutePlannerPeekHeight) }
    var routePlannerExpandedHeight by remember { mutableStateOf(Dimens.RoutePlannerPeekHeight) }
    var routePlannerMapEvent by remember { mutableStateOf<RoutePlannerMapEvent?>(null) }
    val oktSheetHeight = rememberOktSheetHeight()
    val landscapesSheetHeights = rememberLandscapesSheetHeights()

    val gpxFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { onEvent(GpxUiEvents.GpxFileSelected(it.toString(), GpxSource.LAYERS)) }
        },
    )

    LaunchedEffect(Unit) {
        // Only a shown to hidden change is a swipe, the initial Hidden is a sheet that was not shown yet
        var previousValue: SheetValue? = null
        snapshotFlow { standardSheetScaffoldState.bottomSheetState.currentValue }
            .distinctUntilChanged()
            .collect { value ->
                val previous = previousValue
                previousValue = value
                val sheet = currentSheet ?: return@collect
                if (!sheet.isStandard() || sheet is Sheet.RoutePlanner) return@collect
                val dismissed = if (sheet.isPeeking()) {
                    previous != null && previous != SheetValue.Hidden && value == SheetValue.Hidden
                } else {
                    previous == SheetValue.Expanded && value != SheetValue.Expanded
                }
                if (dismissed) {
                    onEvent(MainUiEvents.SheetSwipeDismissed(sheet))
                }
            }
    }

    LaunchedEffect(uiState.sheet) {
        val sheet = uiState.sheet
        if (sheet is Sheet.RoutePlanner) {
            routePlannerDetent = RoutePlannerDetent.EXPANDED
        } else {
            routePlannerMapEvent = null
        }
        showModalBottomSheet = syncSheetStates(
            sheet = sheet,
            modalSheetState = modalSheetState,
            standardSheetState = standardSheetState,
        )
    }

    MainUiEffectHandler(
        mainUiEffects = mainUiEffects,
        onShowGpxFilePicker = { gpxFilePickerLauncher.launch(arrayOf("*/*")) },
        onNavigateToDestinations = onDestinationsClicked,
        onNavigateToGpxGuide = onGpxGuideClicked,
        onNavigateToGpxCollection = onGpxCollectionClicked,
        onRoutePlannerEvent = { event ->
            routePlannerMapEvent = RoutePlannerMapEvent(id = (routePlannerMapEvent?.id ?: 0L) + 1, event = event)
        },
    )

    BottomSheetScaffold(
        scaffoldState = standardSheetScaffoldState,
        sheetPeekHeight = sheetPeekHeight(sheet = uiState.sheet, gpxPeekHeight = gpxSheetPeekHeight),
        sheetDragHandle = null,
        sheetSwipeEnabled = true,
        sheetContainerColor = Color.Transparent,
        sheetShadowElevation = 0.dp,
        sheetContent = {
            MainStandardBottomSheet(
                uiState = uiState,
                sheetState = standardSheetState,
                onEvent = onEvent,
                onGpxCollectionClicked = onGpxCollectionClicked,
                onPlaceHistoryClicked = onPlaceHistoryClicked,
                onDestinationsClicked = onDestinationsClicked,
                onLocationIqClicked = onLocationIqClicked,
                onGpxPeekHeightMeasured = { gpxSheetPeekHeight = it },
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
                altitude = uiState.myLocationState.altitude,
                routePlannerBottomInset = routePlannerMapInset(
                    sheet = uiState.sheet,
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
            )
            FloatingActionContainer(
                mainUiState = uiState,
                onSearchClicked = {
                    onEvent(MainUiEvents.SearchClicked)
                },
                onLayersClicked = {
                    onEvent(MainUiEvents.LayersClicked)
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
            AnimatedContent(
                targetState = uiState.sheet as? Sheet.RoutePlanner,
                transitionSpec = {
                    (slideInVertically { it } togetherWith slideOutVertically { it }).using(null)
                },
                // Each mode has its own ViewModel, so switching between them composes a new sheet
                contentKey = { it?.mode },
                label = "routePlannerSheet",
            ) { sheet ->
                sheet?.let {
                    // Reset after the slide-out, so the closing sheet keeps its detent while it leaves
                    DisposableEffect(Unit) {
                        onDispose { routePlannerDetent = RoutePlannerDetent.EXPANDED }
                    }
                    RoutePlannerSheetOverlay(
                        hint = uiState.visibleRoutePlannerHint.takeUnless { isRoutePlannerAtMaxHeight },
                        stops = sheet.stops,
                        restored = sheet.restored,
                        mode = sheet.mode,
                        mapEvent = routePlannerMapEvent,
                        detent = routePlannerDetent,
                        onDetentChange = { routePlannerDetent = it },
                        maxExpandedHeight = routePlannerMaxHeight,
                        onEvent = onEvent,
                        onLocationIqClicked = onLocationIqClicked,
                        onMinimizedHeightMeasured = { routePlannerPeekHeight = it },
                        onExpandedHeightMeasured = { routePlannerExpandedHeight = it },
                    )
                }
            }
            if (showModalBottomSheet) {
                MainModalBottomSheet(
                    uiState = uiState,
                    sheetState = modalSheetState,
                    onEvent = onEvent,
                )
            }
            uiState.alert?.let { alert ->
                AlertDialog(
                    onDismissRequest = {
                        onEvent(MainUiEvents.AlertDismissed)
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onEvent(MainUiEvents.AlertDismissed)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(text = mokoString(SharedRes.strings.alert_ok))
                        }
                    },
                    title = {
                        Text(
                            text = mokoString(alert.title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    },
                    text = {
                        Text(text = mokoString(alert.message))
                    },
                )
            }
        }
    }
}

private fun Sheet.isPeeking(): Boolean = this is Sheet.Gpx

private fun sheetPeekHeight(sheet: Sheet?, gpxPeekHeight: Dp): Dp =
    when (sheet) {
        is Sheet.Gpx -> gpxPeekHeight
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
private fun RoutePlannerSheetOverlay(
    hint: RoutePlannerHint?,
    stops: List<RoutePlannerWaypoint>,
    restored: RoutePlannerSession?,
    mode: RoutePlannerMode,
    mapEvent: RoutePlannerMapEvent?,
    detent: RoutePlannerDetent,
    onDetentChange: (RoutePlannerDetent) -> Unit,
    maxExpandedHeight: Dp,
    onEvent: (MainUiEvents) -> Unit,
    onLocationIqClicked: () -> Unit,
    onMinimizedHeightMeasured: (Dp) -> Unit,
    onExpandedHeightMeasured: (Dp) -> Unit,
) {
    val context = LocalContext.current
    // Keeps the last hint while it animates out
    var shownHint by remember { mutableStateOf(hint) }
    if (hint != null && hint != shownHint) shownHint = hint
    RoutePlannerSheet(
        detent = detent,
        onDetentChange = onDetentChange,
        maxExpandedHeight = maxExpandedHeight,
        aboveSheet = {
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
        },
    ) { sheetModifier, reveal ->
        // A planner opened over the open one (route link, GPX replan) starts fresh: new ViewModel, new UI state
        key(stops, restored, mode) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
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
                    modifier = sheetModifier,
                    reveal = reveal,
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
        }
    }
}

@Composable
private fun MainStandardBottomSheet(
    uiState: MainUiState,
    sheetState: SheetState,
    onEvent: (MainUiEvents) -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onPlaceHistoryClicked: () -> Unit,
    onDestinationsClicked: () -> Unit,
    onLocationIqClicked: () -> Unit,
    onGpxPeekHeightMeasured: (Dp) -> Unit,
    oktSheetHeight: Dp,
    landscapesSheetHeights: LandscapesSheetHeights,
) {
    val coroutineScope = rememberCoroutineScope()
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
                onCloseClick = {
                    coroutineScope.launch {
                        sheetState.hide()
                        onEvent(GpxUiEvents.GpxCloseClicked)
                    }
                },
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
                    onCloseClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(OktUiEvents.OktCloseClicked)
                        }
                    },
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
                    onCloseClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(LandscapesUiEvents.LandscapesCloseClicked)
                        }
                    },
                    onSwipeDown = { coroutineScope.launch { sheetState.hide() } },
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
                    onCloseClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(MainUiEvents.PlaceDetailsCloseClicked)
                        }
                    },
                )
            }
        }
        is Sheet.Search -> {
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides rememberViewModelStoreOwner(),
            ) {
                SearchBottomSheet(
                    isSheetExpanded = sheetState.rememberIsNearlyExpanded(),
                    onCloseClick = {
                        coroutineScope.launch { sheetState.hide() }
                    },
                    onPlaceSelected = { place ->
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(MainUiEvents.SearchPlaceSelected(place))
                        }
                    },
                    onRecentPlaceSelected = { place ->
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(MainUiEvents.SearchRecentPlaceSelected(place))
                        }
                    },
                    onSearchPlaceHistorySelected = { place ->
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(MainUiEvents.SearchResultPlaceHistorySelected(place))
                        }
                    },
                    onDestinationSelected = { destination ->
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(MainUiEvents.SearchDestinationSelected(destination))
                        }
                    },
                    onSearchDestinationSelected = { destination ->
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(MainUiEvents.SearchResultDestinationSelected(destination))
                        }
                    },
                    onGpxFileSelected = { fileUri ->
                        coroutineScope.launch {
                            sheetState.hide()
                            onEvent(GpxUiEvents.GpxFileReopened(fileUri))
                        }
                    },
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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainModalBottomSheet(uiState: MainUiState, sheetState: SheetState, onEvent: (MainUiEvents) -> Unit) {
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
                onBaseLayerSelected = { onEvent(MainUiEvents.BaseLayerSelected(it)) },
                onHikingLayerSelected = { onEvent(MainUiEvents.HikingLayerSelected) },
                onBikeLayerSelected = { onEvent(MainUiEvents.BikeLayerSelected) },
                onFreemapLayerSelected = { onEvent(MainUiEvents.FreemapLayerSelected) },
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
        Sheet.MapLabelScale -> {
            MapLabelScaleBottomSheet(
                sheetState = sheetState,
                labelScale = uiState.mapUiState.labelScale,
                tileScale = uiState.mapUiState.tileScale,
                onFactorChanged = { onEvent(MapScaleUiEvents.MapLabelScaleChanged(it)) },
                onFactorCommitted = { onEvent(MapScaleUiEvents.MapLabelScaleCommitted(it)) },
                onTileScaleSelected = { onEvent(MapScaleUiEvents.MapTileScaleSelected(it)) },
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
        )
    }
}
