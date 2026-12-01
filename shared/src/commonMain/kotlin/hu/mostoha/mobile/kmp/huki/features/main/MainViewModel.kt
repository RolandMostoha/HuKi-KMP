package hu.mostoha.mobile.kmp.huki.features.main

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.location.LOCATION
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.map.LandscapesGrouping
import hu.mostoha.mobile.kmp.huki.features.map.LandscapesUiState
import hu.mostoha.mobile.kmp.huki.features.map.MapUiEffects
import hu.mostoha.mobile.kmp.huki.features.map.MapUiState
import hu.mostoha.mobile.kmp.huki.features.map.OktUiState
import hu.mostoha.mobile.kmp.huki.logger.toLogString
import hu.mostoha.mobile.kmp.huki.logger.trimLongLists
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxShareSource
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxSource
import hu.mostoha.mobile.kmp.huki.model.analytics.Layer
import hu.mostoha.mobile.kmp.huki.model.analytics.PlaceDetailsSource
import hu.mostoha.mobile.kmp.huki.model.analytics.RouteLinkSource
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.analytics.SearchSection
import hu.mostoha.mobile.kmp.huki.model.domain.Alert
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.CameraTarget
import hu.mostoha.mobile.kmp.huki.model.domain.ContentPadding
import hu.mostoha.mobile.kmp.huki.model.domain.Destination
import hu.mostoha.mobile.kmp.huki.model.domain.DomainException
import hu.mostoha.mobile.kmp.huki.model.domain.EmptyGpxContentException
import hu.mostoha.mobile.kmp.huki.model.domain.FeatureSession
import hu.mostoha.mobile.kmp.huki.model.domain.GpxDetails
import hu.mostoha.mobile.kmp.huki.model.domain.GpxMapsNavigationType
import hu.mostoha.mobile.kmp.huki.model.domain.GpxWaypoint
import hu.mostoha.mobile.kmp.huki.model.domain.HikeRecommendation
import hu.mostoha.mobile.kmp.huki.model.domain.HikingLayerSettings
import hu.mostoha.mobile.kmp.huki.model.domain.IncomingLink
import hu.mostoha.mobile.kmp.huki.model.domain.LandscapeOutlines
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MainSession
import hu.mostoha.mobile.kmp.huki.model.domain.MapLabelScale
import hu.mostoha.mobile.kmp.huki.model.domain.MapPoi
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationStatus
import hu.mostoha.mobile.kmp.huki.model.domain.NonGpxFileException
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.domain.OktInfoWindowData
import hu.mostoha.mobile.kmp.huki.model.domain.OktLine
import hu.mostoha.mobile.kmp.huki.model.domain.OktMarker
import hu.mostoha.mobile.kmp.huki.model.domain.OktSectionGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OktTrail
import hu.mostoha.mobile.kmp.huki.model.domain.OktType
import hu.mostoha.mobile.kmp.huki.model.domain.OsmType
import hu.mostoha.mobile.kmp.huki.model.domain.Place
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceDetails
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLink
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlan
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerHint
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerMode
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerProfile
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerSession
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerWaypoint
import hu.mostoha.mobile.kmp.huki.model.domain.RouteProgress
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.model.domain.isModal
import hu.mostoha.mobile.kmp.huki.model.domain.toLocations
import hu.mostoha.mobile.kmp.huki.model.mapper.toBlueTrail
import hu.mostoha.mobile.kmp.huki.model.mapper.toHikeRecommender
import hu.mostoha.mobile.kmp.huki.model.mapper.toInfoViewData
import hu.mostoha.mobile.kmp.huki.model.mapper.toInfoWindowTitle
import hu.mostoha.mobile.kmp.huki.model.mapper.toLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toMainSession
import hu.mostoha.mobile.kmp.huki.model.mapper.toMyLocationMode
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineAreaHighlight
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.mapper.toOktLine
import hu.mostoha.mobile.kmp.huki.model.mapper.toOktMarkers
import hu.mostoha.mobile.kmp.huki.model.mapper.toOktSectionItem
import hu.mostoha.mobile.kmp.huki.model.mapper.toPlace
import hu.mostoha.mobile.kmp.huki.model.mapper.toReplanStops
import hu.mostoha.mobile.kmp.huki.model.mapper.toRestoredFeature
import hu.mostoha.mobile.kmp.huki.model.mapper.toReverseGeocodedPlace
import hu.mostoha.mobile.kmp.huki.model.mapper.toRoutePlannerSession
import hu.mostoha.mobile.kmp.huki.model.mapper.toRoutePlannerWaypoint
import hu.mostoha.mobile.kmp.huki.model.mapper.toScreen
import hu.mostoha.mobile.kmp.huki.model.mapper.toTrailRoutes
import hu.mostoha.mobile.kmp.huki.model.mapper.toUrl
import hu.mostoha.mobile.kmp.huki.model.mapper.withBaseLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.withDistanceFrom
import hu.mostoha.mobile.kmp.huki.model.mapper.withoutGpx
import hu.mostoha.mobile.kmp.huki.model.mapper.withoutLandscapes
import hu.mostoha.mobile.kmp.huki.model.mapper.withoutRoutePlan
import hu.mostoha.mobile.kmp.huki.model.network.NetworkResult
import hu.mostoha.mobile.kmp.huki.repository.DestinationRepository
import hu.mostoha.mobile.kmp.huki.repository.GeocodingRepository
import hu.mostoha.mobile.kmp.huki.repository.GpxRepository
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore
import hu.mostoha.mobile.kmp.huki.repository.LandscapeRepository
import hu.mostoha.mobile.kmp.huki.repository.LocationLinkResolver
import hu.mostoha.mobile.kmp.huki.repository.LocationLinkResult
import hu.mostoha.mobile.kmp.huki.repository.MapCameraStore
import hu.mostoha.mobile.kmp.huki.repository.OktRepository
import hu.mostoha.mobile.kmp.huki.repository.PlaceHistoryRepository
import hu.mostoha.mobile.kmp.huki.repository.SettingsRepository
import hu.mostoha.mobile.kmp.huki.repository.StoredTileIndex
import hu.mostoha.mobile.kmp.huki.repository.SupporterRepository
import hu.mostoha.mobile.kmp.huki.repository.UnfinishedOfflineDownloads
import hu.mostoha.mobile.kmp.huki.repository.WhatsNewRepository
import hu.mostoha.mobile.kmp.huki.repository.supporterAnimal
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.CrashlyticsService
import hu.mostoha.mobile.kmp.huki.service.LocationMonitoringService
import hu.mostoha.mobile.kmp.huki.service.locations
import hu.mostoha.mobile.kmp.huki.service.locationsWithLastKnown
import hu.mostoha.mobile.kmp.huki.util.AiRoutePrompt
import hu.mostoha.mobile.kmp.huki.util.AppLaunchConfig
import hu.mostoha.mobile.kmp.huki.util.DistanceInfoWindowConfig
import hu.mostoha.mobile.kmp.huki.util.FeatureFlags
import hu.mostoha.mobile.kmp.huki.util.GpxDistanceTracker
import hu.mostoha.mobile.kmp.huki.util.LocationLinkParser
import hu.mostoha.mobile.kmp.huki.util.MapConstants.HUNGARY_BOUNDING_BOX
import hu.mostoha.mobile.kmp.huki.util.MapConstants.PLACE_DEFAULT_CAMERA_ZOOM
import hu.mostoha.mobile.kmp.huki.util.MyLocationCameraAnimation
import hu.mostoha.mobile.kmp.huki.util.OverviewCameraAnimation
import hu.mostoha.mobile.kmp.huki.util.OverviewCameraTransition
import hu.mostoha.mobile.kmp.huki.util.RouteLinkParser
import hu.mostoha.mobile.kmp.huki.util.RoutePlanConstants
import hu.mostoha.mobile.kmp.huki.util.TrackPosition
import hu.mostoha.mobile.kmp.huki.util.corridorOutline
import hu.mostoha.mobile.kmp.huki.util.distanceBetween
import hu.mostoha.mobile.kmp.huki.util.encodeSession
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.formatter.TravelTimeFormatter
import hu.mostoha.mobile.kmp.huki.util.manualOfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.util.nearestIndexTo
import hu.mostoha.mobile.kmp.huki.util.registerMainSession
import hu.mostoha.mobile.kmp.huki.util.restoreMainSession
import hu.mostoha.mobile.kmp.huki.util.reversed
import hu.mostoha.mobile.kmp.huki.util.toCorridorOutline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.spatialk.units.extensions.inMeters
import org.maplibre.spatialk.units.extensions.meters
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class MainViewModel(
    val permissionsController: PermissionsController,
    val gpxRepository: GpxRepository,
    private val placeHistoryRepository: PlaceHistoryRepository,
    private val destinationRepository: DestinationRepository,
    private val geocodingRepository: GeocodingRepository,
    private val locationMonitoringService: LocationMonitoringService,
    private val settingsRepository: SettingsRepository,
    private val mapCameraStore: MapCameraStore,
    private val whatsNewRepository: WhatsNewRepository,
    private val oktRepository: OktRepository,
    private val landscapeRepository: LandscapeRepository,
    private val incomingLinkStore: IncomingLinkStore,
    private val locationLinkResolver: LocationLinkResolver,
    private val supporterRepository: SupporterRepository,
    private val storedTileIndex: StoredTileIndex,
    private val unfinishedOfflineDownloads: UnfinishedOfflineDownloads,
    private val analyticsService: AnalyticsService,
    private val crashlyticsService: CrashlyticsService,
    private val defaultDispatcher: CoroutineDispatcher,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState.Default)
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _mainUiEffects = Channel<MainUiEffects>(Channel.BUFFERED)
    val mainUiEffects: Flow<MainUiEffects> = _mainUiEffects.receiveAsFlow()

    private val _mapUiEffects = Channel<MapUiEffects>(Channel.BUFFERED)
    val mapUiEffects: Flow<MapUiEffects> = _mapUiEffects.receiveAsFlow()

    private val selectedWaypoint = MutableStateFlow<GpxWaypoint?>(null)

    private var placeDetailsJob: Job? = null
    private var offlineAreaDrawLockJob: Job? = null
    private var framedRouteStopLocations: List<Location> = emptyList()
    private val routePlannerSession = MutableStateFlow<RoutePlannerSession?>(null)

    /**
     * Emits a fresh snapshot whenever the restorable state changes, except camera moves, so iOS can save it while the
     * app is still in the foreground: a foreground termination skips the background save.
     */
    val sessionSnapshots: Flow<String> = combine(_uiState, routePlannerSession) { uiState, routePlanner ->
        val session = uiState.toMainSession(mapCameraStore.cameraPosition, cameraPadding, routePlanner)
        listOf(
            session.myLocationStatus,
            session.hikingLayerVisible,
            session.bikeLayerVisible,
            session.freemapLayerVisible,
            session.feature,
        )
    }
        .distinctUntilChanged()
        .map { sessionSnapshot() }

    /**
     * The map keeps the padding of the last camera move while panning, so the saved center is only valid with it.
     */
    private var cameraPadding: ContentPadding? = null

    /**
     * The open sheet's last camera fit, framed again when the sheets move between the bottom sheet and the side panel.
     * Any other camera move, by the user or the app, drops it.
     */
    private var lastCameraFit: MapUiEffects.UpdateCamera? = null
    private var isMapCreated = false
    private var usesSidePanel: Boolean? = null
    private var isScreenshotSceneCameraPending = false
    private var myLocation: Location? = null

    private var oktTrail: OktTrail? = null
    private var oktJob: Job? = null
    private var landscapeOutlines: LandscapeOutlines? = null
    private var landscapesJob: Job? = null
    private var gpxLayerMenuJob: Job? = null
    private var oktLocationJob: Job? = null
    private val gpxReverseMutex = Mutex()
    private var oktUserPosition: TrackPosition? = null
    private var unfinishedDownloadsHideJob: Job? = null

    init {
        initLogging()
        val hasLaunchLink = incomingLinkStore.pendingLink.value?.isOpenable() == true
        val restoredSession = initSession(hasLaunchLink)
        initMyLocation(restoredSession, hasLaunchLink)
        initDistanceMonitoring()
        initMyLocationMonitoring()
        initWhatsNew(restoredSession, hasLaunchLink)
        initUnfinishedDownloads(hasLaunchLink)
        initLaunchArgGpx()
        observeSettings(restoredSession)
        observeSheetViews()
        observeIncomingLinks()
        observeSupporter()
        observeOfflineTiles()
    }

    fun sessionSnapshot(): String =
        _uiState.value
            .toMainSession(mapCameraStore.cameraPosition, cameraPadding, routePlannerSession.value)
            .encodeSession()

    @Suppress("LongMethod")
    fun onEvent(event: MainUiEvents) {
        logEventChanges(event)
        when (event) {
            // General events
            MainUiEvents.SheetDismissed -> hideSheet()
            is MainUiEvents.SheetSwipeDismissed -> hideSheet(event.sheet)
            MainUiEvents.AlertDismissed -> dismissAlert()
            // Search events
            MainUiEvents.SearchClicked -> showSearch()
            MainUiEvents.SearchBarSupportClicked -> analyticsService.logEvent(AnalyticsEvent.SearchBarSupportClicked)
            is MainUiEvents.SearchPlaceSelected -> showSearchPlace(event.place)
            is MainUiEvents.SearchRecentPlaceSelected -> showRecentPlace(event.place)
            is MainUiEvents.SearchDestinationSelected -> showSearchDestination(event.destination)
            is MainUiEvents.SearchResultPlaceHistorySelected -> showSearchResultPlaceHistory(event.place)
            is MainUiEvents.SearchResultDestinationSelected -> showSearchResultDestination(event.destination)
            is MainUiEvents.SearchSeeAllClicked -> logSearchSeeAll(event.section)
            is MainUiEvents.DestinationSelected -> showDestinationById(event.id)
            is MainUiEvents.DestinationRouteSelected -> openDestinationRouteById(event.id)
            is MainUiEvents.HistoryPlaceSelected -> showHistoryPlace(event.osmType, event.osmId)
            // Discover events
            MainUiEvents.DiscoverClicked -> showSheet(Sheet.Discover)
            is MainUiEvents.HikeRecommendationClicked -> openHikeRecommendation(event.recommendation)
            MainUiEvents.DiscoverBrowseDestinationsClicked -> browseDestinations()
            MainUiEvents.HikeRecommendationsInfoClicked -> logHikeRecommendationsInfoOpened()
            MainUiEvents.HikeRecommendationsGpxGuideClicked -> openGpxGuide()
            is OktUiEvents -> onOktEvent(event)
            is LandscapesUiEvents -> onLandscapesEvent(event)
            is OfflineAreaUiEvents -> onOfflineAreaEvent(event)
            is AiRoutePlannerUiEvents -> onAiRoutePlannerEvent(event)
            // Map events
            is MainUiEvents.MapCameraChanged -> mapCameraStore.update(event.cameraPosition)
            MainUiEvents.MapMovedByUser -> lastCameraFit = null
            is MainUiEvents.MapLayoutChanged -> refitCameraForLayout(event.usesSidePanel)
            // Place Details events
            is MainUiEvents.MapLongClicked -> handleMapLongClick(event.location)
            is MainUiEvents.MapPoiClicked -> showMapPoi(event.poi)
            MainUiEvents.PlaceDetailsCloseClicked -> closePlaceDetails()
            MainUiEvents.PlaceDetailsRoutePlanClicked -> planRoute()
            is MainUiEvents.RouteStopClicked -> showRouteStop(event.stop)
            MainUiEvents.PlaceDetailsMapsNavigationClicked -> openPlaceMapsNavigation()
            // Route Planner events
            MainUiEvents.RoutePlannerClicked -> showRoutePlanner(_uiState.value.mapUiState.routeStops)
            MainUiEvents.RoundTripWizardClicked -> showRoundTripWizard()
            is MainUiEvents.RoutePlanUpdated -> showRoutePlan(event)
            is MainUiEvents.RoutePlannerStateChanged -> updateRoutePlannerSession(event.session)
            is MainUiEvents.RoutePlannerPickOnMapChanged -> showPickOnMapHint(event.isPickingOnMap)
            is MainUiEvents.RoutePlannerMoveStopChanged -> changeRoutePlannerStopMove(event.isMovingStop)
            is MainUiEvents.RoutePlanMarkerDragged -> dragRoutePlanMarker(event.from, event.to)
            is MainUiEvents.RoutePlanMarkerClicked -> clickRoutePlanMarker(event.location)
            MainUiEvents.MapClicked -> onMapClicked()
            is MainUiEvents.RoutePlannerSelectedStopChanged -> showSelectedRoutePlanStop(event.location)
            MainUiEvents.RoutePlannerHintDismissed -> dismissRoutePlannerHint()
            // My location events
            MainUiEvents.MyLocationClicked -> enableMyLocation()
            MainUiEvents.MyLocationLongClicked -> enableMyLocation(MyLocationStatus.FollowingLiveCompass)
            MainUiEvents.MyLocationReceived -> updateMyLocation()
            MainUiEvents.FollowingDisabled -> disableFollowing()
            MainUiEvents.MapCreated -> onMapCreated()
            MainUiEvents.CompassClicked -> resetCameraToNorth()
            MainUiEvents.ZoomInClicked -> zoom(zoomIn = true)
            MainUiEvents.ZoomOutClicked -> zoom(zoomIn = false)
            // Layers events
            is LayersUiEvents -> onLayersEvent(event)
            is MapScaleUiEvents -> onMapScaleEvent(event)
            is HikingTrailsUiEvents -> onHikingTrailsEvent(event)
            is GpxUiEvents -> onGpxEvent(event)
        }
    }

    private fun onLayersEvent(event: LayersUiEvents) {
        when (event) {
            LayersUiEvents.LayersClicked -> showSheet(Sheet.Layers)
            is LayersUiEvents.BaseLayerSelected -> selectBaseLayer(event.baseLayer)
            LayersUiEvents.HikingLayerSelected -> toggleHikingLayer()
            LayersUiEvents.BikeLayerSelected -> toggleBikeLayer()
            LayersUiEvents.FreemapLayerSelected -> toggleFreemapLayer()
        }
    }

    private fun onHikingTrailsEvent(event: HikingTrailsUiEvents) {
        when (event) {
            is HikingTrailsUiEvents.HikingTrailClicked -> showHikingTrails(event.routesJson)
            is HikingTrailsUiEvents.HikingTrailRouteClicked -> selectHikingTrailRoute(event.routeId)
            HikingTrailsUiEvents.HikingTrailSymbolClicked -> logHikingTrailSymbolClicked()
            HikingTrailsUiEvents.HikingTrailsCloseClicked -> closeHikingTrails()
        }
    }

    private fun onGpxEvent(event: GpxUiEvents) {
        when (event) {
            GpxUiEvents.GpxLayerSelected -> switchGpxLayer()
            GpxUiEvents.GpxLayerRemoveClicked -> removeGpxLayer()
            GpxUiEvents.GpxLayerMenuDismissed -> dismissGpxLayerMenu()
            is GpxUiEvents.GpxLayerMenuFileClicked -> openGpxLayerMenuFile(event.uri)
            GpxUiEvents.GpxLayerMenuShowAllClicked -> openGpxLayerMenuShowAll()
            GpxUiEvents.GpxLayerMenuImportClicked -> openGpxLayerMenuImport()
            GpxUiEvents.GpxStartNavigationClicked -> startGpxNavigation()
            is GpxUiEvents.GpxMapsNavigationClicked -> openMapsNavigation(event.type)
            GpxUiEvents.GpxCloseClicked -> closeGpx()
            GpxUiEvents.GpxShareClicked -> shareGpx()
            GpxUiEvents.GpxOfflineDownloadClicked -> openGpxOfflineDownload()
            is GpxUiEvents.GpxFileSelected -> importGpx(event.uri, AnalyticsEvent.GpxImported(event.source))
            is GpxUiEvents.GpxFileReopened -> importGpx(event.uri, AnalyticsEvent.HistoryGpxSelected)
            is GpxUiEvents.GpxOfflineAreaOpened -> openGpxOfflineArea(event.uri)
            is GpxUiEvents.RoutePlanGpxSaved -> importGpx(event.uri, analyticsEvent = null)
            is GpxUiEvents.GpxReplanRequested -> replanGpx(event.uri)
            GpxUiEvents.GpxRouteVisibilityToggled -> toggleGpxRouteVisibility()
            GpxUiEvents.GpxDistancesVisibilityToggled -> toggleAllDistancesVisibility()
            GpxUiEvents.GpxSlopeColorsToggled -> toggleGpxSlopeColors()
            GpxUiEvents.GpxDirectionReversed -> reverseGpxDirection()
            GpxUiEvents.GpxOverviewClicked -> showGpxOverview()
            is GpxUiEvents.GpxWaypointClicked -> selectWaypoint(event.waypoint)
            GpxUiEvents.DistanceInfoWindowDismissed -> dismissDistanceInfoWindow()
        }
    }

    private fun onMapScaleEvent(event: MapScaleUiEvents) {
        when (event) {
            MapScaleUiEvents.MapLabelScaleClicked -> showSheet(Sheet.MapLabelScale)
            MapScaleUiEvents.HikingLayerSettingsClicked -> showSheet(Sheet.HikingLayerSettings)
            is MapScaleUiEvents.MapLabelScaleChanged -> previewMapLabelScale(event.factor)
            is MapScaleUiEvents.MapLabelScaleCommitted -> commitMapLabelScale(event.factor)
            is MapScaleUiEvents.MapTileScaleSelected -> selectMapTileScale(event.tileScale)
            is MapScaleUiEvents.HikingLineWidthChanged -> previewHikingLayer { it.copy(lineWidthFactor = event.factor) }
            is MapScaleUiEvents.HikingLineWidthCommitted -> commitHikingLineWidth(event.factor)
            is MapScaleUiEvents.HikingSignScaleChanged -> previewHikingLayer { it.copy(signScaleFactor = event.factor) }
            is MapScaleUiEvents.HikingSignScaleCommitted -> commitHikingSignScale(event.factor)
            is MapScaleUiEvents.HikingColorByJelChanged -> changeHikingColorByJel(event.enabled)
            is MapScaleUiEvents.HikingMtbRoutesChanged -> changeHikingMtbRoutes(event.visible)
        }
    }

    private fun onOfflineAreaEvent(event: OfflineAreaUiEvents) {
        when (event) {
            OfflineAreaUiEvents.PlaceDetailsOfflineAreaClicked -> openOfflineAreaDraw(fromPlace = true)
            OfflineAreaUiEvents.OfflineAreaDrawClicked -> openOfflineAreaDraw(fromPlace = false)
            is OfflineAreaUiEvents.OfflineAreaDrawDownloadStarted -> lockOfflineAreaDraw(event.bounds)
            OfflineAreaUiEvents.OfflineAreaDrawLayoutChanged -> reframeOfflineAreaDraw()
            OfflineAreaUiEvents.OfflineAreaDrawClosed -> hideSheet()
            is OfflineAreaUiEvents.ManualOfflineAreaOpened -> openManualOfflineArea(event.name, event.sourceReference)
            OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked -> openUnfinishedDownloads()
            OfflineAreaUiEvents.UnfinishedDownloadsDismissed -> hideUnfinishedDownloads()
        }
    }

    private fun onAiRoutePlannerEvent(event: AiRoutePlannerUiEvents) {
        when (event) {
            AiRoutePlannerUiEvents.AiRoutePlannerClicked -> showSheet(Sheet.AiRoutePlanner)
            is AiRoutePlannerUiEvents.AiAssistantClicked -> openAiAssistant(event)
            is AiRoutePlannerUiEvents.CopyPromptClicked -> copyAiRoutePrompt(event.request)
        }
    }

    private fun onOktEvent(event: OktUiEvents) {
        when (event) {
            is OktUiEvents.OktTypeClicked -> openOkt(event.type)
            OktUiEvents.OktInfoClicked -> analyticsService.logEvent(AnalyticsEvent.OktInfoClicked)
            is OktUiEvents.OktSectionClicked -> selectOktSection(event.sectionId)
            is OktUiEvents.OktSectionStartClicked -> startOktSection(event.sectionId)
            is OktUiEvents.OktSectionWebsiteClicked -> openOktSectionWebsite(event.sectionId)
            is OktUiEvents.OktSectionReverseClicked -> reverseOktSection(event.sectionId)
            OktUiEvents.OktResumeClicked -> resumeOkt()
            is OktUiEvents.OktMarkerClicked -> selectOktMarker(event.marker)
            is OktUiEvents.OktLineClicked -> selectNearestOktSection(event.location)
            OktUiEvents.OktInfoWindowDismissed -> dismissOktInfoWindow()
            OktUiEvents.OktInfoWindowPlaceDetailsClicked -> showOktMarkerPlaceDetails()
            OktUiEvents.OktCloseClicked -> closeOkt()
        }
    }

    private fun onLandscapesEvent(event: LandscapesUiEvents) {
        when (event) {
            LandscapesUiEvents.LandscapesShowClicked -> showLandscapes(LandscapesGrouping.LANDSCAPE)
            LandscapesUiEvents.CategoriesShowClicked -> showLandscapes(LandscapesGrouping.CATEGORY)
            is LandscapesUiEvents.LandscapeClicked -> toggleLandscape(event.landscapeId)
            is LandscapesUiEvents.CategoryClicked -> toggleCategory(event.categoryId)
            LandscapesUiEvents.LandscapesShowAllClicked -> showAllLandscapes()
            is LandscapesUiEvents.LandscapesDestinationClicked -> selectLandscapesDestination(event.destination)
            LandscapesUiEvents.LandscapesInfoWindowDismissed -> dismissLandscapesInfoWindow()
            LandscapesUiEvents.LandscapesInfoWindowPlaceDetailsClicked -> showLandscapesDestinationPlaceDetails()
            LandscapesUiEvents.LandscapesInfoWindowRouteClicked -> openLandscapesDestinationRoute()
            LandscapesUiEvents.LandscapesInfoWindowWebsiteClicked -> openLandscapesDestinationWebsite()
            LandscapesUiEvents.LandscapesResumeClicked -> resumeLandscapes()
            LandscapesUiEvents.LandscapesCloseClicked -> closeLandscapes()
        }
    }

    private fun showSearch() {
        analyticsService.logEvent(AnalyticsEvent.SearchOpened)
        showSheet(Sheet.Search)
    }

    private fun openHikeRecommendation(recommendation: HikeRecommendation) {
        analyticsService.logEvent(AnalyticsEvent.HikeRecommendationSelected(recommendation.toHikeRecommender()))
        viewModelScope.launch {
            sendEffect(MainUiEffects.OpenUrl(recommendation.toUrl(mapCameraStore.cameraPosition.location)))
        }
    }

    private fun logHikeRecommendationsInfoOpened() {
        analyticsService.logEvent(AnalyticsEvent.HikeRecommendationsInfoOpened)
    }

    private fun openGpxGuide() {
        analyticsService.logEvent(AnalyticsEvent.HikeRecommendationsGpxGuideClicked)
        hideSheet()
        viewModelScope.launch {
            sendEffect(MainUiEffects.NavigateToGpxGuide)
        }
    }

    private fun logSearchSeeAll(section: SearchSection) {
        analyticsService.logEvent(AnalyticsEvent.SearchSeeAllClicked(section))
    }

    private fun browseDestinations() {
        analyticsService.logEvent(AnalyticsEvent.DiscoverBrowseDestinationsClicked)
        hideSheet()
        viewModelScope.launch {
            sendEffect(MainUiEffects.NavigateToDestinations)
        }
    }

    private fun showHikingTrails(routesJson: String) {
        // The planner owns map taps for its stops, so a trail tap counts as a map tap there
        if (_uiState.value.sheet is Sheet.RoutePlanner) return onMapClicked()
        val routes = routesJson.toTrailRoutes()
        if (routes.isEmpty()) return
        analyticsService.logEvent(AnalyticsEvent.HikingTrailClicked)
        // A single route is the tapped one, so it starts selected
        showSheet(Sheet.HikingTrails(routes, selectedRouteId = routes.singleOrNull()?.id))
        _uiState.update { uiState ->
            uiState.copy(mapUiState = uiState.mapUiState.copy(highlightedTrailRouteIds = routes.map { it.id }))
        }
    }

    private fun selectHikingTrailRoute(routeId: Long) {
        val sheet = _uiState.value.sheet as? Sheet.HikingTrails ?: return
        val selectedRouteId = routeId.takeUnless { it == sheet.selectedRouteId }
        if (selectedRouteId != null) analyticsService.logEvent(AnalyticsEvent.HikingTrailRouteClicked)
        _uiState.update { uiState ->
            uiState.copy(
                sheet = sheet.copy(selectedRouteId = selectedRouteId),
                mapUiState = uiState.mapUiState.copy(
                    highlightedTrailRouteIds = selectedRouteId?.let { listOf(it) } ?: sheet.routes.map { it.id },
                ),
            )
        }
    }

    private fun openAiAssistant(event: AiRoutePlannerUiEvents.AiAssistantClicked) {
        if (event.request.isBlank()) return
        val assistant = event.assistant
        val isWeb = !event.isAppInstalled
        analyticsService.logEvent(AnalyticsEvent.AiRoutePlannerAssistantOpened(assistant, isWeb))
        incomingLinkStore.markAiRouteHandoff()
        viewModelScope.launch {
            sendEffect(MainUiEffects.OpenAiAssistant(assistant, AiRoutePrompt.build(assistant, event.request)))
        }
    }

    private fun copyAiRoutePrompt(request: String) {
        if (request.isBlank()) return
        analyticsService.logEvent(AnalyticsEvent.AiRoutePlannerPromptCopied)
        incomingLinkStore.markAiRouteHandoff()
        viewModelScope.launch {
            sendEffect(MainUiEffects.CopyAiRoutePrompt(AiRoutePrompt.buildForOtherAssistant(request)))
        }
    }

    private fun showSheet(sheet: Sheet) {
        markWhatsNewSeenOnClose(nextSheet = sheet)
        cancelPlaceDetailsLoad()
        gpxLayerMenuJob?.cancel()
        _uiState.update { uiState ->
            uiState.copy(
                sheet = sheet,
                isGpxLayerMenuExpanded = false,
                mapUiState = uiState.mapUiState.withoutRoutePlan().copy(
                    placeDetails = null,
                    highlightedTrailRouteIds = emptyList(),
                ),
            )
        }
    }

    private fun hideSheet(swipedSheet: Sheet? = null) {
        if (swipedSheet != null && _uiState.value.sheet != swipedSheet) return
        markWhatsNewSeenOnClose(nextSheet = null)
        if (swipedSheet == Sheet.PlaceDetails) clearRouteStops()
        cancelPlaceDetailsLoad()
        gpxLayerMenuJob?.cancel()
        // A route picked in the trails sheet stays highlighted until the next map tap
        val keptTrailRouteIds = (_uiState.value.sheet as? Sheet.HikingTrails)?.selectedRouteId?.let { listOf(it) }
        _uiState.update { uiState ->
            uiState.copy(
                sheet = null,
                routePlannerHint = null,
                isGpxLayerMenuExpanded = false,
                mapUiState = uiState.mapUiState.withoutRoutePlan().copy(
                    placeDetails = null,
                    highlightedTrailRouteIds = keptTrailRouteIds.orEmpty(),
                ),
            )
        }
        if (swipedSheet == Sheet.Okt) {
            refitOktCamera(ContentPadding.MAP_OKT_STARTED)
        }
    }

    private fun dismissAlert() {
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(alert = null)
            }
        }
    }

    private fun showSearchPlace(place: Place) {
        analyticsService.logEvent(AnalyticsEvent.SearchPlaceSelected)
        showPlace(place, PlaceDetailsSource.SEARCH)
    }

    private fun showRecentPlace(place: Place) {
        analyticsService.logEvent(AnalyticsEvent.HistoryPlaceSelected)
        showPlace(place, PlaceDetailsSource.HISTORY)
    }

    private fun showSearchResultPlaceHistory(place: Place) {
        analyticsService.logEvent(AnalyticsEvent.SearchPlaceHistorySelected)
        showPlace(place, PlaceDetailsSource.HISTORY)
    }

    private fun showPlace(place: Place, source: PlaceDetailsSource, moveCamera: Boolean = true) {
        analyticsService.logEvent(AnalyticsEvent.PlaceDetailsOpened(source))
        val shownPlace = place.withDistanceFrom(myLocation)
        showPlaceDetailsSheet(PlaceDetails.PlaceLoaded(shownPlace))
        fillPlaceDistance(shownPlace, refresh = place.distance == null)
        if (moveCamera) moveCameraToPlace(place)
        viewModelScope.launch {
            placeHistoryRepository.recordVisit(place)
        }
    }

    private fun moveCameraToPlace(place: Place) {
        viewModelScope.launch {
            val boundingBox = place.boundingBox
            sendEffect(
                if (boundingBox != null) {
                    MapUiEffects.UpdateCamera(
                        target = CameraTarget.Bounds(
                            locations = boundingBox.toLocations(),
                            maxZoom = PLACE_DEFAULT_CAMERA_ZOOM,
                        ),
                        contentPadding = ContentPadding.MAP_PLACE_DETAILS,
                    )
                } else {
                    MapUiEffects.UpdateCamera(
                        target = CameraTarget.Center(place.location, zoom = PLACE_DEFAULT_CAMERA_ZOOM),
                    )
                },
            )
        }
    }

    private fun showHistoryPlace(osmType: OsmType, osmId: String) {
        analyticsService.logEvent(AnalyticsEvent.HistoryPlaceSelected)
        viewModelScope.launch {
            val place = placeHistoryRepository.getPlace(osmType, osmId) ?: return@launch
            showPlace(place, PlaceDetailsSource.HISTORY)
        }
    }

    private fun showSearchDestination(destination: Destination) {
        analyticsService.logEvent(AnalyticsEvent.DestinationSelected(destination.id))
        showDestination(destination)
    }

    private fun showSearchResultDestination(destination: Destination) {
        analyticsService.logEvent(AnalyticsEvent.SearchDestinationSelected(destination.id))
        showDestination(destination)
    }

    private fun showDestination(destination: Destination) {
        showPlace(destination.toPlace(), PlaceDetailsSource.DESTINATION)
    }

    private fun showDestinationById(id: String) {
        val destination = destinationRepository.requireDestination(id)
        analyticsService.logEvent(AnalyticsEvent.DestinationSelected(destination.id))
        showDestination(destination)
    }

    private fun openDestinationRouteById(id: String) {
        openDestinationRoute(destinationRepository.requireDestination(id))
    }

    private fun handleMapLongClick(location: Location) {
        when (_uiState.value.sheet) {
            is Sheet.RoutePlanner -> {
                _uiState.update { it.copy(routePlannerHint = null) }
                viewModelScope.launch {
                    sendEffect(MainUiEffects.RoutePlannerLocationPicked(location))
                }
            }
            // The map is moved under the frame: a long press while doing so mustn't end the drawing
            is Sheet.OfflineAreaDraw -> Unit
            else -> showPlaceDetails(location)
        }
    }

    /**
     * The planner picks stops by long press, so a tapped label there is a plain map tap.
     */
    private fun showMapPoi(poi: MapPoi) {
        if (_uiState.value.sheet is Sheet.RoutePlanner) return onMapClicked()
        showPlace(poi.toPlace(), PlaceDetailsSource.MAP_POI, moveCamera = false)
    }

    private fun showPlaceDetails(location: Location, source: PlaceDetailsSource = PlaceDetailsSource.LONG_TAP) {
        analyticsService.logEvent(AnalyticsEvent.PlaceDetailsOpened(source))
        // The live location gives the distance up front, so the sheet keeps its height when the place loads
        val knownUserLocation = myLocation
        showPlaceDetailsSheet(PlaceDetails.Loading(location, knownUserLocation?.formatDistanceTo(location)))

        launchPlaceDetailsLoad {
            coroutineScope {
                val geocoding = async { geocodingRepository.reverseGeocode(location) }
                val userLocation = withTimeoutOrNull(PLACE_DETAILS_LOCATION_TIMEOUT) {
                    locationMonitoringService.lastKnownLocation()
                } ?: knownUserLocation
                if (userLocation != knownUserLocation) {
                    val loading = PlaceDetails.Loading(location, userLocation?.formatDistanceTo(location))
                    _uiState.updateMapUiState { it.withShownPlace(loading) }
                }
                val result = geocoding.await()
                val place = (result as? NetworkResult.Success)?.data?.toReverseGeocodedPlace(location, userLocation)
                if (place == null) {
                    analyticsService.logEvent(AnalyticsEvent.PlaceDetailsUnresolved)
                }
                val placeDetails = place?.let { PlaceDetails.PlaceLoaded(it) }
                    ?: PlaceDetails.Unresolved(location = location, distance = userLocation?.formatDistanceTo(location))
                _uiState.updateMapUiState { it.withShownPlace(placeDetails) }
                place?.let { placeHistoryRepository.recordVisit(it) }
            }
        }
    }

    private fun fillPlaceDistance(place: Place, refresh: Boolean = false) {
        if (place.distance != null && !refresh) return

        launchPlaceDetailsLoad {
            val userLocation = withTimeoutOrNull(PLACE_DETAILS_LOCATION_TIMEOUT) {
                locationMonitoringService.lastKnownLocation()
            } ?: return@launchPlaceDetailsLoad
            val basePlace = if (refresh) place.copy(distance = null) else place
            val placeDetails = PlaceDetails.PlaceLoaded(basePlace.withDistanceFrom(userLocation))
            _uiState.updateMapUiState { it.withShownPlace(placeDetails) }
        }
    }

    private fun showPlaceDetailsSheet(placeDetails: PlaceDetails) {
        cancelPlaceDetailsLoad()
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState.withShownPlace(placeDetails),
                sheet = Sheet.PlaceDetails,
            )
        }
    }

    private fun launchPlaceDetailsLoad(block: suspend () -> Unit) {
        cancelPlaceDetailsLoad()
        placeDetailsJob = viewModelScope.launch { block() }
    }

    private fun cancelPlaceDetailsLoad() {
        placeDetailsJob?.cancel()
        placeDetailsJob = null
    }

    private fun closePlaceDetails() {
        analyticsService.logEvent(AnalyticsEvent.PlaceDetailsClosed)
        clearRouteStops()
        hideSheet()
    }

    private fun openPlaceMapsNavigation() {
        val placeDetails = _uiState.value.mapUiState.placeDetails ?: return
        analyticsService.logEvent(AnalyticsEvent.PlaceDetailsMapsNavigationOpened)
        viewModelScope.launch {
            sendEffect(MainUiEffects.OpenMapsNavigation(placeDetails.location))
        }
    }

    private fun planRoute() {
        val mapUiState = _uiState.value.mapUiState
        val placeDetails = mapUiState.placeDetails ?: return
        analyticsService.logEvent(AnalyticsEvent.PlaceDetailsRoutePlanClicked)
        showRoutePlanner(mapUiState.routeStopsWith(placeDetails))
    }

    private fun clearRouteStops() {
        _uiState.updateMapUiState { it.copy(routeStops = emptyList()) }
    }

    private fun showRouteStop(stop: PlaceDetails) {
        analyticsService.logEvent(AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.ROUTE_STOP))
        showPlaceDetailsSheet(stop)
        if (stop is PlaceDetails.PlaceLoaded) fillPlaceDistance(stop.place, refresh = true)
    }

    private fun showRoutePlanner(stops: List<PlaceDetails>) {
        if (isRoutePlannerOpen(RoutePlannerMode.PLANNER)) return
        val waypoints = stops.map { it.toRoutePlannerWaypoint() }
        routePlannerSession.value = null
        openRoutePlannerSheet(Sheet.RoutePlanner(waypoints), waypoints)
    }

    private fun showRoundTripWizard() {
        if (isRoutePlannerOpen(RoutePlannerMode.ROUND_TRIP_WIZARD)) return
        routePlannerSession.value = null
        openRoutePlannerSheet(Sheet.RoutePlanner(mode = RoutePlannerMode.ROUND_TRIP_WIZARD), emptyList())
    }

    /**
     * Reopening the open mode keeps its sheet, whose state and restorable session must not be reset under it.
     */
    private fun isRoutePlannerOpen(mode: RoutePlannerMode): Boolean =
        (_uiState.value.sheet as? Sheet.RoutePlanner)?.mode == mode

    /**
     * A closing planner can still report its state after the other mode opened, which must not become its session.
     */
    private fun updateRoutePlannerSession(session: RoutePlannerSession) {
        val sheet = _uiState.value.sheet as? Sheet.RoutePlanner ?: return
        if (sheet.mode != session.mode) return
        routePlannerSession.value = session
    }

    private fun replanGpx(uri: String) {
        viewModelScope.launch {
            runCatching {
                gpxRepository.peekGpxFile(uri).toReplanStops().also { stops ->
                    check(stops.size >= RoutePlanConstants.MIN_WAYPOINT_COUNT) { "GPX has ${stops.size} replan stops" }
                }
            }
                .onSuccess { stops ->
                    // Seeded as a session, so the planner takes the GPX stops as they are, without my location
                    val session = RoutePlannerSession(
                        routeProfile = RoutePlannerProfile.ON_TRAILS,
                        waypoints = stops + RoutePlannerWaypoint(),
                    )
                    routePlannerSession.value = session
                    openRoutePlannerSheet(Sheet.RoutePlanner(restored = session), session.waypoints)
                }
                .onFailure { onGpxReplanFailed(it) }
        }
    }

    private fun onGpxReplanFailed(exception: Throwable) {
        Logger.e(exception) { "Failed to replan GPX file." }
        analyticsService.logEvent(AnalyticsEvent.GpxReplanFailed)
        crashlyticsService.recordException(exception)
        _uiState.update { uiState ->
            uiState.copy(
                alert = Alert(
                    title = SharedRes.strings.gpx_replan_error_title,
                    message = SharedRes.strings.gpx_replan_error_message,
                ),
            )
        }
    }

    private fun openRoutePlannerSheet(sheet: Sheet.RoutePlanner, waypoints: List<RoutePlannerWaypoint>) {
        selectedWaypoint.value = null
        framedRouteStopLocations = waypoints.mapNotNull { it.location }
        cancelPlaceDetailsLoad()
        cancelOktJobs()
        oktTrail = null
        cancelLandscapesJob()
        _uiState.update { uiState ->
            uiState.copy(
                sheet = sheet,
                isOktLoading = false,
                routePlannerHint = null,
                mapUiState = uiState.mapUiState
                    .withoutGpx()
                    .withoutLandscapes()
                    .withoutRoutePlan()
                    .copy(
                        okt = null,
                        placeDetails = null,
                        routeStops = emptyList(),
                    ),
            )
        }
    }

    private fun showRoutePlan(event: MainUiEvents.RoutePlanUpdated) {
        // The closing planner can still report a late plan or stop name, which must not put its markers back,
        // neither after it closed nor under the other mode that replaced it
        val sheet = _uiState.value.sheet as? Sheet.RoutePlanner ?: return
        if (sheet.mode != event.mode) return
        val routePlan = event.routePlan
        val isNewPlan = _uiState.value.mapUiState.routePlan != routePlan
        _uiState.updateMapUiState {
            it.copy(
                routePlan = routePlan,
                routePlanWaypoints = event.markers,
                isRoutePlanLoading = event.isRoutePlanLoading,
                isRoutePlanPending = event.isAwaitingRoutePlan || event.isRoutePlanLoading,
            )
        }
        when {
            routePlan != null -> if (isNewPlan) frameRoutePlan(routePlan)
            // Each intermediate stop set (e.g. my location joining) would pull the camera before the plan lands
            event.isAwaitingRoutePlan -> Unit
            else -> frameRouteStops(event.markers.map { it.location })
        }
    }

    private fun frameRoutePlan(routePlan: RoutePlan) {
        viewModelScope.launch {
            fitCameraTo(routePlan.locations + routePlan.waypoints, ContentPadding.MAP_ROUTE_PLANNER)
        }
    }

    private fun frameRouteStops(stopLocations: List<Location>) {
        // A role change alone (e.g. becoming the start) must not restart the camera in place
        if (stopLocations.isEmpty() || stopLocations == framedRouteStopLocations) return
        framedRouteStopLocations = stopLocations
        viewModelScope.launch {
            sendEffect(
                MapUiEffects.UpdateCamera(
                    target = CameraTarget.Bounds(stopLocations, maxZoom = PLACE_DEFAULT_CAMERA_ZOOM),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                ),
            )
        }
    }

    private suspend fun fitCameraTo(bounds: List<Location>, contentPadding: ContentPadding) {
        sendEffect(MapUiEffects.UpdateCamera(CameraTarget.Bounds(bounds), contentPadding = contentPadding))
    }

    private suspend fun fitCameraToGpx(bounds: List<Location>) {
        val duration = when (
            val transition = OverviewCameraAnimation.transition(
                mapCameraStore.cameraPosition,
                bounds,
            )
        ) {
            is OverviewCameraTransition.Animate -> transition.duration
            is OverviewCameraTransition.JumpAndArrive -> {
                val start = transition.start
                sendEffect(
                    MapUiEffects.UpdateCamera(CameraTarget.Center(start.location, start.zoom), animated = false),
                )
                delay(OverviewCameraAnimation.JUMP_SETTLE_DELAY)
                transition.duration
            }
        }
        sendEffect(
            MapUiEffects.UpdateCamera(
                target = CameraTarget.Bounds(bounds),
                contentPadding = ContentPadding.MAP_GPX,
                durationMs = duration.inWholeMilliseconds,
            ),
        )
    }

    private fun enableMyLocation(targetStatus: MyLocationStatus? = null) {
        viewModelScope.launch {
            withLocationPermission {
                val wasFollowing = uiState.value.myLocationState.myLocationStatus.isFollowing
                val newStatus = targetStatus ?: when (uiState.value.myLocationState.myLocationStatus) {
                    MyLocationStatus.Default -> MyLocationStatus.Following
                    MyLocationStatus.Following -> MyLocationStatus.FollowingLiveCompass
                    MyLocationStatus.FollowingLiveCompass -> MyLocationStatus.Following
                    MyLocationStatus.NotAvailable -> MyLocationStatus.Following
                }
                newStatus.toMyLocationMode()?.let {
                    analyticsService.logEvent(AnalyticsEvent.MyLocationFollowed(it))
                }
                _uiState.update { uiState ->
                    uiState.copy(
                        myLocationState = uiState.myLocationState.copy(
                            permissionState = PermissionState.Granted,
                            myLocationStatus = newStatus,
                        ),
                        isMyLocationLoading = !uiState.myLocationState.hasLocationFix,
                    )
                }
                showMyLocation(newStatus, animated = true, alreadyFollowing = wasFollowing)
            }
        }
    }

    private suspend fun showMyLocation(status: MyLocationStatus, animated: Boolean, alreadyFollowing: Boolean) {
        val maxDuration = if (animated) {
            MyLocationCameraAnimation.maxDuration(mapCameraStore.cameraPosition, myLocation, alreadyFollowing)
        } else {
            Duration.ZERO
        }
        sendEffect(MapUiEffects.ShowMyLocation(status, maxDurationMs = maxDuration.inWholeMilliseconds))
    }

    private fun updateMyLocation() {
        _uiState.update {
            it.copy(
                myLocationState = it.myLocationState.copy(hasLocationFix = true),
                isMyLocationLoading = false,
            )
        }
    }

    private fun onMapCreated() {
        val isRecreated = isMapCreated
        isMapCreated = true
        if (isRecreated) reapplyFollowing()
    }

    private fun reapplyFollowing() {
        val status = _uiState.value.myLocationState.myLocationStatus
        if (!status.isFollowing) return
        viewModelScope.launch {
            sendEffect(MapUiEffects.ShowMyLocation(status, maxDurationMs = 0, keepZoom = true))
        }
    }

    private fun disableFollowing() {
        _uiState.updateMyLocationState {
            it.copy(myLocationStatus = MyLocationStatus.Default)
        }
    }

    private fun zoom(zoomIn: Boolean) {
        viewModelScope.launch {
            sendEffect(MapUiEffects.Zoom(zoomIn))
        }
    }

    private fun resetCameraToNorth() {
        viewModelScope.launch {
            when (_uiState.value.myLocationState.myLocationStatus) {
                MyLocationStatus.Following, MyLocationStatus.FollowingLiveCompass -> {
                    val newStatus = MyLocationStatus.Following
                    _uiState.updateMyLocationState { it.copy(myLocationStatus = newStatus) }
                    showMyLocation(newStatus, animated = true, alreadyFollowing = true)
                }
                MyLocationStatus.Default, MyLocationStatus.NotAvailable -> sendEffect(MapUiEffects.ResetBearing)
            }
        }
    }

    private fun initMyLocation(restoredSession: MainSession?, hasLaunchLink: Boolean) {
        viewModelScope.launch {
            val permissionState = permissionsController.getPermissionState(Permission.LOCATION)
            val myLocationStatus = when {
                permissionState != PermissionState.Granted -> MyLocationStatus.NotAvailable
                hasLaunchLink -> MyLocationStatus.Default
                restoredSession == null -> MyLocationStatus.Following
                restoredSession.myLocationStatus == MyLocationStatus.NotAvailable -> MyLocationStatus.Default
                else -> restoredSession.myLocationStatus
            }
            _uiState.update { uiState ->
                uiState.copy(
                    myLocationState = uiState.myLocationState.copy(
                        permissionState = permissionState,
                        myLocationStatus = myLocationStatus,
                    ),
                    isMyLocationLoading = myLocationStatus.isFollowing && !uiState.myLocationState.hasLocationFix,
                )
            }
            // The linked location moves the camera instead of the fly-in to my location
            if (hasLaunchLink) return@launch
            if (AppLaunchConfig.screenshotScene != null) {
                // The scene's framing depends on the layout, which the map reports once it is measured
                isScreenshotSceneCameraPending = true
                usesSidePanel?.let(::showScreenshotSceneCamera)
            } else if (restoredSession != null && !myLocationStatus.isFollowing) {
                val camera = restoredSession.camera
                sendEffect(
                    MapUiEffects.UpdateCamera(
                        target = CameraTarget.Center(camera.location, camera.zoom),
                        bearing = camera.bearing,
                        pitch = camera.pitch,
                        contentPadding = restoredSession.cameraPadding,
                        animated = false,
                    ),
                )
                // The restored place is where the user left the map, not a fit of the sheet's content
                lastCameraFit = null
            } else {
                // A fresh start flies in from the Hungary overview, a restored session keeps its place
                showMyLocation(myLocationStatus, animated = restoredSession == null, alreadyFollowing = false)
            }
        }
    }

    private fun initSession(hasLaunchLink: Boolean): MainSession? {
        savedStateHandle.registerMainSession(::sessionSnapshot)
        if (AppLaunchConfig.importGpxPath != null || hasLaunchLink) return null
        val session = AppLaunchConfig.screenshotScene?.toMainSession(AppLaunchConfig.screenshotGpxPath)
            ?: savedStateHandle.restoreMainSession()
            ?: return null
        restoreSession(session)
        return session
    }

    private fun restoreSession(session: MainSession) {
        val restoredFeature = session.feature.toRestoredFeature()
        crashlyticsService.log("Session: restoring ${restoredFeature.value}")
        mapCameraStore.update(session.camera)
        cameraPadding = session.cameraPadding
        _uiState.updateMapUiState {
            it.copy(
                hikingLayerVisible = session.hikingLayerVisible,
                bikeLayerVisible = session.bikeLayerVisible,
                freemapLayerVisible = session.freemapLayerVisible,
            )
        }
        when (val feature = session.feature) {
            is FeatureSession.Gpx -> restoreGpx(feature)
            is FeatureSession.Okt -> openOkt(feature.type, restored = feature)
            is FeatureSession.Landscapes -> showLandscapes(feature.grouping, restored = feature)
            is FeatureSession.RoutePlanner -> restoreRoutePlanner(feature.session)
            null -> onSessionRestored(null)
        }
    }

    private fun onSessionRestored(feature: FeatureSession?) {
        analyticsService.logEvent(AnalyticsEvent.SessionRestored(feature.toRestoredFeature()))
    }

    private fun restoreGpx(session: FeatureSession.Gpx) {
        loadGpx(analyticsEvent = null, restored = session) {
            val gpxDetails = gpxRepository.readGpxFile(session.fileUri)
            if (session.isReversed) withContext(defaultDispatcher) { gpxDetails.reversed() } else gpxDetails
        }
    }

    private fun restoreRoutePlanner(session: RoutePlannerSession) {
        routePlannerSession.value = session
        _uiState.update { it.copy(sheet = Sheet.RoutePlanner(restored = session, mode = session.mode)) }
        onSessionRestored(FeatureSession.RoutePlanner(session))
    }

    private fun initWhatsNew(restoredSession: MainSession?, hasLaunchLink: Boolean) {
        // Waits for a fresh launch instead of replacing the restored sheet or the linked place
        if (restoredSession?.feature != null || hasLaunchLink) return
        viewModelScope.launch {
            if (whatsNewRepository.shouldShowWhatsNew()) {
                showSheet(Sheet.WhatsNew(whatsNewRepository.currentWhatsNew))
            }
        }
    }

    /**
     * Seen only once closed: Android relaunches the screen right after an app update, which would drop a sheet
     * marked seen on show unread.
     */
    private fun markWhatsNewSeenOnClose(nextSheet: Sheet?) {
        if (_uiState.value.sheet !is Sheet.WhatsNew || nextSheet is Sheet.WhatsNew) return
        viewModelScope.launch { whatsNewRepository.markCurrentWhatsNewSeen() }
    }

    /**
     * Offered once the launch settled, never over What's New or a launch link's place.
     */
    private fun initUnfinishedDownloads(hasLaunchLink: Boolean) {
        if (hasLaunchLink) return
        viewModelScope.launch {
            delay(UNFINISHED_DOWNLOADS_DELAY)
            _uiState.first { it.sheet !is Sheet.WhatsNew }
            val areas = unfinishedOfflineDownloads.takeUnoffered()
            val banner = when {
                areas.isNotEmpty() -> UnfinishedDownloadsBanner(
                    areaIds = areas.map(OfflineArea::id),
                )
                FeatureFlags.DEBUG_ALWAYS_SHOW_UNFINISHED_DOWNLOADS -> UnfinishedDownloadsBanner(
                    areaIds = emptyList(),
                    isSticky = true,
                )
                else -> return@launch
            }
            _uiState.update { it.copy(unfinishedDownloads = banner) }
            if (banner.isSticky) return@launch
            unfinishedDownloadsHideJob = viewModelScope.launch {
                delay(UNFINISHED_DOWNLOADS_VISIBLE)
                hideUnfinishedDownloads()
            }
        }
    }

    private fun openUnfinishedDownloads() {
        val banner = _uiState.value.unfinishedDownloads ?: return
        hideUnfinishedDownloads()
        viewModelScope.launch {
            val area = unfinishedOfflineDownloads.showPaused(banner.areaIds).singleOrNull()
            val gpxFileUri = area?.let { unfinishedOfflineDownloads.gpxFileUri(it) }
            when {
                // Opening an area closes what the map shows, e.g. a restored route plan
                area == null || _uiState.value.isFeatureOpen -> sendEffect(MainUiEffects.NavigateToOfflineAreas)
                area.kind == OfflineAreaKind.MANUAL -> openManualOfflineArea(area.name, area.sourceReference)
                gpxFileUri != null -> openGpxOfflineArea(gpxFileUri)
                else -> sendEffect(MainUiEffects.NavigateToOfflineAreas)
            }
        }
    }

    private fun hideUnfinishedDownloads() {
        unfinishedDownloadsHideJob?.cancel()
        _uiState.update { it.copy(unfinishedDownloads = null) }
    }

    private fun observeIncomingLinks() {
        viewModelScope.launch {
            // A newer link wins over one still waiting for its short link redirect
            incomingLinkStore.pendingLink
                .filterNotNull()
                .collectLatest { link ->
                    incomingLinkStore.consume()
                    when (link) {
                        is IncomingLink.Text -> openTextLink(link)
                        is IncomingLink.GpxFile -> openIncomingGpx(link.uri)
                        is IncomingLink.RoutePlannerImport.Clipboard -> importClipboardRouteLink(link.text)
                        IncomingLink.RoutePlannerImport.Pending -> prepareClipboardImport()
                        is IncomingLink.ClipboardOnReturn -> importReturnedRouteLink(link.text)
                    }
                }
        }
    }

    private fun IncomingLink.isOpenable(): Boolean =
        when (this) {
            is IncomingLink.Text -> RouteLinkParser.parse(text) != null || LocationLinkParser.parse(text) != null
            is IncomingLink.GpxFile, is IncomingLink.RoutePlannerImport -> true
            is IncomingLink.ClipboardOnReturn -> parseReturnedRouteLink(text) != null
        }

    private suspend fun openTextLink(link: IncomingLink.Text) {
        val routeLink = RouteLinkParser.parse(link.text)
        if (routeLink != null) openRouteLink(routeLink, RouteLinkSource.LINK) else openLocationLink(link)
    }

    /**
     * Modal sheets and alerts are windows of their own that take the focus, and Android only hands the clipboard to
     * the focused window, so they close before the import reads it.
     */
    private fun prepareClipboardImport() {
        if (_uiState.value.sheet?.isModal() == true) hideSheet()
        dismissAlert()
    }

    private fun importClipboardRouteLink(text: String?) {
        val routeLink = text?.let(RouteLinkParser::parse)
        if (routeLink != null) openRouteLink(routeLink, RouteLinkSource.CLIPBOARD) else onClipboardRouteLinkMissing()
    }

    /**
     * Unlike the import link, coming back is no request to import, so a clipboard without a route stays silent.
     */
    private fun importReturnedRouteLink(text: String) {
        parseReturnedRouteLink(text)?.let { openRouteLink(it, RouteLinkSource.RETURN) }
    }

    private fun parseReturnedRouteLink(text: String): RouteLink? =
        text.takeUnless { it.contains(AiRoutePrompt.INSTRUCTIONS_TITLE) }?.let(RouteLinkParser::parse)

    private fun onClipboardRouteLinkMissing() {
        crashlyticsService.log("RouteLink: no route link on the clipboard")
        analyticsService.logEvent(AnalyticsEvent.RouteLinkImportMissing)
        showAlert(
            Alert(
                title = SharedRes.strings.route_planner_import_missing_title,
                message = SharedRes.strings.route_planner_import_missing_message,
            ),
        )
    }

    /**
     * Seeded as a session, so the planner takes the link's stops as they are, without my location.
     */
    private fun openRouteLink(routeLink: RouteLink, source: RouteLinkSource) {
        incomingLinkStore.markOpened()
        incomingLinkStore.clearAiRouteHandoff()
        analyticsService.logEvent(AnalyticsEvent.RouteLinkOpened(source))
        stopFollowing()
        val session = routeLink.toRoutePlannerSession { name ->
            destinationRepository.searchDestinations(name, limit = Int.MAX_VALUE)
        }
        crashlyticsService.log("RouteLink: opened with ${routeLink.stops.size} stops")
        routePlannerSession.value = session
        openRoutePlannerSheet(Sheet.RoutePlanner(restored = session), session.waypoints)
    }

    private fun openIncomingGpx(uri: String) {
        incomingLinkStore.markOpened()
        loadGpx(AnalyticsEvent.GpxImported(GpxSource.FILES)) {
            gpxRepository.readGpxFile(uri).also { stopFollowing() }
        }
    }

    private suspend fun openLocationLink(link: IncomingLink.Text) {
        when (val result = locationLinkResolver.resolve(link)) {
            is LocationLinkResult.Coordinates -> showLinkedLocation(result.location)
            is LocationLinkResult.PlaceFound -> showLinkedPlace(result.place)
            LocationLinkResult.Unsupported -> onLocationLinkUnsupported()
            is LocationLinkResult.Failed -> showAlert(result.error.toInfoViewData().let { Alert(it.title, it.message) })
        }
    }

    private suspend fun showLinkedLocation(location: Location) {
        incomingLinkStore.markOpened()
        stopFollowing()
        showPlaceDetails(location, PlaceDetailsSource.LOCATION_LINK)
        sendEffect(MapUiEffects.UpdateCamera(target = CameraTarget.Center(location, zoom = PLACE_DEFAULT_CAMERA_ZOOM)))
    }

    private fun showLinkedPlace(place: Place) {
        incomingLinkStore.markOpened()
        stopFollowing()
        showPlace(place, PlaceDetailsSource.LOCATION_LINK)
    }

    private fun stopFollowing() {
        if (_uiState.value.myLocationState.myLocationStatus.isFollowing) disableFollowing()
    }

    private fun onLocationLinkUnsupported() {
        analyticsService.logEvent(AnalyticsEvent.LocationLinkUnsupported)
        crashlyticsService.log("LocationLink: unsupported link")
        showAlert(
            Alert(
                title = SharedRes.strings.location_link_unsupported_title,
                message = SharedRes.strings.location_link_unsupported_message,
            ),
        )
    }

    private fun showAlert(alert: Alert) {
        _uiState.update { it.copy(alert = alert) }
    }

    private fun initLaunchArgGpx() {
        val path = AppLaunchConfig.importGpxPath ?: return
        importGpx(path, null)
    }

    private fun observeSheetViews() {
        uiState
            .map { it.sheet.toScreen() }
            .distinctUntilChanged()
            .filter { it != Screen.MAP }
            .onEach { analyticsService.logEvent(AnalyticsEvent.ScreenView(it)) }
            .launchIn(viewModelScope)
    }

    private fun showSelectedRoutePlanStop(location: Location?) {
        if (_uiState.value.sheet !is Sheet.RoutePlanner) return
        _uiState.updateMapUiState { it.copy(selectedRoutePlanStop = location) }
    }

    /**
     * The planner's padding makes the sheet's minimizing refit keep the moved stop centered too.
     */
    private fun changeRoutePlannerStopMove(isMovingStop: Boolean) {
        showRoutePlannerHint(RoutePlannerHint.MOVE_STOP, isMovingStop)
        val marker = _uiState.value.mapUiState.selectedRoutePlanMarker
        if (!isMovingStop || marker == null) return
        viewModelScope.launch {
            sendEffect(
                MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(marker.location),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                ),
            )
        }
    }

    private fun showPickOnMapHint(isPickingOnMap: Boolean) {
        showRoutePlannerHint(RoutePlannerHint.LONG_PRESS, isPickingOnMap)
    }

    private fun showRoutePlannerHint(hint: RoutePlannerHint, isShown: Boolean) {
        if (isShown) {
            _uiState.update { it.copy(routePlannerHint = hint) }
        } else {
            hideRoutePlannerHint(hint)
        }
    }

    private fun hideRoutePlannerHint(hint: RoutePlannerHint) {
        _uiState.update { if (it.routePlannerHint == hint) it.copy(routePlannerHint = null) else it }
    }

    private fun dismissRoutePlannerHint() {
        val hint = _uiState.value.routePlannerHint ?: return

        analyticsService.logEvent(
            when (hint) {
                RoutePlannerHint.LONG_PRESS -> AnalyticsEvent.RoutePlanLongPressHintDismissed
                RoutePlannerHint.MOVE_STOP -> AnalyticsEvent.RoutePlanMoveHintDismissed
            },
        )

        _uiState.update { it.copy(routePlannerHint = null) }
    }

    private fun dragRoutePlanMarker(from: Location, to: Location) {
        if (_uiState.value.sheet !is Sheet.RoutePlanner) return
        hideRoutePlannerHint(RoutePlannerHint.MOVE_STOP)
        viewModelScope.launch {
            sendEffect(MainUiEffects.RoutePlannerStopDragged(from, to))
        }
    }

    private fun clickRoutePlanMarker(location: Location) {
        if (_uiState.value.sheet !is Sheet.RoutePlanner) return
        viewModelScope.launch {
            sendEffect(MainUiEffects.RoutePlannerMarkerClicked(location))
        }
    }

    // The sheet may already be gone: hiding a standard sheet reports its swipe dismiss first
    private fun logHikingTrailSymbolClicked() {
        analyticsService.logEvent(AnalyticsEvent.HikingTrailSymbolClicked)
    }

    private fun closeHikingTrails() {
        if (_uiState.value.sheet is Sheet.HikingTrails) hideSheet()
        _uiState.update { it.copy(mapUiState = it.mapUiState.copy(highlightedTrailRouteIds = emptyList())) }
    }

    private fun onMapClicked() {
        deselectRoutePlanStop()
        releaseTrailHighlight()
    }

    private fun releaseTrailHighlight() {
        val uiState = _uiState.value
        if (uiState.sheet is Sheet.HikingTrails || uiState.mapUiState.highlightedTrailRouteIds.isEmpty()) return
        _uiState.update { it.copy(mapUiState = it.mapUiState.copy(highlightedTrailRouteIds = emptyList())) }
    }

    private fun deselectRoutePlanStop() {
        val uiState = _uiState.value
        if (uiState.sheet !is Sheet.RoutePlanner || uiState.mapUiState.selectedRoutePlanStop == null) return
        viewModelScope.launch {
            sendEffect(MainUiEffects.RoutePlannerStopDeselected)
        }
    }

    private fun observeSupporter() {
        supporterRepository.supporterAnimal
            .onEach { animal -> _uiState.update { it.copy(supporterAnimal = animal) } }
            .launchIn(viewModelScope)
    }

    private fun observeOfflineTiles() {
        storedTileIndex.tileUrlTemplates
            .onEach { urls -> _uiState.update { it.copy(mapUiState = it.mapUiState.copy(offlineTileUrls = urls)) } }
            .launchIn(viewModelScope)
    }

    private fun observeSettings(restoredSession: MainSession?) {
        var keepRestoredHikingLayer = restoredSession != null
        settingsRepository.settings
            .distinctUntilChanged()
            .onEach { settings ->
                // A restored session keeps its saved hiking layer visibility, even on TuHu
                val keepHikingLayer = keepRestoredHikingLayer
                keepRestoredHikingLayer = false
                _uiState.update {
                    val mapUiState = if (keepHikingLayer) {
                        it.mapUiState.copy(baseLayer = settings.baseLayer)
                    } else {
                        it.mapUiState.withBaseLayer(settings.baseLayer)
                    }
                    it.copy(
                        mapZoomControlsAlwaysVisible = settings.mapZoomControlsVisible,
                        themeMode = settings.themeMode,
                        mapUiState = mapUiState.copy(
                            rotationEnabled = settings.mapRotationEnabled,
                            labelScale = settings.mapLabelScale,
                            tileScale = settings.mapTileScale,
                            hikingLayerSettings = settings.hikingLayerSettings,
                        ),
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun initDistanceMonitoring() {
        val allDistancesVisible = uiState
            .map { it.mapUiState.allDistancesVisible }
            .distinctUntilChanged()
        val userLocations = locationMonitoringService.locationsWithLastKnown()
            .distinctUntilChanged { old, new ->
                old != null && new != null && old.distanceBetween(new) < DistanceInfoWindowConfig.MIN_USER_MOVE
            }
        uiState
            .map { it.mapUiState.gpxDetails }
            .distinctUntilChanged()
            .flatMapLatest { gpxDetails ->
                if (gpxDetails == null || gpxDetails.locations.size < 2) {
                    flowOf(emptyList())
                } else {
                    val tracker = GpxDistanceTracker(gpxDetails.locations, gpxDetails.waypoints)
                    combine(userLocations, allDistancesVisible, selectedWaypoint) { location, showAll, selected ->
                        tracker.distanceInfoWindows(location, showAll, selected)
                    }
                }
            }
            .flowOn(defaultDispatcher)
            .onEach { data -> _uiState.updateMapUiState { it.copy(distanceInfoWindows = data) } }
            .launchIn(viewModelScope)
    }

    private fun initMyLocationMonitoring() {
        locationMonitoringService.locations()
            .onEach { myLocation = it }
            .map { it.altitude?.roundToInt() }
            .distinctUntilChanged()
            .onEach { altitude -> _uiState.updateMyLocationState { it.copy(altitude = altitude) } }
            .launchIn(viewModelScope)
    }

    private suspend fun withLocationPermission(onGranted: suspend () -> Unit) {
        if (permissionsController.getPermissionState(Permission.LOCATION) == PermissionState.Granted) {
            onGranted()
            return
        }
        runCatching { permissionsController.providePermission(Permission.LOCATION) }
            .onSuccess {
                analyticsService.logEvent(AnalyticsEvent.LocationPermissionGranted)
                onGranted()
            }
            .onFailure { exception ->
                _uiState.updateMyLocationState { uiState ->
                    uiState.copy(
                        permissionState = when (exception) {
                            is DeniedAlwaysException -> PermissionState.DeniedAlways
                            is DeniedException -> PermissionState.Denied
                            else -> PermissionState.NotDetermined
                        },
                    )
                }
                when (exception) {
                    is DeniedAlwaysException -> {
                        analyticsService.logEvent(AnalyticsEvent.LocationPermissionDenied(deniedAlways = true))
                        sendEffect(MainUiEffects.NavigateToAppSettings)
                    }
                    is DeniedException -> {
                        analyticsService.logEvent(AnalyticsEvent.LocationPermissionDenied(deniedAlways = false))
                    }
                }
            }
    }

    private fun selectBaseLayer(baseLayer: BaseLayer) {
        analyticsService.logEvent(AnalyticsEvent.LayerSelected(baseLayer.toLayer()))
        _uiState.updateMapUiState { it.withBaseLayer(baseLayer) }
        viewModelScope.launch {
            settingsRepository.setBaseLayer(baseLayer)
        }
    }

    private fun previewMapLabelScale(factor: Float) {
        val scale = MapLabelScale(followSystem = false, factor = MapLabelScale.coerceFactor(factor))
        _uiState.updateMapUiState { it.copy(labelScale = scale) }
    }

    private fun commitMapLabelScale(factor: Float) {
        val scale = MapLabelScale(followSystem = false, factor = MapLabelScale.coerceFactor(factor))
        analyticsService.logEvent(AnalyticsEvent.MapLabelScaleSelected(scale.percent))
        _uiState.updateMapUiState { it.copy(labelScale = scale) }
        viewModelScope.launch {
            settingsRepository.setMapLabelScale(scale)
        }
    }

    private fun selectMapTileScale(tileScale: MapTileScale) {
        analyticsService.logEvent(AnalyticsEvent.MapTileScaleSelected(tileScale))
        _uiState.updateMapUiState { it.copy(tileScale = tileScale) }
        viewModelScope.launch {
            settingsRepository.setMapTileScale(tileScale)
        }
    }

    private fun previewHikingLayer(change: (HikingLayerSettings) -> HikingLayerSettings) {
        _uiState.updateMapUiState { it.copy(hikingLayerSettings = change(it.hikingLayerSettings).coerced()) }
    }

    private fun commitHikingLineWidth(factor: Float) {
        val settings = uiState.value.mapUiState.hikingLayerSettings.copy(lineWidthFactor = factor).coerced()
        analyticsService.logEvent(AnalyticsEvent.HikingLineWidthSelected(settings.lineWidthPercent))
        saveHikingLayerSettings(settings)
    }

    private fun commitHikingSignScale(factor: Float) {
        val settings = uiState.value.mapUiState.hikingLayerSettings.copy(signScaleFactor = factor).coerced()
        analyticsService.logEvent(AnalyticsEvent.HikingSignSizeSelected(settings.signScalePercent))
        saveHikingLayerSettings(settings)
    }

    private fun changeHikingColorByJel(enabled: Boolean) {
        analyticsService.logEvent(AnalyticsEvent.HikingColorByJelChanged(enabled))
        saveHikingLayerSettings(uiState.value.mapUiState.hikingLayerSettings.copy(colorByJel = enabled))
    }

    private fun changeHikingMtbRoutes(visible: Boolean) {
        analyticsService.logEvent(AnalyticsEvent.HikingMtbRoutesChanged(visible))
        saveHikingLayerSettings(uiState.value.mapUiState.hikingLayerSettings.copy(showMtbRoutes = visible))
    }

    private fun saveHikingLayerSettings(settings: HikingLayerSettings) {
        _uiState.updateMapUiState { it.copy(hikingLayerSettings = settings) }
        viewModelScope.launch {
            settingsRepository.setHikingLayerSettings(settings)
        }
    }

    private fun HikingLayerSettings.coerced(): HikingLayerSettings =
        copy(
            lineWidthFactor = HikingLayerSettings.coerceFactor(lineWidthFactor),
            signScaleFactor = HikingLayerSettings.coerceFactor(signScaleFactor),
        )

    private fun toggleHikingLayer() {
        analyticsService.logEvent(AnalyticsEvent.LayerSelected(Layer.HIKING))
        _uiState.updateMapUiState {
            it.copy(hikingLayerVisible = it.hikingLayerVisible.not())
        }
    }

    private fun toggleBikeLayer() {
        analyticsService.logEvent(AnalyticsEvent.LayerSelected(Layer.BIKE))
        _uiState.updateMapUiState { it.copy(bikeLayerVisible = it.bikeLayerVisible.not()) }
    }

    private fun toggleFreemapLayer() {
        analyticsService.logEvent(AnalyticsEvent.LayerSelected(Layer.FREEMAP))
        _uiState.updateMapUiState { it.copy(freemapLayerVisible = it.freemapLayerVisible.not()) }
    }

    private fun switchGpxLayer() {
        val gpxDetails = uiState.value.mapUiState.gpxDetails
        if (gpxDetails == null) {
            showGpxLayerMenu()
        } else {
            _uiState.updateMapUiState {
                it.copy(gpxLayerVisible = it.gpxLayerVisible.not())
            }
        }
    }

    /**
     * An empty collection has nothing to reopen, so the file picker opens right away.
     */
    private fun showGpxLayerMenu() {
        if (gpxLayerMenuJob?.isActive == true) return

        gpxLayerMenuJob = viewModelScope.launch {
            val recentFiles = runCatching { gpxRepository.getRecentGpxFiles(GPX_LAYER_MENU_FILE_LIMIT) }
                .onFailure { Logger.e(it) { "Layers: failed to load recent GPX files." } }
                .getOrDefault(emptyList())
            // The user may have left Layers or loaded a GPX while the files were read
            val uiState = _uiState.value
            if (uiState.sheet !is Sheet.Layers || uiState.mapUiState.gpxDetails != null) return@launch

            if (recentFiles.isEmpty()) {
                showGpxFilePicker()
            } else {
                analyticsService.logEvent(AnalyticsEvent.GpxLayerMenuOpened)
                _uiState.update { it.copy(gpxLayerMenuFiles = recentFiles, isGpxLayerMenuExpanded = true) }
            }
        }
    }

    private fun dismissGpxLayerMenu() {
        _uiState.update { it.copy(isGpxLayerMenuExpanded = false) }
    }

    private fun openGpxLayerMenuFile(uri: String) {
        hideSheet()
        importGpx(uri, AnalyticsEvent.GpxLayerMenuFileSelected)
    }

    private fun openGpxLayerMenuShowAll() {
        analyticsService.logEvent(AnalyticsEvent.GpxLayerMenuShowAllClicked)
        hideSheet()
        viewModelScope.launch {
            sendEffect(MainUiEffects.NavigateToGpxCollection)
        }
    }

    private fun openGpxLayerMenuImport() {
        analyticsService.logEvent(AnalyticsEvent.GpxLayerMenuImportClicked)
        showGpxFilePicker()
    }

    private fun removeGpxLayer() {
        closeGpx(keepSheet = true, analyticsEvent = AnalyticsEvent.GpxLayerRemoved)
    }

    private fun startGpxNavigation() {
        analyticsService.logEvent(AnalyticsEvent.GpxNavigationStarted)
        viewModelScope.launch {
            hideSheet()
            withLocationPermission {
                val wasFollowing = uiState.value.myLocationState.myLocationStatus.isFollowing
                val targetStatus = MyLocationStatus.FollowingLiveCompass
                _uiState.update {
                    it.copy(
                        myLocationState = it.myLocationState.copy(
                            permissionState = PermissionState.Granted,
                            myLocationStatus = targetStatus,
                        ),
                        isMyLocationLoading = !it.myLocationState.hasLocationFix,
                    )
                }
                showMyLocation(targetStatus, animated = true, alreadyFollowing = wasFollowing)
            }
        }
    }

    private fun openMapsNavigation(type: GpxMapsNavigationType) {
        val targetLocation = _uiState.value.mapUiState.gpxDetails?.mapsNavigationTarget(type) ?: return
        analyticsService.logEvent(AnalyticsEvent.GpxMapsNavigationOpened)
        viewModelScope.launch {
            sendEffect(MainUiEffects.OpenMapsNavigation(targetLocation))
        }
    }

    private fun shareGpx() {
        val gpxDetails = _uiState.value.mapUiState.gpxDetails ?: return
        analyticsService.logEvent(AnalyticsEvent.GpxShared(GpxShareSource.DETAILS))
        viewModelScope.launch {
            sendEffect(MainUiEffects.ShareGpxFile(fileUri = gpxDetails.fileUri, fileName = gpxDetails.fileName))
        }
    }

    /**
     * The track closes: the download sheet takes its place, the map highlights the area to download.
     */
    private fun openGpxOfflineDownload() {
        val gpxDetails = _uiState.value.mapUiState.gpxDetails ?: return
        selectedWaypoint.value = null
        cancelPlaceDetailsLoad()
        val sheet = Sheet.OfflineDownload(gpxDetails.toOfflineDownloadSource())
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState.withoutGpx().copy(placeDetails = null),
                sheet = sheet,
            )
        }
        highlightOfflineArea(sheet)
    }

    /**
     * Whatever the map shows closes: the download sheet opens on the highlighted area, as it does from the track.
     */
    private fun openGpxOfflineArea(uri: String) {
        cancelPlaceDetailsLoad()
        viewModelScope.launch {
            _uiState.update { it.copy(isGpxLoading = true, alert = null) }
            runCatching { gpxRepository.readGpxFile(uri) }
                .onSuccess { gpxDetails ->
                    selectedWaypoint.value = null
                    cancelOktJobs()
                    cancelLandscapesJob()
                    oktTrail = null
                    val sheet = Sheet.OfflineDownload(gpxDetails.toOfflineDownloadSource())
                    _uiState.update { uiState ->
                        uiState.copy(
                            mapUiState = uiState.mapUiState.withoutGpx().withoutLandscapes().withoutRoutePlan().copy(
                                placeDetails = null,
                                routeStops = emptyList(),
                                okt = null,
                            ),
                            sheet = sheet,
                            isGpxLoading = false,
                        )
                    }
                    highlightOfflineArea(sheet)
                }
                .onFailure(::onGpxImportFailed)
        }
    }

    /**
     * Whatever the map shows closes, the camera frames a square of the drawing's default size around the place or the
     * map's center.
     */
    private fun openOfflineAreaDraw(fromPlace: Boolean) {
        val placeDetails = _uiState.value.mapUiState.placeDetails.takeIf { fromPlace }
        analyticsService.logEvent(
            if (fromPlace) AnalyticsEvent.OfflineAreaDrawFromPlace else AnalyticsEvent.OfflineAreaDrawFromList,
        )
        val center = placeDetails?.location ?: mapCameraStore.cameraPosition.location
        val name = (placeDetails as? PlaceDetails.PlaceLoaded)?.place?.name
        clearMapFeatures(sheet = Sheet.OfflineAreaDraw(name))
        viewModelScope.launch {
            sendEffect(
                MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(center, zoom = OFFLINE_AREA_DRAW_ZOOM),
                    bearing = 0.0,
                    pitch = 0.0,
                    contentPadding = ContentPadding.MAP_OFFLINE_AREA_DRAW,
                ),
            )
        }
    }

    /**
     * The downloading area stays on the map where the frame was: the map is free to move again.
     */
    private fun lockOfflineAreaDraw(bounds: OfflineAreaBounds) {
        val sheet = _uiState.value.sheet as? Sheet.OfflineAreaDraw ?: return
        analyticsService.logEvent(AnalyticsEvent.OfflineAreaDrawDownloadStarted)
        offlineAreaDrawLockJob = viewModelScope.launch {
            val highlight = withContext(defaultDispatcher) { bounds.toCorridorOutline().toOfflineAreaHighlight() }
            _uiState.update { if (it.sheet == sheet) it.copy(sheet = sheet.copy(highlight = highlight)) else it }
        }
    }

    private fun reframeOfflineAreaDraw() {
        if (_uiState.value.sheet !is Sheet.OfflineAreaDraw) return
        val camera = mapCameraStore.cameraPosition
        viewModelScope.launch {
            sendEffect(
                MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(camera.location, zoom = camera.zoom),
                    bearing = 0.0,
                    pitch = 0.0,
                    contentPadding = ContentPadding.MAP_OFFLINE_AREA_DRAW,
                ),
            )
        }
    }

    private fun openManualOfflineArea(name: String, sourceReference: String) {
        val bounds = manualOfflineAreaBounds(sourceReference) ?: return
        val sheet = Sheet.OfflineDownload(OfflineDownloadSource.Manual(name, bounds))
        clearMapFeatures(sheet)
        highlightOfflineArea(sheet)
    }

    private fun clearMapFeatures(sheet: Sheet) {
        selectedWaypoint.value = null
        cancelPlaceDetailsLoad()
        cancelOktJobs()
        cancelLandscapesJob()
        oktTrail = null
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState.withoutGpx().withoutLandscapes().withoutRoutePlan().copy(
                    placeDetails = null,
                    routeStops = emptyList(),
                    okt = null,
                ),
                sheet = sheet,
                routePlannerHint = null,
                alert = null,
            )
        }
    }

    private fun highlightOfflineArea(sheet: Sheet.OfflineDownload) {
        viewModelScope.launch {
            val highlight = withContext(defaultDispatcher) {
                val outline = when (val source = sheet.source) {
                    is OfflineDownloadSource.Gpx -> corridorOutline(source.path, OfflineArea.GPX_CORRIDOR_RADIUS)
                    is OfflineDownloadSource.Manual -> source.bounds.toCorridorOutline()
                }
                // A GPX file can have a track without a single point
                if (outline.outerRings.isEmpty()) null else outline.toOfflineAreaHighlight()
            }
            if (_uiState.value.sheet != sheet || highlight == null) return@launch
            _uiState.update { it.copy(sheet = sheet.copy(highlight = highlight)) }
            fitCameraTo(highlight.bounds, ContentPadding.MAP_OFFLINE_DOWNLOAD)
        }
    }

    private fun closeGpx(keepSheet: Boolean = false, analyticsEvent: AnalyticsEvent = AnalyticsEvent.GpxClosed) {
        analyticsService.logEvent(analyticsEvent)
        selectedWaypoint.value = null
        cancelPlaceDetailsLoad()
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(
                    mapUiState = uiState.mapUiState
                        .withoutGpx()
                        .copy(placeDetails = null),
                    sheet = if (keepSheet) uiState.sheet else null,
                )
            }
        }
    }

    private fun importGpx(uri: String, analyticsEvent: AnalyticsEvent?) {
        loadGpx(analyticsEvent) { gpxRepository.readGpxFile(uri) }
    }

    private fun loadGpx(
        analyticsEvent: AnalyticsEvent?,
        restored: FeatureSession.Gpx? = null,
        readGpx: suspend () -> GpxDetails,
    ) {
        cancelPlaceDetailsLoad()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGpxLoading = true,
                    alert = null,
                )
            }
            runCatching { readGpx() }
                .onSuccess { gpxDetails ->
                    analyticsEvent?.let { analyticsService.logEvent(it) }
                    val settings = settingsRepository.settings.first()
                    selectedWaypoint.value = null
                    cancelOktJobs()
                    cancelLandscapesJob()
                    oktTrail = null
                    _uiState.update { uiState ->
                        uiState.copy(
                            mapUiState = uiState.mapUiState.withoutLandscapes().withoutRoutePlan().copy(
                                gpxDetails = gpxDetails,
                                placeDetails = null,
                                routeStops = emptyList(),
                                gpxLayerVisible = restored?.isLayerVisible ?: true,
                                gpxRouteVisible = restored?.isRouteVisible ?: true,
                                allDistancesVisible = restored?.isAllDistancesVisible ?: settings.gpxDistancesVisible,
                                gpxSlopeColorsVisible = restored?.isSlopeColorsVisible
                                    ?: settings.gpxSlopeColorsVisible,
                                distanceInfoWindows = emptyList(),
                                okt = null,
                            ),
                            sheet = if (restored?.isSheetVisible == false) null else Sheet.Gpx(gpxDetails),
                            alert = null,
                            isGpxLoading = false,
                        )
                    }
                    if (restored == null) {
                        fitCameraToGpx(gpxDetails.bounds)
                    } else {
                        onSessionRestored(restored)
                    }
                }
                .onFailure { exception ->
                    if (restored == null) onGpxImportFailed(exception) else onGpxRestoreFailed(exception)
                }
        }
    }

    /**
     * The file can be gone since the session was saved, so no alert.
     */
    private fun onGpxRestoreFailed(exception: Throwable) {
        Logger.w(exception) { "Session: failed to restore the GPX file." }
        crashlyticsService.log("Session: GPX restore failed")
        _uiState.update { it.copy(isGpxLoading = false) }
    }

    private fun onGpxImportFailed(exception: Throwable) {
        Logger.e(exception) { "Failed to import GPX file." }
        analyticsService.logEvent(AnalyticsEvent.GpxImportFailed)
        if (exception !is NonGpxFileException && exception !is EmptyGpxContentException) {
            crashlyticsService.recordException(exception)
        }
        _uiState.update { uiState ->
            uiState.copy(
                alert = Alert(
                    title = SharedRes.strings.gpx_import_error_title,
                    message = if (exception is DomainException) {
                        exception.stringResource
                    } else {
                        SharedRes.strings.error_unknown
                    },
                ),
                isGpxLoading = false,
            )
        }
    }

    private fun toggleGpxRouteVisibility() {
        analyticsService.logEvent(AnalyticsEvent.GpxRouteVisibilityToggled)
        _uiState.updateMapUiState {
            it.copy(gpxRouteVisible = it.gpxRouteVisible.not())
        }
    }

    private fun toggleAllDistancesVisibility() {
        analyticsService.logEvent(AnalyticsEvent.GpxDistancesToggled)
        selectedWaypoint.value = null
        _uiState.updateMapUiState {
            it.copy(allDistancesVisible = it.allDistancesVisible.not())
        }
    }

    private fun toggleGpxSlopeColors() {
        analyticsService.logEvent(AnalyticsEvent.GpxSlopeColorsToggled)
        _uiState.updateMapUiState {
            it.copy(gpxSlopeColorsVisible = it.gpxSlopeColorsVisible.not())
        }
    }

    private fun reverseGpxDirection() {
        viewModelScope.launch {
            // Serializes quick repeated taps, so each one reverses the result of the previous
            gpxReverseMutex.withLock {
                val gpxDetails = _uiState.value.mapUiState.gpxDetails?.takeIf { it.isReversible } ?: return@withLock
                analyticsService.logEvent(AnalyticsEvent.GpxDirectionReversed)
                selectedWaypoint.value = null
                val reversed = withContext(defaultDispatcher) { gpxDetails.reversed() }
                _uiState.update { uiState ->
                    if (uiState.mapUiState.gpxDetails?.layerId != gpxDetails.layerId) return@update uiState
                    uiState.copy(
                        mapUiState = uiState.mapUiState.copy(gpxDetails = reversed),
                        sheet = if (uiState.sheet is Sheet.Gpx) Sheet.Gpx(reversed) else uiState.sheet,
                    )
                }
            }
        }
    }

    private fun showGpxOverview() {
        analyticsService.logEvent(AnalyticsEvent.GpxOverviewClicked)
        viewModelScope.launch {
            val gpxDetails = uiState.value.mapUiState.gpxDetails ?: return@launch
            fitCameraToGpx(gpxDetails.bounds)
        }
    }

    private fun selectWaypoint(waypoint: GpxWaypoint) {
        selectedWaypoint.value = waypoint
    }

    private fun dismissDistanceInfoWindow() {
        selectedWaypoint.value = null
        _uiState.updateMapUiState { it.copy(allDistancesVisible = false) }
    }

    private fun openOkt(type: OktType, restored: FeatureSession.Okt? = null) {
        if (restored == null) analyticsService.logEvent(AnalyticsEvent.OktOpened(type.toBlueTrail()))
        selectedWaypoint.value = null
        cancelPlaceDetailsLoad()
        cancelOktJobs()
        cancelLandscapesJob()
        oktJob = viewModelScope.launch {
            _uiState.update { it.copy(sheet = null, isOktLoading = true, alert = null) }
            try {
                showOktTrail(oktRepository.getOktTrail(type), restored)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                onOktLoadFailed(exception)
            }
        }
    }

    private suspend fun showOktTrail(trail: OktTrail, restored: FeatureSession.Okt? = null) {
        val fullTrail = trail.sections.first { it.section.id == trail.type.fullTrailId }
        val selected = restored
            ?.let { session -> trail.sections.firstOrNull { it.section.id == session.selectedSectionId } }
            ?: fullTrail
        val (sections, baseLine) = withContext(defaultDispatcher) {
            trail.sections.map { it.toOktSectionItem(trail.type) } to
                trail.baseLine.toOktLine("okt_base_${trail.type.name}")
        }
        val selectedLine = oktSectionLine(trail, selected, baseLine)
        oktTrail = trail
        observeOktUserPosition(trail)
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState
                    .withoutGpx()
                    .withoutLandscapes()
                    .withoutRoutePlan()
                    .copy(
                        placeDetails = null,
                        routeStops = emptyList(),
                        okt = OktUiState(
                            type = trail.type,
                            sections = sections,
                            selectedSectionId = selected.section.id,
                            baseLine = baseLine,
                            selectedLine = selectedLine,
                            markers = selected.toOktMarkers(),
                            reversedSectionIds = restored?.reversedSectionIds.orEmpty(),
                        ),
                    ),
                sheet = if (restored?.isSheetVisible == false) null else Sheet.Okt,
                isOktLoading = false,
            )
        }
        if (restored == null) fitCameraTo(baseLine.bounds, ContentPadding.MAP_OKT) else onSessionRestored(restored)
    }

    private fun onOktLoadFailed(exception: Exception) {
        Logger.e(exception) { "Okt: failed to load the trail." }
        analyticsService.logEvent(AnalyticsEvent.OktLoadFailed)
        crashlyticsService.recordException(exception)
        _uiState.update {
            it.copy(
                alert = Alert(
                    title = SharedRes.strings.okt_header_title,
                    message = SharedRes.strings.okt_loading_error,
                ),
                isOktLoading = false,
            )
        }
    }

    private fun selectOktSection(sectionId: String) {
        analyticsService.logEvent(AnalyticsEvent.OktSectionSelected(sectionId))
        showOktSection(sectionId, ContentPadding.MAP_OKT)
    }

    private fun startOktSection(sectionId: String) {
        analyticsService.logEvent(AnalyticsEvent.OktSectionStarted(sectionId))
        hideSheet()
        showOktSection(sectionId, ContentPadding.MAP_OKT_STARTED)
    }

    private fun showOktSection(sectionId: String, contentPadding: ContentPadding) {
        val trail = oktTrail ?: return
        val okt = _uiState.value.mapUiState.okt ?: return
        val geometry = trail.sections.firstOrNull { it.section.id == sectionId } ?: return
        oktJob?.cancel()
        oktJob = viewModelScope.launch {
            val line = if (sectionId == okt.selectedSectionId) {
                okt.selectedLine
            } else {
                oktSectionLine(trail, geometry, okt.baseLine)
            }
            _uiState.updateOktUiState {
                it.copy(
                    selectedSectionId = sectionId,
                    selectedLine = line,
                    markers = geometry.toOktMarkers(),
                    selectedMarkerId = null,
                    infoWindow = null,
                )
            }
            fitCameraTo(line.bounds, contentPadding)
        }
    }

    private suspend fun oktSectionLine(trail: OktTrail, geometry: OktSectionGeometry, baseLine: OktLine): OktLine =
        if (geometry.section.id == trail.type.fullTrailId) {
            baseLine
        } else {
            withContext(defaultDispatcher) { geometry.locations.toOktLine("okt_section_${geometry.section.id}") }
        }

    private fun reverseOktSection(sectionId: String) {
        val okt = _uiState.value.mapUiState.okt ?: return
        analyticsService.logEvent(AnalyticsEvent.OktSectionReversed(sectionId))
        _uiState.updateOktUiState {
            val reversedSectionIds = if (it.isReversed(sectionId)) {
                it.reversedSectionIds - sectionId
            } else {
                it.reversedSectionIds + sectionId
            }
            it.copy(reversedSectionIds = reversedSectionIds)
        }
        if (okt.selectedSectionId != sectionId) {
            showOktSection(sectionId, ContentPadding.MAP_OKT)
        }
    }

    private fun openOktSectionWebsite(sectionId: String) {
        val section = _uiState.value.mapUiState.okt?.sections?.firstOrNull { it.id == sectionId } ?: return
        analyticsService.logEvent(AnalyticsEvent.OktSectionLinkClicked(sectionId))
        viewModelScope.launch {
            sendEffect(MainUiEffects.OpenUrl(section.websiteUrl))
        }
    }

    private fun resumeOkt() {
        showSheet(Sheet.Okt)
        refitOktCamera(ContentPadding.MAP_OKT)
    }

    private fun refitOktCamera(contentPadding: ContentPadding) {
        val okt = _uiState.value.mapUiState.okt ?: return
        viewModelScope.launch {
            fitCameraTo(okt.selectedLine.bounds, contentPadding)
        }
    }

    private fun selectNearestOktSection(location: Location) {
        val trail = oktTrail ?: return
        analyticsService.logEvent(AnalyticsEvent.OktLineClicked)
        viewModelScope.launch {
            val nearest = withContext(defaultDispatcher) {
                trail.sections
                    .filter { it.section.id != trail.type.fullTrailId }
                    .minByOrNull { geometry ->
                        val nearestLocation = geometry.locations[geometry.locations.nearestIndexTo(location)]
                        nearestLocation.distanceBetween(location).inMeters
                    }
            } ?: return@launch
            val contentPadding = if (_uiState.value.sheet == Sheet.Okt) {
                ContentPadding.MAP_OKT
            } else {
                ContentPadding.MAP_OKT_STARTED
            }
            showOktSection(nearest.section.id, contentPadding)
        }
    }

    private fun selectOktMarker(marker: OktMarker) {
        analyticsService.logEvent(AnalyticsEvent.OktStampClicked)
        val progress = oktProgressTo(marker)
        _uiState.updateOktUiState {
            it.copy(
                selectedMarkerId = marker.id,
                infoWindow = OktInfoWindowData(marker = marker, title = marker.toInfoWindowTitle())
                    .withProgress(progress),
            )
        }
        viewModelScope.launch {
            sendEffect(
                MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(marker.location),
                    contentPadding = if (_uiState.value.sheet == Sheet.Okt) {
                        ContentPadding.MAP_OKT
                    } else {
                        ContentPadding.MAP_OKT_STARTED
                    },
                ),
            )
        }
    }

    private fun observeOktUserPosition(trail: OktTrail) {
        oktLocationJob?.cancel()
        oktLocationJob = locationMonitoringService.locations()
            .distinctUntilChanged { old, new -> old.distanceBetween(new) < OKT_USER_POSITION_MIN_MOVE }
            .map { location ->
                trail.progressIndex.positionOf(location).takeIf { it.offTrackDistance <= OKT_ON_TRAIL_THRESHOLD }
            }
            .flowOn(defaultDispatcher)
            .onEach { position ->
                oktUserPosition = position
                refreshOktInfoWindowProgress()
            }
            .launchIn(viewModelScope)
    }

    private fun refreshOktInfoWindowProgress() {
        val infoWindow = _uiState.value.mapUiState.okt?.infoWindow?.takeIf { it.distance != null } ?: return
        val progress = oktProgressTo(infoWindow.marker) ?: return
        _uiState.updateOktUiState { okt ->
            okt.copy(
                infoWindow = okt.infoWindow?.takeIf {
                    it.marker.id == infoWindow.marker.id
                }?.withProgress(progress),
            )
        }
    }

    private fun OktInfoWindowData.withProgress(progress: RouteProgress?): OktInfoWindowData =
        copy(
            distance = progress?.let { DistanceFormatter.formatDistance(it.distance) },
            travelTime = progress?.let { TravelTimeFormatter.formatTravelTime(it.travelTime) },
        )

    private fun oktProgressTo(marker: OktMarker): RouteProgress? {
        val trail = oktTrail ?: return null
        val userPosition = oktUserPosition ?: return null
        val markerPosition = trail.markerPositions[marker.id] ?: return null
        return trail.progressIndex.progress(from = userPosition, to = markerPosition)
    }

    private fun dismissOktInfoWindow() {
        _uiState.updateOktUiState { it.copy(selectedMarkerId = null, infoWindow = null) }
    }

    private fun showOktMarkerPlaceDetails() {
        val marker = _uiState.value.mapUiState.okt?.infoWindow?.marker ?: return
        dismissOktInfoWindow()
        showPlaceDetails(marker.location, PlaceDetailsSource.OKT_STAMP)
    }

    private fun closeOkt() {
        analyticsService.logEvent(AnalyticsEvent.OktClosed)
        cancelOktJobs()
        oktTrail = null
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState.copy(okt = null),
                sheet = uiState.sheet.takeUnless { it == Sheet.Okt },
                isOktLoading = false,
            )
        }
    }

    private fun cancelOktJobs() {
        oktJob?.cancel()
        oktJob = null
        oktLocationJob?.cancel()
        oktLocationJob = null
        oktUserPosition = null
    }

    private fun cancelLandscapesJob() {
        landscapesJob?.cancel()
        landscapesJob = null
    }

    private fun showLandscapes(grouping: LandscapesGrouping, restored: FeatureSession.Landscapes? = null) {
        val openedEvent = when (grouping) {
            LandscapesGrouping.LANDSCAPE -> AnalyticsEvent.LandscapesOpened
            LandscapesGrouping.CATEGORY -> AnalyticsEvent.CategoriesOpened
        }
        if (restored == null) analyticsService.logEvent(openedEvent)
        selectedWaypoint.value = null
        cancelPlaceDetailsLoad()
        cancelOktJobs()
        cancelLandscapesJob()
        oktTrail = null
        landscapesJob = viewModelScope.launch {
            val outlines = try {
                landscapeRepository.getLandscapeOutlines()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.e(exception) { "Landscapes: failed to load the outlines." }
                crashlyticsService.recordException(exception)
                return@launch
            }
            landscapeOutlines = outlines
            val landscapes = destinationRepository.getLandscapes()
            val categories = if (grouping == LandscapesGrouping.CATEGORY) {
                withContext(defaultDispatcher) { destinationRepository.getDestinationCategories() }
            } else {
                emptyList()
            }
            _uiState.update { uiState ->
                uiState.copy(
                    mapUiState = uiState.mapUiState
                        .withoutGpx()
                        .withoutRoutePlan()
                        .copy(
                            placeDetails = null,
                            routeStops = emptyList(),
                            okt = null,
                            hikingLayerVisible = false,
                            landscapes = LandscapesUiState(
                                landscapes = landscapes,
                                outlinesGeoJson = outlines.geoJson,
                                labelsGeoJson = outlines.labelsGeoJson,
                                hungaryMaskGeoJson = outlines.hungaryMaskGeoJson,
                                grouping = grouping,
                                categories = categories,
                                selectedLandscapeId = restored?.selectedLandscapeId,
                                selectedCategoryId = restored?.selectedCategoryId,
                                selectedDestinationId = restored?.selectedDestinationId,
                            ),
                        ),
                    sheet = if (restored?.isSheetVisible == false) null else Sheet.Landscapes,
                    isOktLoading = false,
                )
            }
            if (restored == null) fitCameraToLandscapes() else onSessionRestored(restored)
        }
    }

    private fun toggleLandscape(landscapeId: String) {
        val landscapes = _uiState.value.mapUiState.landscapes ?: return
        val selectedLandscapeId = landscapeId.takeUnless { it == landscapes.selectedLandscapeId }
        selectedLandscapeId?.let { analyticsService.logEvent(AnalyticsEvent.LandscapeSelected(it)) }
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState.copy(
                    landscapes = landscapes.copy(
                        selectedLandscapeId = selectedLandscapeId,
                        selectedDestinationId = null,
                    ),
                ),
                sheet = Sheet.Landscapes,
            )
        }
        viewModelScope.launch {
            fitCameraToLandscapes()
        }
    }

    private fun toggleCategory(categoryId: String) {
        val landscapes = _uiState.value.mapUiState.landscapes ?: return
        val selectedId = categoryId.takeUnless { it == landscapes.selectedCategoryId }
        selectedId?.let { analyticsService.logEvent(AnalyticsEvent.CategorySelected(it)) }
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState.copy(
                    landscapes = landscapes.copy(
                        selectedCategoryId = selectedId,
                        selectedDestinationId = null,
                    ),
                ),
                sheet = Sheet.Landscapes,
            )
        }
        viewModelScope.launch {
            fitCameraToLandscapes()
        }
    }

    private fun showAllLandscapes() {
        _uiState.updateLandscapesUiState {
            it.copy(selectedLandscapeId = null, selectedCategoryId = null, selectedDestinationId = null)
        }
        viewModelScope.launch {
            fitCameraToLandscapes()
        }
    }

    private suspend fun fitCameraToLandscapes() {
        val bounds = landscapeOutlines?.bounds ?: return
        val landscapes = _uiState.value.mapUiState.landscapes ?: return
        val destinationLocations = landscapes.destinations.map { it.location }
        val locations = when {
            landscapes.selectedLandscapeId != null ->
                bounds[landscapes.selectedLandscapeId]?.toLocations().orEmpty() + destinationLocations
            landscapes.selectedCategoryId != null -> destinationLocations
            else -> HUNGARY_BOUNDING_BOX.toLocations()
        }
        val target = locations.singleOrNull()
            ?.let { CameraTarget.Center(it, zoom = LANDSCAPES_SINGLE_DESTINATION_ZOOM) }
            ?: CameraTarget.Bounds(locations)
        sendEffect(MapUiEffects.UpdateCamera(target, contentPadding = ContentPadding.MAP_LANDSCAPES))
    }

    private fun selectLandscapesDestination(destination: Destination) {
        analyticsService.logEvent(AnalyticsEvent.LandscapesDestinationClicked(destination.id))
        _uiState.updateLandscapesUiState { it.copy(selectedDestinationId = destination.id) }
        viewModelScope.launch {
            centerCameraOn(destination)
        }
    }

    private suspend fun centerCameraOn(destination: Destination) {
        sendEffect(
            MapUiEffects.UpdateCamera(
                target = CameraTarget.Center(destination.location),
                contentPadding = ContentPadding.MAP_LANDSCAPES_DESTINATION,
            ),
        )
    }

    private fun dismissLandscapesInfoWindow() {
        _uiState.updateLandscapesUiState { it.copy(selectedDestinationId = null) }
    }

    private fun showLandscapesDestinationPlaceDetails() {
        val destination = _uiState.value.mapUiState.landscapes?.selectedDestination ?: return
        dismissLandscapesInfoWindow()
        // The info window already framed the destination at the user's zoom
        showPlace(destination.toPlace(), PlaceDetailsSource.LANDSCAPES, moveCamera = false)
    }

    private fun openLandscapesDestinationRoute() {
        val destination = _uiState.value.mapUiState.landscapes?.selectedDestination ?: return
        openDestinationRoute(destination)
    }

    private fun openDestinationRoute(destination: Destination) {
        val routeGpxFile = destination.routeGpxFile ?: return
        loadGpx(AnalyticsEvent.DestinationEduTrailOpened(destination.id)) {
            gpxRepository.readBundledGpxFile(routeGpxFile)
        }
    }

    private fun openLandscapesDestinationWebsite() {
        val destination = _uiState.value.mapUiState.landscapes?.selectedDestination ?: return
        val website = destination.website ?: return
        analyticsService.logEvent(AnalyticsEvent.DestinationWebsiteOpened(destination.id))
        viewModelScope.launch {
            sendEffect(MainUiEffects.OpenUrl(website))
        }
    }

    private fun resumeLandscapes() {
        val landscapes = _uiState.value.mapUiState.landscapes ?: return
        showSheet(Sheet.Landscapes)
        viewModelScope.launch {
            landscapes.selectedDestination?.let { centerCameraOn(it) }
                ?: fitCameraToLandscapes()
        }
    }

    private fun closeLandscapes() {
        cancelLandscapesJob()
        _uiState.update { uiState ->
            uiState.copy(
                mapUiState = uiState.mapUiState.withoutLandscapes(),
                sheet = uiState.sheet.takeUnless { it == Sheet.Landscapes },
            )
        }
    }

    private fun showGpxFilePicker() {
        viewModelScope.launch {
            hideSheet()
            sendEffect(MainUiEffects.ShowGpxFilePicker)
        }
    }

    private fun refitCameraForLayout(usesSidePanel: Boolean) {
        val previous = this.usesSidePanel
        this.usesSidePanel = usesSidePanel
        if (isScreenshotSceneCameraPending) return showScreenshotSceneCamera(usesSidePanel)
        if (previous == null || previous == usesSidePanel || _uiState.value.sheet == null) return
        val fit = lastCameraFit ?: return
        viewModelScope.launch { sendEffect(fit) }
    }

    private fun showScreenshotSceneCamera(usesSidePanel: Boolean) {
        val scene = AppLaunchConfig.screenshotScene ?: return
        isScreenshotSceneCameraPending = false
        // The side panel leaves room for the Landscapes list next to the map, the bottom sheet does not
        val showsLandscapesPanel = usesSidePanel && scene.showsSheetInSidePanel && scene.landscapes != null
        viewModelScope.launch {
            if (showsLandscapesPanel) {
                // The restored landscapes load later, and their hidden sheet must not close the panel again
                uiState.first { it.mapUiState.landscapes != null }
                showSheet(Sheet.Landscapes)
            }
            if (scene.offlineAreaFrame != null) showSheet(Sheet.OfflineAreaDraw(name = null))
            sendEffect(
                MapUiEffects.UpdateCamera(
                    target = scene.boundsFor(usesSidePanel),
                    bearing = 0.0,
                    pitch = 0.0,
                    contentPadding = if (showsLandscapesPanel) {
                        ContentPadding.MAP_LANDSCAPES_DESTINATION
                    } else {
                        scene.cameraPadding
                    },
                    animated = false,
                ),
            )
            lastCameraFit = null
        }
    }

    private suspend fun sendEffect(uiEffect: UiEffect) {
        Logger.d { "UiEffect: ${uiEffect.toString().trimLongLists()}" }
        when (uiEffect) {
            is MapUiEffects.UpdateCamera -> {
                stopFollowing()
                cameraPadding = uiEffect.contentPadding
                lastCameraFit = uiEffect.takeIf { it.contentPadding != null }
            }
            is MapUiEffects.ShowMyLocation -> {
                cameraPadding = null
                lastCameraFit = null
            }
            is MapUiEffects -> lastCameraFit = null
            else -> Unit
        }
        when (uiEffect) {
            is MainUiEffects -> _mainUiEffects.send(uiEffect)
            is MapUiEffects -> _mapUiEffects.send(uiEffect)
        }
    }

    private fun initLogging() {
        uiState
            .onEach { Logger.d { "MainState: ${it.toLogString()}" } }
            .launchIn(viewModelScope)
    }

    private fun logEventChanges(event: MainUiEvents) {
        // Camera and Route Planner changes arrive on every pan frame and edit
        if (event !is MainUiEvents.MapCameraChanged && event !is MainUiEvents.RoutePlannerStateChanged) {
            Logger.d { "MainEvent: $event" }
        }
    }

    private companion object {
        val PLACE_DETAILS_LOCATION_TIMEOUT = 2.seconds
        val OKT_ON_TRAIL_THRESHOLD = 500.meters
        val OKT_USER_POSITION_MIN_MOVE = 50.meters
        const val LANDSCAPES_SINGLE_DESTINATION_ZOOM = 11.0
        const val GPX_LAYER_MENU_FILE_LIMIT = 3
        val UNFINISHED_DOWNLOADS_DELAY = 2.seconds
        val UNFINISHED_DOWNLOADS_VISIBLE = 10.seconds

        /**
         * The drawing's default square covers about 50 km² on a phone.
         */
        const val OFFLINE_AREA_DRAW_ZOOM = 11.3
    }
}

private fun Location.formatDistanceTo(target: Location): String =
    DistanceFormatter.formatDistance(distanceBetween(target))

/**
 * Every shown place stays as a route stop, refreshed in place when its details change.
 */
private fun MapUiState.withShownPlace(placeDetails: PlaceDetails): MapUiState =
    if (placeDetails is PlaceDetails.Loading) {
        copy(placeDetails = placeDetails)
    } else {
        copy(placeDetails = placeDetails, routeStops = routeStopsWith(placeDetails))
    }

/**
 * The shown place always joins the stops, dropping the oldest one when the plan is full.
 */
private fun MapUiState.routeStopsWith(placeDetails: PlaceDetails): List<PlaceDetails> {
    val index = routeStops.indexOfFirst { it.location == placeDetails.location }
    return when {
        index != -1 -> routeStops.toMutableList().apply { set(index, placeDetails) }
        routeStops.size < RoutePlanConstants.MAX_ROUTE_STOPS -> routeStops + placeDetails
        else -> routeStops.drop(1) + placeDetails
    }
}
