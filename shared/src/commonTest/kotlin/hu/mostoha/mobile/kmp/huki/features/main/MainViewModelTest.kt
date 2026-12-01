package hu.mostoha.mobile.kmp.huki.features.main

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.location.LOCATION
import dev.icerock.moko.permissions.test.createPermissionControllerMock
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.WhatsNewContent
import hu.mostoha.mobile.kmp.huki.data.TEST_GPX_DETAILS
import hu.mostoha.mobile.kmp.huki.data.TEST_GPX_WAY_CLOSED
import hu.mostoha.mobile.kmp.huki.features.map.MapUiEffects
import hu.mostoha.mobile.kmp.huki.model.analytics.AnalyticsEvent
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxShareSource
import hu.mostoha.mobile.kmp.huki.model.analytics.GpxSource
import hu.mostoha.mobile.kmp.huki.model.analytics.HikeRecommender
import hu.mostoha.mobile.kmp.huki.model.analytics.Layer
import hu.mostoha.mobile.kmp.huki.model.analytics.MyLocationMode
import hu.mostoha.mobile.kmp.huki.model.analytics.PlaceDetailsSource
import hu.mostoha.mobile.kmp.huki.model.analytics.RouteLinkSource
import hu.mostoha.mobile.kmp.huki.model.analytics.Screen
import hu.mostoha.mobile.kmp.huki.model.analytics.SearchSection
import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant
import hu.mostoha.mobile.kmp.huki.model.domain.Alert
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.BoundingBox
import hu.mostoha.mobile.kmp.huki.model.domain.CameraPosition
import hu.mostoha.mobile.kmp.huki.model.domain.CameraTarget
import hu.mostoha.mobile.kmp.huki.model.domain.ContentPadding
import hu.mostoha.mobile.kmp.huki.model.domain.Destination
import hu.mostoha.mobile.kmp.huki.model.domain.DestinationType
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxMapsNavigationType
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.model.domain.GpxWaypoint
import hu.mostoha.mobile.kmp.huki.model.domain.HikeRecommendation
import hu.mostoha.mobile.kmp.huki.model.domain.HikingLayerSettings
import hu.mostoha.mobile.kmp.huki.model.domain.IncomingLink
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapLabelScale
import hu.mostoha.mobile.kmp.huki.model.domain.MapPoi
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationStatus
import hu.mostoha.mobile.kmp.huki.model.domain.NonGpxFileException
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.domain.OsmType
import hu.mostoha.mobile.kmp.huki.model.domain.Place
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceCategory
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceDetails
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceSource
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlan
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerHint
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerMode
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerProfile
import hu.mostoha.mobile.kmp.huki.model.domain.RouteStats
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.model.domain.SupportAnimal
import hu.mostoha.mobile.kmp.huki.model.domain.SupporterState
import hu.mostoha.mobile.kmp.huki.model.domain.UnreadableGpxFileException
import hu.mostoha.mobile.kmp.huki.model.domain.UserPreferences
import hu.mostoha.mobile.kmp.huki.model.domain.WaypointType
import hu.mostoha.mobile.kmp.huki.model.domain.toLocations
import hu.mostoha.mobile.kmp.huki.model.mapper.toCurrentWhatsNew
import hu.mostoha.mobile.kmp.huki.model.mapper.toGpxWaypoints
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.mapper.toPlace
import hu.mostoha.mobile.kmp.huki.model.mapper.withDistanceFrom
import hu.mostoha.mobile.kmp.huki.model.network.LocationIqPlace
import hu.mostoha.mobile.kmp.huki.model.network.NetworkError
import hu.mostoha.mobile.kmp.huki.model.network.NetworkResult
import hu.mostoha.mobile.kmp.huki.repository.DefaultIncomingLinkStore
import hu.mostoha.mobile.kmp.huki.repository.DefaultMapCameraStore
import hu.mostoha.mobile.kmp.huki.repository.DestinationRepository
import hu.mostoha.mobile.kmp.huki.repository.FakeLandscapeRepository
import hu.mostoha.mobile.kmp.huki.repository.FakeLocationLinkResolver
import hu.mostoha.mobile.kmp.huki.repository.FakeOfflineDownloadManager
import hu.mostoha.mobile.kmp.huki.repository.FakeOktRepository
import hu.mostoha.mobile.kmp.huki.repository.FakeStoredTileIndex
import hu.mostoha.mobile.kmp.huki.repository.FakeSupporterRepository
import hu.mostoha.mobile.kmp.huki.repository.FakeUnfinishedOfflineDownloads
import hu.mostoha.mobile.kmp.huki.repository.GeocodingRepository
import hu.mostoha.mobile.kmp.huki.repository.GpxRepository
import hu.mostoha.mobile.kmp.huki.repository.LocationLinkResult
import hu.mostoha.mobile.kmp.huki.repository.PlaceHistoryRepository
import hu.mostoha.mobile.kmp.huki.repository.SettingsRepository
import hu.mostoha.mobile.kmp.huki.repository.WhatsNewRepository
import hu.mostoha.mobile.kmp.huki.service.FakeAnalyticsService
import hu.mostoha.mobile.kmp.huki.service.FakeCrashlyticsService
import hu.mostoha.mobile.kmp.huki.service.LocationMonitoringService
import hu.mostoha.mobile.kmp.huki.util.AiRoutePrompt
import hu.mostoha.mobile.kmp.huki.util.MapConstants
import hu.mostoha.mobile.kmp.huki.util.MapConstants.PLACE_DEFAULT_CAMERA_ZOOM
import hu.mostoha.mobile.kmp.huki.util.MyLocationCameraAnimation
import hu.mostoha.mobile.kmp.huki.util.OverviewCameraAnimation
import hu.mostoha.mobile.kmp.huki.util.OverviewCameraTransition
import hu.mostoha.mobile.kmp.huki.util.RoutePlanConstants
import hu.mostoha.mobile.kmp.huki.util.distanceBetween
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.manualOfflineSourceReference
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.maplibre.spatialk.units.extensions.kilometers
import org.maplibre.spatialk.units.extensions.meters
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private companion object {
        const val TRAIL_ROUTES_JSON =
            """[{"id":1,"jel":"k","name":"Kéktúra","ref":"OKT","network":"nwn","route":"hiking","km":22.1},""" +
                """{"id":2,"jel":"z+","name":"Z+","network":"lwn","route":"hiking","km":4.3}]"""
        val UNFINISHED_BANNER_DELAY = 3.seconds
        val UNFINISHED_AREAS = listOf(
            FakeOfflineDownloadManager.area("area-1", "gpx/pilis.gpx", emptyList(), OfflineAreaStatus.INCOMPLETE),
        )
        val UNFINISHED_BANNER = UnfinishedDownloadsBanner(areaIds = listOf("area-1"))
        val DRAWN_AREA_BOUNDS = OfflineAreaBounds(south = 47.7, west = 18.9, north = 47.75, east = 18.95)
        val UNFINISHED_DRAWN_AREA = FakeOfflineDownloadManager.area(
            id = "drawn",
            sourceReference = manualOfflineSourceReference(DRAWN_AREA_BOUNDS),
            layers = emptyList(),
            status = OfflineAreaStatus.INCOMPLETE,
            kind = OfflineAreaKind.MANUAL,
        )

        /**
         * A fresh start flies in from the Hungary overview, a zoom change long enough for the max duration.
         */
        private val FLY_IN_DURATION_MS = MyLocationCameraAnimation.MAX_DURATION.inWholeMilliseconds
        private val FOLLOW_DURATION_MS = MyLocationCameraAnimation.MIN_DURATION.inWholeMilliseconds
        private val TEST_DESTINATION = Destination(
            id = "1",
            name = "Kékestető",
            town = "Mátraszentimre",
            type = DestinationType.PEAK,
            location = Location(47.8721, 20.0102),
            description = SharedRes.strings.destinations_type_peak,
            popularity = 10,
        )
        private val TEST_PLACE = Place(
            osmId = "1",
            location = Location(47.4979, 19.0402),
            name = "Budapest",
            placeSource = PlaceSource.SEARCH_AUTOCOMPLETE,
        )
        private val TEST_LONG_TAP_LOCATION = Location(47.7181, 18.8948)
        private val TEST_MAP_POI = MapPoi(
            name = "Bohém Büfé",
            location = Location(47.7193, 18.8955),
            maki = "fast-food",
            poiClass = "food_and_drink",
        )
        private const val TEST_GEO_LINK = "geo:47.7181,18.8948"
        private const val TEST_INCOMING_GPX_URI = "content://com.android.providers.downloads.documents/document/42"
        private val TEST_LOCATION_IQ_PLACE = LocationIqPlace(
            placeId = "1",
            osmId = "2",
            osmType = "node",
            licence = "LocationIQ",
            lat = 47.7185,
            lon = 18.8951,
            displayName = "Dobogókő, Pilisszentkereszt, Pest, Hungary",
            displayPlace = "Dobogókő",
            displayAddress = "Pilisszentkereszt, Pest, Hungary",
            type = "peak",
        )
        private val TEST_ROUTE_PLAN = RoutePlan(
            waypoints = listOf(Location(47.5, 19.0), Location(47.7, 18.9)),
            locations = listOf(Location(47.5, 19.0, 300.0), Location(47.7, 18.9, 420.0)),
            routeStats = RouteStats(
                travelTime = 1.hours,
                distance = 8500.meters,
                incline = 240,
                decline = 120,
            ),
        )
        private val TEST_PLACE_WITH_BOUNDING_BOX = TEST_PLACE.copy(
            boundingBox = BoundingBox(
                north = 47.6131,
                east = 19.3343,
                south = 47.3496,
                west = 18.9261,
            ),
        )
    }

    private val testDispatcher = StandardTestDispatcher()
    private val gpxRepository = mock<GpxRepository>()
    private val placeHistoryRepository = mock<PlaceHistoryRepository>(MockMode.autoUnit)
    private val destinationRepository = mock<DestinationRepository>(MockMode.autoUnit)
    private val settingsRepository = mock<SettingsRepository>(MockMode.autoUnit) {
        every { settings } returns flowOf(UserPreferences.DEFAULTS)
    }
    private val mapCameraStore = DefaultMapCameraStore()
    private val whatsNewRepository = mock<WhatsNewRepository>(MockMode.autoUnit) {
        everySuspend { shouldShowWhatsNew() } returns false
    }
    private val analyticsService = FakeAnalyticsService()
    private val supporterRepository = FakeSupporterRepository()
    private val unfinishedOfflineDownloads = FakeUnfinishedOfflineDownloads()
    private val crashlyticsService = FakeCrashlyticsService()
    private val incomingLinkStore = DefaultIncomingLinkStore()
    private val locationLinkResolver = FakeLocationLinkResolver()
    private var reverseGeocodeResult: NetworkResult<LocationIqPlace?> = NetworkResult.Success(TEST_LOCATION_IQ_PLACE)
    private val geocodingRepository = object : GeocodingRepository {
        override suspend fun autocomplete(searchText: String) = NetworkResult.Success(emptyList<LocationIqPlace>())

        override suspend fun reverseGeocode(location: Location): NetworkResult<LocationIqPlace?> = reverseGeocodeResult
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Given a supporter - When view model init - Then the supporter animal is in the state`() {
        runTest {
            supporterRepository.supporterState.value = SupporterState(oneTimePurchaseCounts = mapOf(SupportAnimal.OWL to 1))

            val viewModel = createViewModel(grantedPermission = false)
            advanceUntilIdle()

            viewModel.uiState.value.supporterAnimal shouldBe SupportAnimal.OWL
        }
    }

    @Test
    fun `Given a non-supporter - When they become a supporter - Then the supporter animal is updated`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = false)
            advanceUntilIdle()
            viewModel.uiState.value.supporterAnimal shouldBe null

            supporterRepository.supporterState.value = SupporterState(activeSubscriptions = setOf(SupportAnimal.BEAR))
            advanceUntilIdle()

            viewModel.uiState.value.supporterAnimal shouldBe SupportAnimal.BEAR
        }
    }

    @Test
    fun `Given the map - When the search bar support button is clicked - Then it is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = false)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchBarSupportClicked)

            analyticsService.loggedEvents shouldContain AnalyticsEvent.SearchBarSupportClicked
        }
    }

    @Test
    fun `Given following my location - When location link arrives - Then PlaceDetails opens there and following stops`() {
        runTest {
            locationLinkResolver.result = LocationLinkResult.Coordinates(TEST_LONG_TAP_LOCATION)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)

                incomingLinkStore.push(IncomingLink.Text(TEST_GEO_LINK))
                advanceUntilIdle()

                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(TEST_LONG_TAP_LOCATION, zoom = PLACE_DEFAULT_CAMERA_ZOOM),
                )
                ensureAllEventsConsumed()
            }
            with(viewModel.uiState.value) {
                sheet shouldBe Sheet.PlaceDetails
                mapUiState.placeDetails?.location shouldBe TEST_LONG_TAP_LOCATION
                myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            }
            incomingLinkStore.pendingLink.value shouldBe null
            analyticsService.loggedEvents shouldContain AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.LOCATION_LINK)
        }
    }

    @Test
    fun `Given app launched from a location link - When view model init - Then the camera goes to the link instead of my location`() {
        runTest {
            locationLinkResolver.result = LocationLinkResult.Coordinates(TEST_LONG_TAP_LOCATION)
            incomingLinkStore.push(IncomingLink.Text(TEST_GEO_LINK))

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(TEST_LONG_TAP_LOCATION, zoom = PLACE_DEFAULT_CAMERA_ZOOM),
                )
                ensureAllEventsConsumed()
            }
            viewModel.uiState.value.myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            viewModel.uiState.value.sheet shouldBe Sheet.PlaceDetails
        }
    }

    @Test
    fun `Given app launched with text without a location link - When view model init - Then it flies to my location`() {
        runTest {
            incomingLinkStore.push(IncomingLink.Text("See you at the trailhead!"))

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                ensureAllEventsConsumed()
            }
            viewModel.uiState.value.alert?.title shouldBe SharedRes.strings.location_link_unsupported_title
        }
    }

    @Test
    fun `Given location links - When they resolve - Then only the found location brings the map to the front`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.linkOpened.test {
                locationLinkResolver.result = LocationLinkResult.Unsupported
                incomingLinkStore.push(IncomingLink.Text("See you at the trailhead!"))
                advanceUntilIdle()
                expectNoEvents()

                locationLinkResolver.result = LocationLinkResult.Coordinates(TEST_LONG_TAP_LOCATION)
                incomingLinkStore.push(IncomingLink.Text(TEST_GEO_LINK))
                advanceUntilIdle()
                awaitItem()
            }
            viewModel.uiState.value.sheet shouldBe Sheet.PlaceDetails
        }
    }

    @Test
    fun `Given link to a named place - When location link arrives - Then the found place opens in PlaceDetails`() {
        runTest {
            val place = Place(
                osmId = "42",
                name = "Dobogókő",
                placeSource = PlaceSource.SEARCH_AUTOCOMPLETE,
                address = "Pilisszentkereszt",
                location = TEST_LONG_TAP_LOCATION,
            )
            locationLinkResolver.result = LocationLinkResult.PlaceFound(place)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.Text("https://maps.app.goo.gl/AbC"))
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe Sheet.PlaceDetails
            viewModel.uiState.value.mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(place)
        }
    }

    @Test
    fun `Given link without a location - When location link arrives - Then an alert is shown and logged`() {
        runTest {
            locationLinkResolver.result = LocationLinkResult.Unsupported
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.Text("See you at the trailhead!"))
            advanceUntilIdle()

            viewModel.uiState.value.alert shouldBe Alert(
                title = SharedRes.strings.location_link_unsupported_title,
                message = SharedRes.strings.location_link_unsupported_message,
            )
            viewModel.uiState.value.sheet shouldBe null
            analyticsService.loggedEvents shouldContain AnalyticsEvent.LocationLinkUnsupported
        }
    }

    @Test
    fun `Given no internet - When short location link arrives - Then the network error alert is shown`() {
        runTest {
            locationLinkResolver.result = LocationLinkResult.Failed(NetworkError.NO_INTERNET)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.Text("https://maps.app.goo.gl/AbC"))
            advanceUntilIdle()

            viewModel.uiState.value.alert shouldBe Alert(
                title = SharedRes.strings.network_error_no_internet_title,
                message = SharedRes.strings.network_error_no_internet_message,
            )
        }
    }

    private fun gpxFileItem(fileName: String): GpxFileItem =
        GpxFileItem(
            fileName = fileName,
            fileUri = "uri/$fileName",
            trackId = "track-$fileName",
            title = null,
            totalDistance = 10.kilometers,
            travelTime = 2.hours,
            incline = 100,
            decline = 100,
            lastModified = Clock.System.now(),
            lastOpened = Clock.System.now(),
            origin = GpxOrigin.EXTERNAL,
        )

    private fun createViewModel(
        grantedPermission: Boolean,
        allowPermission: Boolean = true,
        locationMonitoringService: LocationMonitoringService = locationMonitoringService(lastKnownLocation = null),
    ): MainViewModel {
        val allow = if (allowPermission) setOf(Permission.LOCATION) else emptySet()
        val granted = if (grantedPermission) setOf(Permission.LOCATION) else emptySet()
        return MainViewModel(
            permissionsController = createPermissionControllerMock(
                allow = allow,
                granted = granted,
            ),
            gpxRepository = gpxRepository,
            placeHistoryRepository = placeHistoryRepository,
            destinationRepository = destinationRepository,
            geocodingRepository = geocodingRepository,
            locationMonitoringService = locationMonitoringService,
            settingsRepository = settingsRepository,
            mapCameraStore = mapCameraStore,
            whatsNewRepository = whatsNewRepository,
            oktRepository = FakeOktRepository(),
            landscapeRepository = FakeLandscapeRepository(),
            incomingLinkStore = incomingLinkStore,
            locationLinkResolver = locationLinkResolver,
            supporterRepository = supporterRepository,
            storedTileIndex = FakeStoredTileIndex(),
            unfinishedOfflineDownloads = unfinishedOfflineDownloads,
            analyticsService = analyticsService,
            crashlyticsService = crashlyticsService,
            defaultDispatcher = testDispatcher,
            savedStateHandle = SavedStateHandle(),
        )
    }

    private fun locationMonitoringService(
        lastKnownLocation: Location?,
        updates: SharedFlow<Location> = MutableSharedFlow(),
    ) = object : LocationMonitoringService {
        override val locationUpdates: SharedFlow<Location> = updates
        override suspend fun lastKnownLocation(): Location? = lastKnownLocation
    }

    @Test
    fun `Given not granted location permission - When allow - Then uiState has Granted Following`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = false, allowPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.NotDetermined
                    myLocationStatus shouldBe MyLocationStatus.NotAvailable
                }

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.Granted
                    myLocationStatus shouldBe MyLocationStatus.Following
                }
            }
        }
    }

    @Test
    fun `Given not granted location permission - When disallow - Then uiState has Denied`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = false, allowPermission = false)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.NotDetermined
                    myLocationStatus shouldBe MyLocationStatus.NotAvailable
                }

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.Denied
                    myLocationStatus shouldBe MyLocationStatus.NotAvailable
                }

                analyticsService.loggedEvents shouldBe listOf(
                    AnalyticsEvent.LocationPermissionDenied(deniedAlways = false),
                )
            }
        }
    }

    @Test
    fun `Given granted location permission - When init - Then uiState has Granted Following`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.Granted
                    myLocationStatus shouldBe MyLocationStatus.Following
                }
            }
        }
    }

    @Test
    fun `Given Following my location - When MyLocationClicked - Then uiState has FollowingLiveCompass`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass
            }
        }
    }

    @Test
    fun `Given FollowingLiveCompass my location - When MyLocationClicked - Then uiState has Following`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
                viewModel.onEvent(MainUiEvents.MyLocationClicked)
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
            }
        }
    }

    @Test
    fun `Given camera away from my location - When MyLocationClicked - Then ShowMyLocation has the max duration`() {
        runTest {
            val updates = MutableSharedFlow<Location>()
            val service = locationMonitoringService(lastKnownLocation = null, updates = updates)
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            val myLocation = Location(latitude = 47.5316, longitude = 21.6273)
            val camera = CameraPosition(location = Location(47.7181, 18.8948), zoom = 16.0, bearing = 0.0, pitch = 0.0)
            advanceUntilIdle()
            updates.emit(myLocation)
            viewModel.onEvent(MainUiEvents.FollowingDisabled)
            viewModel.onEvent(MainUiEvents.MapCameraChanged(camera))
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem()
                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given location with altitude - When location updates - Then uiState has rounded altitude`() {
        runTest {
            val updates = MutableSharedFlow<Location>()
            val service = locationMonitoringService(lastKnownLocation = null, updates = updates)
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()

            updates.emit(Location(latitude = 47.7, longitude = 18.9, altitude = 699.6))
            advanceUntilIdle()

            viewModel.uiState.value.myLocationState.altitude shouldBe 700
        }
    }

    @Test
    fun `Given location with altitude - When location without altitude arrives - Then uiState altitude is cleared`() {
        runTest {
            val updates = MutableSharedFlow<Location>()
            val altitudeLocation = Location(latitude = 47.7, longitude = 18.9, altitude = 699.6)
            val service = locationMonitoringService(lastKnownLocation = altitudeLocation, updates = updates)
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()

            updates.emit(Location(latitude = 47.7, longitude = 18.9, altitude = null))
            advanceUntilIdle()

            viewModel.uiState.value.myLocationState.altitude shouldBe null
        }
    }

    @Test
    fun `Given FollowingLiveCompass my location - When MyLocationLongClicked - Then it stays FollowingLiveCompass`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
                viewModel.onEvent(MainUiEvents.MyLocationClicked)
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass

                viewModel.onEvent(MainUiEvents.MyLocationLongClicked)

                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given Default my location - When MyLocationLongClicked - Then uiState has FollowingLiveCompass`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem()
                viewModel.onEvent(MainUiEvents.FollowingDisabled)
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default

                viewModel.onEvent(MainUiEvents.MyLocationLongClicked)

                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass
            }
        }
    }

    @Test
    fun `Given FollowingLiveCompass - When CompassClicked - Then uiState has Following`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
                viewModel.onEvent(MainUiEvents.MyLocationClicked)
                with(awaitItem()) {
                    myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass
                    isSearchBarVisible shouldBe false
                }

                viewModel.onEvent(MainUiEvents.CompassClicked)

                with(awaitItem()) {
                    myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
                    isSearchBarVisible shouldBe true
                }
            }
        }
    }

    @Test
    fun `Given FollowingLiveCompass - When CompassClicked - Then uiEffect is animated ShowMyLocation Following`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                viewModel.onEvent(MainUiEvents.MyLocationClicked)
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(
                    MyLocationStatus.FollowingLiveCompass,
                    FOLLOW_DURATION_MS,
                )

                viewModel.onEvent(MainUiEvents.CompassClicked)

                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FOLLOW_DURATION_MS)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given Default - When CompassClicked - Then uiState still has Default`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
                viewModel.onEvent(MainUiEvents.FollowingDisabled)
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default

                viewModel.onEvent(MainUiEvents.CompassClicked)
                advanceUntilIdle()

                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given Default - When CompassClicked - Then uiEffect is ResetBearing`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                viewModel.onEvent(MainUiEvents.FollowingDisabled)

                viewModel.onEvent(MainUiEvents.CompassClicked)

                awaitItem() shouldBe MapUiEffects.ResetBearing
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given FollowingLiveCompass - When the map is recreated - Then uiEffect is instant ShowMyLocation keeping the zoom`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapCreated)

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                viewModel.onEvent(MainUiEvents.MyLocationClicked)
                awaitItem()

                viewModel.onEvent(MainUiEvents.MapCreated)

                awaitItem() shouldBe MapUiEffects.ShowMyLocation(
                    MyLocationStatus.FollowingLiveCompass,
                    maxDurationMs = 0,
                    keepZoom = true,
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given Following - When the map is created the first time - Then no uiEffect is sent`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)

                viewModel.onEvent(MainUiEvents.MapCreated)
                advanceUntilIdle()

                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given Default - When the map is recreated - Then no uiEffect is sent`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapCreated)

            viewModel.mapUiEffects.test {
                awaitItem()
                viewModel.onEvent(MainUiEvents.FollowingDisabled)

                viewModel.onEvent(MainUiEvents.MapCreated)
                advanceUntilIdle()

                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given Following - When a place is selected - Then following stops`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following

                viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
                advanceUntilIdle()

                expectMostRecentItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            }
        }
    }

    @Test
    fun `Given Following - When ZoomInClicked - Then uiEffect is Zoom zoomIn`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)

                viewModel.onEvent(MainUiEvents.ZoomInClicked)

                awaitItem() shouldBe MapUiEffects.Zoom(zoomIn = true)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given FollowingLiveCompass - When ZoomOutClicked - Then uiEffect is Zoom zoomOut`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                viewModel.onEvent(MainUiEvents.MyLocationClicked)
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(
                    MyLocationStatus.FollowingLiveCompass,
                    FOLLOW_DURATION_MS,
                )

                viewModel.onEvent(MainUiEvents.ZoomOutClicked)

                awaitItem() shouldBe MapUiEffects.Zoom(zoomIn = false)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given Default my location - When ZoomInClicked - Then uiEffect is Zoom zoomIn`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                viewModel.onEvent(MainUiEvents.FollowingDisabled)

                viewModel.onEvent(MainUiEvents.ZoomInClicked)

                awaitItem() shouldBe MapUiEffects.Zoom(zoomIn = true)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given Following my location - When MyLocationUpdated - Then uiState has Default MyLocationStatus`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following

                viewModel.onEvent(MainUiEvents.FollowingDisabled)

                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            }
        }
    }

    @Test
    fun `Given granted location permission - When init - Then uiEffect is animated ShowMyLocation`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given granted location permission - When MyLocationClicked - Then uiEffect is animated ShowMyLocation`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(
                    MyLocationStatus.Following,
                    maxDurationMs = FLY_IN_DURATION_MS,
                )

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                awaitItem() shouldBe MapUiEffects.ShowMyLocation(
                    MyLocationStatus.FollowingLiveCompass,
                    maxDurationMs = FOLLOW_DURATION_MS,
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given granted permission and no fix - When init - Then isMyLocationLoading is true`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().isMyLocationLoading shouldBe true
            }
        }
    }

    @Test
    fun `Given searching my location - When MyLocationReceived - Then isMyLocationLoading is false`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().isMyLocationLoading shouldBe true

                viewModel.onEvent(MainUiEvents.MyLocationReceived)

                awaitItem().isMyLocationLoading shouldBe false
            }
        }
    }

    @Test
    fun `Given location fix received - When MyLocationClicked - Then isMyLocationLoading stays false`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().isMyLocationLoading shouldBe true

                viewModel.onEvent(MainUiEvents.MyLocationReceived)
                awaitItem().isMyLocationLoading shouldBe false

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                with(awaitItem()) {
                    myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass
                    isMyLocationLoading shouldBe false
                }
            }
        }
    }

    @Test
    fun `Given granted permission - When GpxStartNavigationClicked - Then uiState has FollowingLiveCompass`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Following

                viewModel.onEvent(GpxUiEvents.GpxStartNavigationClicked)

                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass
            }
        }
    }

    @Test
    fun `Given not granted permission - When GpxStartNavigationClicked and allow - Then FollowingLiveCompass`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = false, allowPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.NotDetermined
                    myLocationStatus shouldBe MyLocationStatus.NotAvailable
                }

                viewModel.onEvent(GpxUiEvents.GpxStartNavigationClicked)

                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.Granted
                    myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass
                }
            }
        }
    }

    @Test
    fun `Given not granted permission - When GpxStartNavigationClicked and disallow - Then stays NotAvailable Denied`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = false, allowPermission = false)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.NotDetermined
                    myLocationStatus shouldBe MyLocationStatus.NotAvailable
                }

                viewModel.onEvent(GpxUiEvents.GpxStartNavigationClicked)

                with(awaitItem().myLocationState) {
                    permissionState shouldBe PermissionState.Denied
                    myLocationStatus shouldBe MyLocationStatus.NotAvailable
                }
            }
        }
    }

    @Test
    fun `When LayersClicked - Then uiState sheet is Layers`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(LayersUiEvents.LayersClicked)

                awaitItem().sheet shouldBe Sheet.Layers
            }
        }
    }

    @Test
    fun `When DiscoverClicked - Then uiState sheet is Discover`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(MainUiEvents.DiscoverClicked)

                awaitItem().sheet shouldBe Sheet.Discover
            }
        }
    }

    @Test
    fun `Given Discover sheet over Bukk - When HikeRecommendationClicked - Then Bukk url is opened and event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(
                MainUiEvents.MapCameraChanged(
                    CameraPosition(location = Location(48.05, 20.5), zoom = 10.0, bearing = 0.0, pitch = 0.0),
                ),
            )
            viewModel.onEvent(MainUiEvents.DiscoverClicked)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.HikeRecommendationClicked(HikeRecommendation.AKTIVKALANDOR))

                awaitItem() shouldBe MainUiEffects.OpenUrl("https://aktivkalandor.hu/tajegysegek/bukk")
                ensureAllEventsConsumed()
            }
            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.HikeRecommendationSelected(HikeRecommender.AKTIVKALANDOR),
            )
            viewModel.uiState.value.sheet shouldBe Sheet.Discover
        }
    }

    @Test
    fun `Given Discover sheet - When HikeRecommendationsInfoClicked - Then info opened event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.DiscoverClicked)
            viewModel.onEvent(MainUiEvents.HikeRecommendationsInfoClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.HikeRecommendationsInfoOpened)
            viewModel.uiState.value.sheet shouldBe Sheet.Discover
        }
    }

    @Test
    fun `Given Discover sheet - When HikeRecommendationsGpxGuideClicked - Then sheet is hidden and NavigateToGpxGuide is emitted`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.DiscoverClicked)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.HikeRecommendationsGpxGuideClicked)

                awaitItem() shouldBe MainUiEffects.NavigateToGpxGuide
                ensureAllEventsConsumed()
            }
            viewModel.uiState.value.sheet shouldBe null
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.HikeRecommendationsGpxGuideClicked)
        }
    }

    @Test
    fun `Given Discover sheet - When DiscoverBrowseDestinationsClicked - Then sheet is hidden and NavigateToDestinations is emitted`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.DiscoverClicked)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.DiscoverBrowseDestinationsClicked)

                awaitItem() shouldBe MainUiEffects.NavigateToDestinations
                ensureAllEventsConsumed()
            }
            viewModel.uiState.value.sheet shouldBe null
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.DiscoverBrowseDestinationsClicked)
        }
    }

    @Test
    fun `Given Search sheet - When SearchSeeAllClicked - Then see all event is logged per section`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            SearchSection.entries.forEach { viewModel.onEvent(MainUiEvents.SearchSeeAllClicked(it)) }
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe SearchSection.entries.map { AnalyticsEvent.SearchSeeAllClicked(it) }
        }
    }

    @Test
    fun `Given Layers sheet - When ModalSheetDismissed - Then uiState sheet is SearchBar`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(LayersUiEvents.LayersClicked)
                awaitItem().sheet shouldBe Sheet.Layers

                viewModel.onEvent(MainUiEvents.SheetDismissed)
                awaitItem().sheet shouldBe null
            }
        }
    }

    @Test
    fun `Given OUTDOORS - When BaseLayerSelected - Then uiState has SATELLITE`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().mapUiState.baseLayer shouldBe BaseLayer.OUTDOORS

                viewModel.onEvent(LayersUiEvents.BaseLayerSelected(BaseLayer.SATELLITE))

                awaitItem().mapUiState.baseLayer shouldBe BaseLayer.SATELLITE
            }
        }
    }

    @Test
    fun `Given OUTDOORS with hiking layer - When TuHu selected then hiking toggled then OUTDOORS selected - Then hiking layer follows TuHu`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().mapUiState.hikingLayerVisible shouldBe true

                viewModel.onEvent(LayersUiEvents.BaseLayerSelected(BaseLayer.TUHU))

                with(awaitItem().mapUiState) {
                    baseLayer shouldBe BaseLayer.TUHU
                    hikingLayerVisible shouldBe false
                }

                viewModel.onEvent(LayersUiEvents.HikingLayerSelected)

                awaitItem().mapUiState.hikingLayerVisible shouldBe true

                viewModel.onEvent(LayersUiEvents.HikingLayerSelected)

                awaitItem().mapUiState.hikingLayerVisible shouldBe false

                viewModel.onEvent(LayersUiEvents.BaseLayerSelected(BaseLayer.OUTDOORS))

                with(awaitItem().mapUiState) {
                    baseLayer shouldBe BaseLayer.OUTDOORS
                    hikingLayerVisible shouldBe true
                }
            }
        }
    }

    @Test
    fun `Given stored TuHu base layer - When view model created - Then hiking layer is hidden`() {
        runTest {
            every { settingsRepository.settings } returns flowOf(UserPreferences.DEFAULTS.copy(baseLayer = BaseLayer.TUHU))

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                baseLayer shouldBe BaseLayer.TUHU
                hikingLayerVisible shouldBe false
            }
        }
    }

    @Test
    fun `When HikingLayerSelected - Then uiState has switched hiking layer visibility`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().mapUiState.hikingLayerVisible shouldBe true

                viewModel.onEvent(LayersUiEvents.HikingLayerSelected)

                awaitItem().mapUiState.hikingLayerVisible shouldBe false

                viewModel.onEvent(LayersUiEvents.HikingLayerSelected)

                awaitItem().mapUiState.hikingLayerVisible shouldBe true
            }
        }
    }

    @Test
    fun `When FreemapLayerSelected - Then uiState has switched Freemap layer visibility`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().mapUiState.freemapLayerVisible shouldBe false

                viewModel.onEvent(LayersUiEvents.FreemapLayerSelected)

                awaitItem().mapUiState.freemapLayerVisible shouldBe true

                viewModel.onEvent(LayersUiEvents.FreemapLayerSelected)

                awaitItem().mapUiState.freemapLayerVisible shouldBe false
            }
        }
    }

    @Test
    fun `When BikeLayerSelected - Then uiState has switched bike layer visibility`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().mapUiState.bikeLayerVisible shouldBe false

                viewModel.onEvent(LayersUiEvents.BikeLayerSelected)

                awaitItem().mapUiState.bikeLayerVisible shouldBe true

                viewModel.onEvent(LayersUiEvents.BikeLayerSelected)

                awaitItem().mapUiState.bikeLayerVisible shouldBe false
            }
        }
    }

    @Test
    fun `Given stored base layer - When view model created - Then uiState has the stored base layer`() {
        runTest {
            every { settingsRepository.settings } returns flowOf(UserPreferences.DEFAULTS.copy(baseLayer = BaseLayer.SATELLITE))

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.baseLayer shouldBe BaseLayer.SATELLITE
        }
    }

    @Test
    fun `Given stored map rotation flag - When view model created - Then uiState has rotation disabled`() {
        runTest {
            every { settingsRepository.settings } returns flowOf(UserPreferences.DEFAULTS.copy(mapRotationEnabled = false))

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.rotationEnabled shouldBe false
        }
    }

    @Test
    fun `Given stored map label scale - When view model created - Then uiState has the stored scale`() {
        runTest {
            val labelScale = MapLabelScale(followSystem = false, factor = 1.5f)
            every { settingsRepository.settings } returns flowOf(UserPreferences.DEFAULTS.copy(mapLabelScale = labelScale))

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.labelScale shouldBe labelScale
        }
    }

    @Test
    fun `When MapLabelScaleClicked - Then map label scale sheet is shown`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.MapLabelScaleClicked)

            viewModel.uiState.value.sheet shouldBe Sheet.MapLabelScale
        }
    }

    @Test
    fun `When HikingLayerSettingsClicked - Then hiking layer settings sheet is shown`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.HikingLayerSettingsClicked)

            viewModel.uiState.value.sheet shouldBe Sheet.HikingLayerSettings
        }
    }

    @Test
    fun `When HikingTrailClicked - Then hiking trails sheet is shown and its routes are highlighted`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked(TRAIL_ROUTES_JSON))

            val sheet = viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.HikingTrails>()
            sheet.routes.map { it.id } shouldBe listOf(1L, 2L)
            viewModel.uiState.value.mapUiState.highlightedTrailRouteIds shouldBe listOf(1L, 2L)
            analyticsService.loggedEvents shouldContain AnalyticsEvent.HikingTrailClicked
        }
    }

    @Test
    fun `Given hiking trails sheet - When HikingTrailRouteClicked twice - Then the route is highlighted then all again`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked(TRAIL_ROUTES_JSON))

            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailRouteClicked(routeId = 2L))

            (viewModel.uiState.value.sheet as Sheet.HikingTrails).selectedRouteId shouldBe 2L
            viewModel.uiState.value.mapUiState.highlightedTrailRouteIds shouldBe listOf(2L)

            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailRouteClicked(routeId = 2L))

            (viewModel.uiState.value.sheet as Sheet.HikingTrails).selectedRouteId shouldBe null
            viewModel.uiState.value.mapUiState.highlightedTrailRouteIds shouldBe listOf(1L, 2L)
        }
    }

    @Test
    fun `Given hiking trails sheet - When SheetDismissed - Then the highlight is cleared`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked(TRAIL_ROUTES_JSON))

            viewModel.onEvent(MainUiEvents.SheetDismissed)

            viewModel.uiState.value.sheet shouldBe null
            viewModel.uiState.value.mapUiState.highlightedTrailRouteIds shouldBe emptyList()
        }
    }

    @Test
    fun `Given a selected trail route - When the sheet is dismissed - Then the route stays highlighted until a map tap`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked(TRAIL_ROUTES_JSON))
            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailRouteClicked(routeId = 2L))

            viewModel.onEvent(MainUiEvents.SheetDismissed)

            viewModel.uiState.value.mapUiState.highlightedTrailRouteIds shouldBe listOf(2L)

            viewModel.onEvent(MainUiEvents.MapClicked)

            viewModel.uiState.value.mapUiState.highlightedTrailRouteIds shouldBe emptyList()
        }
    }

    @Test
    fun `Given a selected trail route - When HikingTrailsCloseClicked - Then the sheet closes and the highlight is cleared`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked(TRAIL_ROUTES_JSON))
            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailRouteClicked(routeId = 2L))

            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailsCloseClicked)

            viewModel.uiState.value.sheet shouldBe null
            viewModel.uiState.value.mapUiState.highlightedTrailRouteIds shouldBe emptyList()
        }
    }

    @Test
    fun `When HikingTrailClicked with a single route - Then the route is selected`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked("""[{"id":7,"jel":"z+","name":"Z+","km":1.6}]"""))

            (viewModel.uiState.value.sheet as Sheet.HikingTrails).selectedRouteId shouldBe 7L
        }
    }

    @Test
    fun `When HikingTrailSymbolClicked - Then the symbol click is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailSymbolClicked)

            analyticsService.loggedEvents shouldContain AnalyticsEvent.HikingTrailSymbolClicked
        }
    }

    @Test
    fun `When HikingTrailClicked with invalid routes - Then no sheet is shown`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked("not json"))

            viewModel.uiState.value.sheet shouldBe null
        }
    }

    @Test
    fun `When AiRoutePlannerClicked - Then ai route planner sheet is shown`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(AiRoutePlannerUiEvents.AiRoutePlannerClicked)

            viewModel.uiState.value.sheet shouldBe Sheet.AiRoutePlanner
        }
    }

    @Test
    fun `Given a hike request - When an AI assistant is clicked - Then it opens with the prompt for that assistant`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(AiRoutePlannerUiEvents.AiAssistantClicked(AiAssistant.GEMINI, " 10 km loop in the Pilis ", isAppInstalled = true))

                awaitItem() shouldBe MainUiEffects.OpenAiAssistant(
                    AiAssistant.GEMINI,
                    AiRoutePrompt.build(AiAssistant.GEMINI, "10 km loop in the Pilis"),
                )
                ensureAllEventsConsumed()
            }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.AiRoutePlannerAssistantOpened(AiAssistant.GEMINI, isWeb = false)
        }
    }

    @Test
    fun `Given an assistant without its app - When it is clicked - Then the web fallback is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(
                AiRoutePlannerUiEvents.AiAssistantClicked(AiAssistant.CHATGPT, "10 km loop", isAppInstalled = false),
            )
            advanceUntilIdle()

            analyticsService.loggedEvents shouldContain AnalyticsEvent.AiRoutePlannerAssistantOpened(
                AiAssistant.CHATGPT,
                isWeb = true,
            )
            AnalyticsEvent.AiRoutePlannerAssistantOpened(AiAssistant.CHATGPT, isWeb = true).name shouldBe
                "ai_route_planner_opened_chatgpt_web"
        }
    }

    @Test
    fun `Given a hike request - When copy prompt is clicked - Then the prompt for other assistants is copied`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(AiRoutePlannerUiEvents.CopyPromptClicked("10 km loop in the Pilis"))

                awaitItem() shouldBe MainUiEffects.CopyAiRoutePrompt(
                    AiRoutePrompt.buildForOtherAssistant("10 km loop in the Pilis"),
                )
                ensureAllEventsConsumed()
            }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.AiRoutePlannerPromptCopied
        }
    }

    @Test
    fun `Given a blank hike request - When an AI assistant is clicked - Then nothing opens`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(AiRoutePlannerUiEvents.AiAssistantClicked(AiAssistant.CHATGPT, "  ", isAppInstalled = true))
                advanceUntilIdle()

                expectNoEvents()
            }
        }
    }

    @Test
    fun `When MapLabelScaleChanged - Then uiState has the preview factor and nothing is saved`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.MapLabelScaleChanged(factor = 1.4f))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.labelScale shouldBe MapLabelScale(followSystem = false, factor = 1.4f)
            verifySuspend(VerifyMode.not) { settingsRepository.setMapLabelScale(any()) }
        }
    }

    @Test
    fun `When MapLabelScaleCommitted - Then fixed scale is saved and logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.MapLabelScaleCommitted(factor = 1.5f))
            advanceUntilIdle()

            val expected = MapLabelScale(followSystem = false, factor = 1.5f)
            viewModel.uiState.value.mapUiState.labelScale shouldBe expected
            verifySuspend { settingsRepository.setMapLabelScale(expected) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.MapLabelScaleSelected(percent = 150))
        }
    }

    @Test
    fun `Given stored map tile scale - When view model created - Then uiState has the stored tile scale`() {
        runTest {
            every { settingsRepository.settings } returns flowOf(
                UserPreferences.DEFAULTS.copy(mapTileScale = MapTileScale.LARGE),
            )

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.tileScale shouldBe MapTileScale.LARGE
        }
    }

    @Test
    fun `When MapTileScaleSelected - Then tile scale is saved and logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.MapTileScaleSelected(MapTileScale.LARGE))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.tileScale shouldBe MapTileScale.LARGE
            verifySuspend { settingsRepository.setMapTileScale(MapTileScale.LARGE) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.MapTileScaleSelected(MapTileScale.LARGE))
        }
    }

    @Test
    fun `When HikingLineWidthChanged - Then uiState has the rounded preview width and nothing is saved`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.HikingLineWidthChanged(factor = 1.4f))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.hikingLayerSettings.lineWidthFactor shouldBe 1.5f
            verifySuspend(VerifyMode.not) { settingsRepository.setHikingLayerSettings(any()) }
        }
    }

    @Test
    fun `When HikingSignScaleCommitted - Then sign scale is saved and logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.HikingSignScaleCommitted(factor = 1.25f))
            advanceUntilIdle()

            val expected = HikingLayerSettings.DEFAULT.copy(signScaleFactor = 1.25f)
            viewModel.uiState.value.mapUiState.hikingLayerSettings shouldBe expected
            verifySuspend { settingsRepository.setHikingLayerSettings(expected) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.HikingSignSizeSelected(125))
        }
    }

    @Test
    fun `When HikingColorByJelChanged - Then colouring is saved and logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.HikingColorByJelChanged(enabled = true))
            advanceUntilIdle()

            val expected = HikingLayerSettings.DEFAULT.copy(colorByJel = true)
            viewModel.uiState.value.mapUiState.hikingLayerSettings shouldBe expected
            verifySuspend { settingsRepository.setHikingLayerSettings(expected) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.HikingColorByJelChanged(enabled = true))
        }
    }

    @Test
    fun `When HikingMtbRoutesChanged - Then visibility is saved and logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MapScaleUiEvents.HikingMtbRoutesChanged(visible = false))
            advanceUntilIdle()

            val expected = HikingLayerSettings.DEFAULT.copy(showMtbRoutes = false)
            viewModel.uiState.value.mapUiState.hikingLayerSettings shouldBe expected
            verifySuspend { settingsRepository.setHikingLayerSettings(expected) }
            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.HikingMtbRoutesChanged(visible = false))
        }
    }

    @Test
    fun `When BaseLayerSelected - Then base layer is saved`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(LayersUiEvents.BaseLayerSelected(BaseLayer.SATELLITE))
            advanceUntilIdle()

            verifySuspend { settingsRepository.setBaseLayer(BaseLayer.SATELLITE) }
        }
    }

    @Test
    fun `Given an empty GPX collection - When GpxLayerSelected without a GPX - Then sheet is hidden and mainUiEffect is ShowGpxFilePicker`() {
        runTest {
            everySuspend { gpxRepository.getRecentGpxFiles(any()) } returns emptyList()
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxLayerSelected)

                awaitItem() shouldBe MainUiEffects.ShowGpxFilePicker
                ensureAllEventsConsumed()
            }
            viewModel.uiState.value.sheet shouldBe null
        }
    }

    @Test
    fun `Given recent GPX files - When GpxLayerSelected without a GPX - Then the GPX layer menu shows the recent files`() {
        runTest {
            val recentFiles = listOf(gpxFileItem("a.gpx"), gpxFileItem("b.gpx"), gpxFileItem("c.gpx"))
            everySuspend { gpxRepository.getRecentGpxFiles(3) } returns recentFiles
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxLayerSelected)
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                gpxLayerMenuFiles shouldBe recentFiles
                isGpxLayerMenuVisible shouldBe true
            }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.GpxLayerMenuOpened
            viewModel.mainUiEffects.test { expectNoEvents() }
        }
    }

    @Test
    fun `Given the GPX layer menu - When GpxLayerMenuDismissed - Then the menu is hidden and Layers stays open`() {
        runTest {
            everySuspend { gpxRepository.getRecentGpxFiles(any()) } returns listOf(gpxFileItem("a.gpx"))
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            viewModel.onEvent(GpxUiEvents.GpxLayerSelected)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxLayerMenuDismissed)

            with(viewModel.uiState.value) {
                isGpxLayerMenuVisible shouldBe false
                sheet shouldBe Sheet.Layers
            }
        }
    }

    @Test
    fun `Given the GPX layer menu - When GpxLayerMenuFileClicked - Then the file is loaded and the menu is hidden`() {
        runTest {
            val file = gpxFileItem("a.gpx")
            everySuspend { gpxRepository.getRecentGpxFiles(any()) } returns listOf(file)
            everySuspend { gpxRepository.readGpxFile(file.fileUri) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            viewModel.onEvent(GpxUiEvents.GpxLayerSelected)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxLayerMenuFileClicked(file.fileUri))
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                mapUiState.gpxDetails shouldBe TEST_GPX_DETAILS
                sheet shouldBe Sheet.Gpx(TEST_GPX_DETAILS)
                isGpxLayerMenuVisible shouldBe false
            }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.GpxLayerMenuFileSelected
        }
    }

    @Test
    fun `Given the GPX layer menu - When GpxLayerMenuImportClicked - Then the sheet is hidden and the file picker opens`() {
        runTest {
            everySuspend { gpxRepository.getRecentGpxFiles(any()) } returns listOf(gpxFileItem("a.gpx"))
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            viewModel.onEvent(GpxUiEvents.GpxLayerSelected)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxLayerMenuImportClicked)

                awaitItem() shouldBe MainUiEffects.ShowGpxFilePicker
            }
            with(viewModel.uiState.value) {
                sheet shouldBe null
                isGpxLayerMenuVisible shouldBe false
            }
        }
    }

    @Test
    fun `Given the GPX layer menu - When GpxLayerMenuShowAllClicked - Then the sheet is hidden and the GPX Collection opens`() {
        runTest {
            everySuspend { gpxRepository.getRecentGpxFiles(any()) } returns listOf(gpxFileItem("a.gpx"))
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            viewModel.onEvent(GpxUiEvents.GpxLayerSelected)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxLayerMenuShowAllClicked)

                awaitItem() shouldBe MainUiEffects.NavigateToGpxCollection
            }
            with(viewModel.uiState.value) {
                sheet shouldBe null
                isGpxLayerMenuVisible shouldBe false
            }
        }
    }

    @Test
    fun `Given a loaded GPX in Layers - When GpxLayerRemoveClicked - Then the GPX is closed and Layers stays open`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()
            viewModel.onEvent(LayersUiEvents.LayersClicked)

            viewModel.onEvent(GpxUiEvents.GpxLayerRemoveClicked)
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                mapUiState.gpxDetails shouldBe null
                mapUiState.gpxLayerVisible shouldBe false
                sheet shouldBe Sheet.Layers
            }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.GpxLayerRemoved
            analyticsService.loggedEvents shouldNotContain AnalyticsEvent.GpxClosed
        }
    }

    @Test
    fun `Given Layers is reopened before the recent GPX files load - When they load - Then the menu stays closed`() {
        runTest {
            everySuspend { gpxRepository.getRecentGpxFiles(any()) } returns listOf(gpxFileItem("a.gpx"))
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxLayerSelected)
            viewModel.onEvent(MainUiEvents.SheetDismissed)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                sheet shouldBe Sheet.Layers
                isGpxLayerMenuVisible shouldBe false
            }
        }
    }

    @Test
    fun `Given Layers is closed before the recent GPX files load - When they load - Then neither the menu nor the picker opens`() {
        runTest {
            everySuspend { gpxRepository.getRecentGpxFiles(any()) } returns emptyList()
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(LayersUiEvents.LayersClicked)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxLayerSelected)
                viewModel.onEvent(MainUiEvents.SheetDismissed)
                advanceUntilIdle()

                expectNoEvents()
            }
            viewModel.uiState.value.isGpxLayerMenuVisible shouldBe false
        }
    }

    @Test
    fun `When GpxFileSelected - Then uiState has updated loading state and GPX details`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem()) {
                    isGpxLoading shouldBe false
                    mapUiState.gpxDetails shouldBe null
                }

                viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))

                with(awaitItem()) {
                    isGpxLoading shouldBe true
                    mapUiState.gpxDetails shouldBe null
                }

                with(awaitItem()) {
                    isGpxLoading shouldBe false
                    mapUiState.gpxDetails shouldBe TEST_GPX_DETAILS
                    mapUiState.gpxLayerVisible shouldBe true
                }
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            }
        }
    }

    @Test
    fun `Given app running - When GPX file is opened from another app - Then the GPX is imported from files`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.GpxFile(TEST_INCOMING_GPX_URI))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.gpxDetails shouldBe TEST_GPX_DETAILS
            viewModel.uiState.value.sheet shouldBe Sheet.Gpx(TEST_GPX_DETAILS)
            incomingLinkStore.pendingLink.value shouldBe null
            verifySuspend { gpxRepository.readGpxFile(TEST_INCOMING_GPX_URI) }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.GpxImported(GpxSource.FILES)
        }
    }

    @Test
    fun `Given following my location - When an unreadable file is opened from another app - Then following continues`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } throws UnreadableGpxFileException(IllegalStateException())
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.GpxFile(TEST_INCOMING_GPX_URI))
            advanceUntilIdle()

            viewModel.uiState.value.myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
            viewModel.uiState.value.alert.shouldNotBeNull()
        }
    }

    @Test
    fun `Given app launched from a GPX file - When view model init - Then the GPX is imported`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            incomingLinkStore.push(IncomingLink.GpxFile(TEST_INCOMING_GPX_URI))

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.gpxDetails shouldBe TEST_GPX_DETAILS
            incomingLinkStore.pendingLink.value shouldBe null
        }
    }

    @Test
    fun `Given imported GPX and known location - When GpxWaypointClicked - Then distanceInfoWindow is set`() {
        runTest {
            val waypoint = GpxWaypoint(TEST_GPX_WAY_CLOSED[2], WaypointType.INTERMEDIATE)
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS.copy(waypoints = listOf(waypoint))
            val service = locationMonitoringService(lastKnownLocation = TEST_GPX_WAY_CLOSED.first())
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxWaypointClicked(waypoint))
            advanceUntilIdle()

            val info = viewModel.uiState.value.mapUiState.distanceInfoWindows.singleOrNull()
            info.shouldNotBeNull()
            info.location shouldBe waypoint.location

            viewModel.onEvent(GpxUiEvents.DistanceInfoWindowDismissed)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.distanceInfoWindows shouldBe emptyList()
        }
    }

    @Test
    fun `Given imported GPX - When GpxDistancesVisibilityToggled - Then distance windows toggle off and on`() {
        runTest {
            val track = TEST_GPX_WAY_CLOSED.dropLast(1)
            val waypoints = listOf(
                GpxWaypoint(track[0], WaypointType.START),
                GpxWaypoint(track[1], WaypointType.INTERMEDIATE),
                GpxWaypoint(track[2], WaypointType.END),
            )
            val gpxDetails = TEST_GPX_DETAILS.copy(locations = track, waypoints = waypoints)
            everySuspend { gpxRepository.readGpxFile(any()) } returns gpxDetails
            val service = locationMonitoringService(lastKnownLocation = TEST_GPX_WAY_CLOSED.first())
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                allDistancesVisible shouldBe true
                distanceInfoWindows.map { it.location } shouldBe waypoints.map { it.location }
            }

            viewModel.onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                allDistancesVisible shouldBe false
                distanceInfoWindows shouldBe emptyList()
            }

            viewModel.onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                allDistancesVisible shouldBe true
                distanceInfoWindows.map { it.location } shouldBe waypoints.map { it.location }
            }
        }
    }

    @Test
    fun `Given imported GPX - When GpxDirectionReversed - Then map and sheet show the reversed route`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = false)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxDirectionReversed)
            advanceUntilIdle()

            val actual = viewModel.uiState.value
            actual.mapUiState.gpxDetails?.locations shouldBe TEST_GPX_DETAILS.locations.reversed()
            actual.sheet shouldBe Sheet.Gpx(actual.mapUiState.gpxDetails!!)
            analyticsService.loggedEvents.last() shouldBe AnalyticsEvent.GpxDirectionReversed
        }
    }

    @Test
    fun `Given imported GPX - When GpxDirectionReversed twice - Then the original route returns`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = false)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxDirectionReversed)
            viewModel.onEvent(GpxUiEvents.GpxDirectionReversed)

            viewModel.uiState.value.mapUiState.gpxDetails?.locations shouldBe TEST_GPX_DETAILS.locations
        }
    }

    @Test
    fun `Given waypoints only GPX - When GpxDirectionReversed - Then GPX is unchanged`() {
        runTest {
            val gpxDetails = TEST_GPX_DETAILS.copy(locations = emptyList())
            everySuspend { gpxRepository.readGpxFile(any()) } returns gpxDetails
            val viewModel = createViewModel(grantedPermission = false)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxDirectionReversed)

            viewModel.uiState.value.mapUiState.gpxDetails shouldBe gpxDetails
            analyticsService.loggedEvents.contains(AnalyticsEvent.GpxDirectionReversed) shouldBe false
        }
    }

    @Test
    fun `Given GPX distances setting is off - When GPX is imported - Then distance windows are hidden`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(gpxDistancesVisible = false))
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val service = locationMonitoringService(lastKnownLocation = TEST_GPX_WAY_CLOSED.first())
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                allDistancesVisible shouldBe false
                distanceInfoWindows shouldBe emptyList()
            }
        }
    }

    @Test
    fun `Given GPX slope colors setting is off - When GPX is imported - Then slope colors are hidden`() {
        runTest {
            every { settingsRepository.settings } returns
                flowOf(UserPreferences.DEFAULTS.copy(gpxSlopeColorsVisible = false))
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.gpxSlopeColorsVisible shouldBe false
        }
    }

    @Test
    fun `Given imported GPX - When GpxSlopeColorsToggled - Then slope colors toggle off and on`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.gpxSlopeColorsVisible shouldBe true

            viewModel.onEvent(GpxUiEvents.GpxSlopeColorsToggled)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.gpxSlopeColorsVisible shouldBe false

            viewModel.onEvent(GpxUiEvents.GpxSlopeColorsToggled)
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.gpxSlopeColorsVisible shouldBe true
            analyticsService.loggedEvents.count { it == AnalyticsEvent.GpxSlopeColorsToggled } shouldBe 2
        }
    }

    @Test
    fun `Given GPX with distances visible - When another GPX is imported - Then windows belong to the new GPX`() {
        runTest {
            val track = TEST_GPX_WAY_CLOSED.dropLast(1)
            val firstGpx = TEST_GPX_DETAILS.copy(
                locations = track,
                waypoints = listOf(
                    GpxWaypoint(track[0], WaypointType.START),
                    GpxWaypoint(track[2], WaypointType.END),
                ),
            )
            val reversedTrack = track.reversed()
            val secondGpx = TEST_GPX_DETAILS.copy(
                locations = reversedTrack,
                waypoints = listOf(
                    GpxWaypoint(reversedTrack[0], WaypointType.START),
                    GpxWaypoint(reversedTrack[1], WaypointType.INTERMEDIATE),
                    GpxWaypoint(reversedTrack[2], WaypointType.END),
                ),
            )
            val service = locationMonitoringService(lastKnownLocation = null)
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()
            everySuspend { gpxRepository.readGpxFile(any()) } returns firstGpx
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("first"))
            advanceUntilIdle()

            everySuspend { gpxRepository.readGpxFile(any()) } returns secondGpx
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("second"))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.distanceInfoWindows.map { it.location } shouldBe
                secondGpx.waypoints.map { it.location }
        }
    }

    @Test
    fun `Given distances visible - When a hidden passed waypoint is clicked - Then its window is shown`() {
        runTest {
            val track = TEST_GPX_WAY_CLOSED.dropLast(1)
            val waypoints = listOf(
                GpxWaypoint(track[0], WaypointType.START),
                GpxWaypoint(track[1], WaypointType.INTERMEDIATE),
                GpxWaypoint(track[2], WaypointType.END),
            )
            everySuspend { gpxRepository.readGpxFile(any()) } returns
                TEST_GPX_DETAILS.copy(locations = track, waypoints = waypoints)
            val service = locationMonitoringService(lastKnownLocation = track[2])
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()
            viewModel.uiState.value.mapUiState.distanceInfoWindows shouldBe emptyList()

            viewModel.onEvent(GpxUiEvents.GpxWaypointClicked(waypoints[1]))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.distanceInfoWindows.map { it.location } shouldBe listOf(track[1])
        }
    }

    @Test
    fun `Given selected waypoint - When GpxDistancesVisibilityToggled on and off - Then windows are fully cleared`() {
        runTest {
            val track = TEST_GPX_WAY_CLOSED.dropLast(1)
            val waypoints = listOf(
                GpxWaypoint(track[0], WaypointType.START),
                GpxWaypoint(track[1], WaypointType.INTERMEDIATE),
                GpxWaypoint(track[2], WaypointType.END),
            )
            val gpxDetails = TEST_GPX_DETAILS.copy(locations = track, waypoints = waypoints)
            everySuspend { gpxRepository.readGpxFile(any()) } returns gpxDetails
            val service = locationMonitoringService(lastKnownLocation = TEST_GPX_WAY_CLOSED.first())
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxWaypointClicked(waypoints[1]))
            advanceUntilIdle()
            viewModel.uiState.value.mapUiState.distanceInfoWindows.map { it.location } shouldBe
                listOf(waypoints[1].location)

            viewModel.onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                allDistancesVisible shouldBe true
                distanceInfoWindows.map { it.location } shouldBe waypoints.map { it.location }
            }

            viewModel.onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                allDistancesVisible shouldBe false
                distanceInfoWindows shouldBe emptyList()
            }
        }
    }

    @Test
    fun `Given all distances visible - When DistanceInfoWindowDismissed - Then windows cleared and toggle off`() {
        runTest {
            val waypoints = listOf(
                GpxWaypoint(TEST_GPX_WAY_CLOSED.first(), WaypointType.START),
                GpxWaypoint(TEST_GPX_WAY_CLOSED.last(), WaypointType.END),
            )
            val gpxDetails = TEST_GPX_DETAILS.copy(waypoints = waypoints)
            everySuspend { gpxRepository.readGpxFile(any()) } returns gpxDetails
            val service = locationMonitoringService(lastKnownLocation = TEST_GPX_WAY_CLOSED.first())
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()
            viewModel.uiState.value.mapUiState.distanceInfoWindows.shouldNotBeEmpty()

            viewModel.onEvent(GpxUiEvents.DistanceInfoWindowDismissed)
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                allDistancesVisible shouldBe false
                distanceInfoWindows shouldBe emptyList()
            }
        }
    }

    @Test
    fun `When GpxLayerSelected and GPX already imported - Then uiState toggles GPX layer visibility`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().mapUiState.gpxLayerVisible shouldBe false

                viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))

                awaitItem().mapUiState.gpxLayerVisible shouldBe false
                awaitItem().mapUiState.gpxLayerVisible shouldBe true
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default

                viewModel.onEvent(GpxUiEvents.GpxLayerSelected)

                awaitItem().mapUiState.gpxLayerVisible shouldBe false

                viewModel.onEvent(GpxUiEvents.GpxLayerSelected)

                awaitItem().mapUiState.gpxLayerVisible shouldBe true
            }
        }
    }

    @Test
    fun `When GpxFileSelected - Then mapUiEffect is UpdateCamera`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))

                skipItems(1)

                val bounds = TEST_GPX_DETAILS.locations + TEST_GPX_DETAILS.waypoints.map { it.location }
                val transition = OverviewCameraAnimation.transition(MapConstants.HUNGARY_CAMERA_POSITION, bounds)
                val duration = (transition as OverviewCameraTransition.Animate).duration
                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Bounds(bounds),
                    contentPadding = ContentPadding.MAP_GPX,
                    durationMs = duration.inWholeMilliseconds,
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given the Round-trip Wizard - When the closing planner reports its route - Then the map ignores it`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoundTripWizardClicked)
            advanceUntilIdle()

            viewModel.onEvent(
                MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints(), mode = RoutePlannerMode.PLANNER),
            )

            viewModel.uiState.value.mapUiState.routePlan shouldBe null
        }
    }

    @Test
    fun `Given the map - When RoundTripWizardClicked - Then the route planner opens in round-trip wizard mode`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.RoundTripWizardClicked)
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe Sheet.RoutePlanner(mode = RoutePlannerMode.ROUND_TRIP_WIZARD)
        }
    }

    @Test
    fun `When RoutePlanUpdated - Then the route is drawn and the camera frames it`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints()))

                skipItems(1)
                viewModel.uiState.value.mapUiState.routePlan shouldBe TEST_ROUTE_PLAN
                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Bounds(TEST_ROUTE_PLAN.locations + TEST_ROUTE_PLAN.waypoints),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given a drawn route - When the sheet is dismissed - Then the route is removed from the map`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints()))

            viewModel.onEvent(MainUiEvents.SheetDismissed)

            val mapUiState = viewModel.uiState.value.mapUiState
            mapUiState.routePlan shouldBe null
            mapUiState.routePlanMarkers.shouldBeEmpty()
        }
    }

    @Test
    fun `Given changed stops - When their plan arrives - Then the plan is pending until then`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.onEvent(
                MainUiEvents.RoutePlanUpdated(
                    routePlan = null,
                    markers = TEST_ROUTE_PLAN.toGpxWaypoints(),
                    isAwaitingRoutePlan = true,
                ),
            )
            val isPendingWhileAwaiting = viewModel.uiState.value.mapUiState.isRoutePlanPending
            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints()))

            isPendingWhileAwaiting shouldBe true
            viewModel.uiState.value.mapUiState.isRoutePlanPending shouldBe false
        }
    }

    @Test
    fun `Given a replanning Route Planner - When the sheet is dismissed - Then the map is no longer loading`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(
                MainUiEvents.RoutePlanUpdated(
                    routePlan = TEST_ROUTE_PLAN,
                    markers = TEST_ROUTE_PLAN.toGpxWaypoints(),
                    isRoutePlanLoading = true,
                ),
            )

            viewModel.onEvent(MainUiEvents.SheetDismissed)

            viewModel.uiState.value.mapUiState.isRoutePlanLoading shouldBe false
        }
    }

    @Test
    fun `Given a closed Route Planner - When a late RoutePlanUpdated arrives - Then no markers are drawn`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.SheetDismissed)

            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints()))

            val mapUiState = viewModel.uiState.value.mapUiState
            mapUiState.routePlan shouldBe null
            mapUiState.routePlanMarkers.shouldBeEmpty()
        }
    }

    @Test
    fun `Given open Route Planner - When RoutePlannerSelectedStopChanged - Then the map highlights the stop`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(TEST_LONG_TAP_LOCATION))

            viewModel.uiState.value.mapUiState.selectedRoutePlanStop shouldBe TEST_LONG_TAP_LOCATION
        }
    }

    @Test
    fun `Given a planned route - When a stop is selected - Then its nearest snapped marker is highlighted`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            val markers = TEST_ROUTE_PLAN.toGpxWaypoints()
            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, markers))
            val stop = markers.last().location.let { Location(it.latitude + 0.0001, it.longitude + 0.0001) }

            viewModel.onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(stop))

            viewModel.uiState.value.mapUiState.selectedRoutePlanMarker shouldBe markers.last()
        }
    }

    @Test
    fun `Given a highlighted stop - When the sheet is dismissed - Then the highlight is cleared`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(TEST_LONG_TAP_LOCATION))

            viewModel.onEvent(MainUiEvents.SheetDismissed)
            viewModel.onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(TEST_LONG_TAP_LOCATION))

            viewModel.uiState.value.mapUiState.selectedRoutePlanStop shouldBe null
        }
    }

    @Test
    fun `Given a drawn route - When a saved plan is reopened as GPX - Then the route overlay is removed`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints()))

            viewModel.onEvent(GpxUiEvents.RoutePlanGpxSaved("uri"))
            advanceUntilIdle()

            val mapUiState = viewModel.uiState.value.mapUiState
            mapUiState.gpxDetails shouldBe TEST_GPX_DETAILS
            mapUiState.routePlan shouldBe null
            mapUiState.routePlanMarkers.shouldBeEmpty()
        }
    }

    @Test
    fun `Given a saved plan is reopened - When onEvent - Then no gpx import analytics event is logged`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.RoutePlanGpxSaved("uri"))
            advanceUntilIdle()

            analyticsService.loggedEvents.shouldBeEmpty()
        }
    }

    @Test
    fun `Given a drawn route - When only its waypoints change - Then the camera is not reframed`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints()))
                advanceUntilIdle()
                expectMostRecentItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Bounds(TEST_ROUTE_PLAN.locations + TEST_ROUTE_PLAN.waypoints),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                )

                viewModel.onEvent(
                    MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints().dropLast(1)),
                )
                advanceUntilIdle()

                viewModel.uiState.value.mapUiState.routePlanWaypoints shouldBe TEST_ROUTE_PLAN.toGpxWaypoints().dropLast(1)
                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given a single waypoint - When RoutePlanUpdated - Then only its marker is drawn`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()
            val marker = GpxWaypoint(TEST_ROUTE_PLAN.waypoints.first(), WaypointType.END)

            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(routePlan = null, markers = listOf(marker)))

            val mapUiState = viewModel.uiState.value.mapUiState
            mapUiState.routePlan shouldBe null
            mapUiState.routePlanMarkers shouldBe listOf(marker)
        }
    }

    @Test
    fun `Given a route plan is on its way - When stops change - Then the camera waits and frames only the plan`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()
            val (first, second) = TEST_ROUTE_PLAN.waypoints
            val stops = listOf(GpxWaypoint(first, WaypointType.START), GpxWaypoint(second, WaypointType.END))

            viewModel.mapUiEffects.test {
                expectMostRecentItem()

                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(null, stops.take(1), isAwaitingRoutePlan = false))
                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(null, stops, isAwaitingRoutePlan = true))
                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, stops, isAwaitingRoutePlan = false))
                advanceUntilIdle()

                awaitItem().shouldBeInstanceOf<MapUiEffects.UpdateCamera>()
                    .target shouldBe CameraTarget.Bounds(listOf(first), maxZoom = PLACE_DEFAULT_CAMERA_ZOOM)
                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    CameraTarget.Bounds(TEST_ROUTE_PLAN.locations + TEST_ROUTE_PLAN.waypoints),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                )
                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given a place - When the planner opens before my location loads - Then the camera only frames the plan`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()
            val placeStop = GpxWaypoint(TEST_LONG_TAP_LOCATION, WaypointType.END)

            viewModel.mapUiEffects.test {
                expectMostRecentItem()

                viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)
                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(null, listOf(placeStop), isAwaitingRoutePlan = false))
                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, listOf(placeStop)))
                advanceUntilIdle()

                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    CameraTarget.Bounds(TEST_ROUTE_PLAN.locations + TEST_ROUTE_PLAN.waypoints),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                )
                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given a route plan that could not be planned - When it stops waiting - Then the camera frames the stops`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()
            val (first, second) = TEST_ROUTE_PLAN.waypoints
            val stops = listOf(GpxWaypoint(first, WaypointType.START), GpxWaypoint(second, WaypointType.END))
            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(null, stops, isAwaitingRoutePlan = true))
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                expectMostRecentItem()

                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(null, stops, isAwaitingRoutePlan = false))
                advanceUntilIdle()

                awaitItem().shouldBeInstanceOf<MapUiEffects.UpdateCamera>()
                    .target shouldBe CameraTarget.Bounds(listOf(first, second), maxZoom = PLACE_DEFAULT_CAMERA_ZOOM)
            }
        }
    }

    @Test
    fun `Given drawn stops - When only their roles change - Then the camera is not moved again`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()
            val (first, second) = TEST_ROUTE_PLAN.waypoints
            viewModel.onEvent(
                MainUiEvents.RoutePlanUpdated(
                    routePlan = null,
                    markers = listOf(GpxWaypoint(first, WaypointType.INTERMEDIATE), GpxWaypoint(second, WaypointType.END)),
                ),
            )
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                expectMostRecentItem()

                viewModel.onEvent(
                    MainUiEvents.RoutePlanUpdated(
                        routePlan = null,
                        markers = listOf(GpxWaypoint(first, WaypointType.START), GpxWaypoint(second, WaypointType.END)),
                    ),
                )
                advanceUntilIdle()

                expectNoEvents()
            }
            viewModel.uiState.value.mapUiState.routePlanMarkers.first().type shouldBe WaypointType.START
        }
    }

    @Test
    fun `Given no route can be planned - When a single waypoint is drawn - Then the camera frames it`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()
            val marker = GpxWaypoint(TEST_ROUTE_PLAN.waypoints.first(), WaypointType.END)

            viewModel.mapUiEffects.test {
                viewModel.onEvent(MainUiEvents.RoutePlanUpdated(routePlan = null, markers = listOf(marker)))
                advanceUntilIdle()

                expectMostRecentItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Bounds(listOf(marker.location), maxZoom = MapConstants.PLACE_DEFAULT_CAMERA_ZOOM),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                )
            }
        }
    }

    @Test
    fun `When GpxFileSelected - Then uiState sheet is Gpx`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))

                awaitItem().sheet shouldBe null
                awaitItem().sheet shouldBe Sheet.Gpx(TEST_GPX_DETAILS)
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            }
        }
    }

    @Test
    fun `When GpxCloseClicked - Then gpx details is null and sheet is SearchBar`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem()

                viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))

                awaitItem()
                awaitItem()
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default

                viewModel.onEvent(GpxUiEvents.GpxCloseClicked)

                with(awaitItem()) {
                    mapUiState.gpxDetails shouldBe null
                    mapUiState.gpxLayerVisible shouldBe false
                    sheet shouldBe null
                }
            }
        }
    }

    @Test
    fun `Given loaded GPX - When GpxOfflineDownloadClicked - Then the track closes and the download sheet highlights its area`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxOfflineDownloadClicked)
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                mapUiState.gpxDetails shouldBe null
                val sheet = sheet.shouldBeInstanceOf<Sheet.OfflineDownload>()
                sheet.source shouldBe TEST_GPX_DETAILS.toOfflineDownloadSource()
                sheet.highlight.shouldNotBeNull().bounds.shouldNotBeEmpty()
            }
        }
    }

    @Test
    fun `Given an offline area of a GPX - When GpxOfflineAreaOpened - Then the download sheet highlights its area without the track`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxOfflineAreaOpened("uri"))
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                mapUiState.gpxDetails shouldBe null
                isGpxLoading shouldBe false
                val sheet = sheet.shouldBeInstanceOf<Sheet.OfflineDownload>()
                sheet.source shouldBe TEST_GPX_DETAILS.toOfflineDownloadSource()
                sheet.highlight.shouldNotBeNull().bounds.shouldNotBeEmpty()
            }
        }
    }

    @Test
    fun `Given the drawing - When its layout changes - Then the camera pads the drawing again`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(OfflineAreaUiEvents.OfflineAreaDrawClicked)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.mapUiEffects.test {
                viewModel.onEvent(OfflineAreaUiEvents.OfflineAreaDrawLayoutChanged)
                advanceUntilIdle()

                val effect = expectMostRecentItem().shouldBeInstanceOf<MapUiEffects.UpdateCamera>()
                effect.contentPadding shouldBe ContentPadding.MAP_OFFLINE_AREA_DRAW
            }
        }
    }

    @Test
    fun `Given GPX without a single point - When GpxOfflineDownloadClicked - Then the sheet opens without a highlight`() {
        runTest {
            val emptyGpx = TEST_GPX_DETAILS.copy(locations = emptyList(), waypoints = emptyList())
            everySuspend { gpxRepository.readGpxFile(any()) } returns emptyGpx
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxOfflineDownloadClicked)
            advanceUntilIdle()

            viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.OfflineDownload>().highlight shouldBe null
        }
    }

    @Test
    fun `Given the offline download sheet - When SheetDismissed - Then its highlight is gone with it`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxOfflineDownloadClicked)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SheetDismissed)
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe null
        }
    }

    @Test
    fun `Given loaded GPX - When GpxMapsNavigationClicked START - Then effect is OpenMapsNavigation to start`() {
        runTest {
            val startLocation = Location(47.0, 19.0, 300.0)
            val endLocation = Location(48.0, 20.0, 500.0)
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS.copy(
                waypoints = listOf(
                    GpxWaypoint(startLocation, WaypointType.START),
                    GpxWaypoint(endLocation, WaypointType.END),
                ),
            )
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.START))

                awaitItem() shouldBe MainUiEffects.OpenMapsNavigation(startLocation)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given loaded GPX - When GpxMapsNavigationClicked END - Then effect is OpenMapsNavigation to end`() {
        runTest {
            val startLocation = Location(47.0, 19.0, 300.0)
            val endLocation = Location(48.0, 20.0, 500.0)
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS.copy(
                waypoints = listOf(
                    GpxWaypoint(startLocation, WaypointType.START),
                    GpxWaypoint(endLocation, WaypointType.END),
                ),
            )
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.END))

                awaitItem() shouldBe MainUiEffects.OpenMapsNavigation(endLocation)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given round trip GPX - When GpxMapsNavigationClicked START - Then effect is OpenMapsNavigation to round trip`() {
        runTest {
            val roundTripLocation = Location(47.0, 19.0, 300.0)
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS.copy(
                waypoints = listOf(
                    GpxWaypoint(roundTripLocation, WaypointType.ROUND_TRIP),
                ),
            )
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.START))

                awaitItem() shouldBe MainUiEffects.OpenMapsNavigation(roundTripLocation)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given waypoint-only GPX - When GpxMapsNavigationClicked END - Then effect is OpenMapsNavigation to last waypoint`() {
        runTest {
            val firstLocation = Location(47.0, 19.0, 300.0)
            val lastLocation = Location(48.0, 20.0, 500.0)
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS.copy(
                locations = emptyList(),
                waypoints = listOf(
                    GpxWaypoint(firstLocation, WaypointType.INTERMEDIATE),
                    GpxWaypoint(lastLocation, WaypointType.INTERMEDIATE),
                ),
            )
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.END))

                awaitItem() shouldBe MainUiEffects.OpenMapsNavigation(lastLocation)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given GPX without waypoints - When GpxMapsNavigationClicked - Then no effect is emitted`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS.copy(
                locations = emptyList(),
                waypoints = emptyList(),
            )
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.START))
                advanceUntilIdle()

                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given no loaded GPX - When GpxMapsNavigationClicked - Then no effect is emitted`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.START))
                advanceUntilIdle()

                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given loaded GPX - When GpxShareClicked - Then effect is ShareGpxFile with the sandbox file`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxShareClicked)

                awaitItem() shouldBe MainUiEffects.ShareGpxFile(
                    fileUri = TEST_GPX_DETAILS.fileUri,
                    fileName = TEST_GPX_DETAILS.fileName,
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given no loaded GPX - When GpxShareClicked - Then no effect is emitted`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(GpxUiEvents.GpxShareClicked)
                advanceUntilIdle()

                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given GPX import error - When GpxImportErrorDismissed - Then import error is cleared`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } throws NonGpxFileException()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().alert shouldBe null

                viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))

                // Loading state
                awaitItem().alert shouldBe null

                with(awaitItem()) {
                    alert!!.title shouldBe SharedRes.strings.gpx_import_error_title
                    alert.message shouldBe SharedRes.strings.gpx_import_error_non_gpx_message
                }

                viewModel.onEvent(MainUiEvents.AlertDismissed)

                awaitItem().alert shouldBe null
            }
        }
    }

    @Test
    fun `Given granted permission - When init - Then isSearchBarVisible is true`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().isSearchBarVisible shouldBe true
            }
        }
    }

    @Test
    fun `Given Following - When my location becomes FollowingLiveCompass and back - Then SearchBar toggles`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().isSearchBarVisible shouldBe true

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                with(awaitItem()) {
                    myLocationState.myLocationStatus shouldBe MyLocationStatus.FollowingLiveCompass
                    isSearchBarVisible shouldBe false
                }

                viewModel.onEvent(MainUiEvents.MyLocationClicked)

                with(awaitItem()) {
                    myLocationState.myLocationStatus shouldBe MyLocationStatus.Following
                    isSearchBarVisible shouldBe true
                }
            }
        }
    }

    @Test
    fun `When GpxStartNavigationClicked - Then isSearchBarVisible is false`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().isSearchBarVisible shouldBe true

                viewModel.onEvent(GpxUiEvents.GpxStartNavigationClicked)

                awaitItem().isSearchBarVisible shouldBe false
            }
        }
    }

    @Test
    fun `When SearchDestinationSelected - Then PlaceDetails sheet is shown with the destination place`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(LayersUiEvents.LayersClicked)
                awaitItem().sheet shouldBe Sheet.Layers

                viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))

                val uiState = awaitItem()
                uiState.sheet shouldBe Sheet.PlaceDetails
                uiState.mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(TEST_DESTINATION.toPlace())
            }
        }
    }

    @Test
    fun `When SearchDestinationSelected - Then mapUiEffect is UpdateCamera to destination location`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)

                viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))

                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(TEST_DESTINATION.location, zoom = 16.0),
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given known id - When DestinationSelected - Then UpdateCamera to destination location and visit recorded`() {
        runTest {
            every { destinationRepository.requireDestination(TEST_DESTINATION.id) } returns TEST_DESTINATION
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)

                viewModel.onEvent(MainUiEvents.DestinationSelected(TEST_DESTINATION.id))

                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(TEST_DESTINATION.location, zoom = 16.0),
                )
                ensureAllEventsConsumed()
            }
            advanceUntilIdle()
            verifySuspend { placeHistoryRepository.recordVisit(TEST_DESTINATION.toPlace()) }
        }
    }

    @Test
    fun `Given place without bounding box - When SearchPlaceSelected - Then UpdateCamera centers on location`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)

                viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))

                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(TEST_PLACE.location, zoom = 16.0),
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given place with bounding box - When SearchPlaceSelected - Then UpdateCamera fits the bounding box`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                awaitItem() shouldBe MapUiEffects.ShowMyLocation(MyLocationStatus.Following, FLY_IN_DURATION_MS)

                viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE_WITH_BOUNDING_BOX))

                awaitItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Bounds(
                        locations = TEST_PLACE_WITH_BOUNDING_BOX.boundingBox!!.toLocations(),
                        maxZoom = 16.0,
                    ),
                    contentPadding = ContentPadding.MAP_PLACE_DETAILS,
                )
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given place from search - When SearchPlaceSelected - Then visit is recorded`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()

            verifySuspend { placeHistoryRepository.recordVisit(TEST_PLACE) }
        }
    }

    @Test
    fun `Given place without distance - When SearchRecentPlaceSelected - Then PlaceDetails shows distance from last location`() {
        runTest {
            val userLocation = Location(47.7181, 18.8948)
            val viewModel = createViewModel(
                grantedPermission = true,
                locationMonitoringService = locationMonitoringService(lastKnownLocation = userLocation),
            )
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchRecentPlaceSelected(TEST_PLACE))
            advanceUntilIdle()

            val placeDetails = viewModel.uiState.value.mapUiState.placeDetails
            placeDetails shouldBe PlaceDetails.PlaceLoaded(
                TEST_PLACE.copy(
                    distance = DistanceFormatter.formatDistance(
                        userLocation.distanceBetween(TEST_PLACE.location),
                    ),
                ),
            )
        }
    }

    @Test
    fun `Given swiped sheet is still the current one - When SheetSwipeDismissed - Then the sheet is hidden`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(MainUiEvents.SearchClicked)

                awaitItem().sheet shouldBe Sheet.Search

                viewModel.onEvent(MainUiEvents.SheetSwipeDismissed(Sheet.Search))

                awaitItem().sheet shouldBe null
            }
        }
    }

    @Test
    fun `Given sheet already replaced - When SheetSwipeDismissed of the previous sheet - Then it is ignored`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(MainUiEvents.SearchClicked)

                awaitItem().sheet shouldBe Sheet.Search

                viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))

                awaitItem().sheet shouldBe Sheet.PlaceDetails

                // The outgoing Search sheet collapses like a swipe, but it is no longer the current sheet.
                viewModel.onEvent(MainUiEvents.SheetSwipeDismissed(Sheet.Search))

                expectNoEvents()
                viewModel.uiState.value.sheet shouldBe Sheet.PlaceDetails
                viewModel.uiState.value.mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(TEST_PLACE)
            }
        }
    }

    @Test
    fun `Given place from search - When SearchPlaceSelected - Then Place Details sheet shows the loaded place`() {
        runTest {
            val place = TEST_PLACE.copy(placeCategory = PlaceCategory.PEAK, osmType = OsmType.NODE)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(MainUiEvents.SearchPlaceSelected(place))

                with(awaitItem()) {
                    sheet shouldBe Sheet.PlaceDetails
                    mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(place)
                }
            }
        }
    }

    @Test
    fun `Given recent place from search - When SearchRecentPlaceSelected - Then Place Details sheet is shown`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(MainUiEvents.SearchRecentPlaceSelected(TEST_PLACE))

                with(awaitItem()) {
                    sheet shouldBe Sheet.PlaceDetails
                    mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(TEST_PLACE)
                }
            }
        }
    }

    @Test
    fun `Given history place - When HistoryPlaceSelected - Then Place Details sheet is shown`() {
        runTest {
            val historyPlace = TEST_PLACE.copy(placeSource = PlaceSource.DESTINATIONS)
            everySuspend { placeHistoryRepository.getPlace(any(), any()) } returns historyPlace
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(MainUiEvents.HistoryPlaceSelected(OsmType.NODE, historyPlace.osmId))

                with(awaitItem()) {
                    sheet shouldBe Sheet.PlaceDetails
                    mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(historyPlace)
                }
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            }
        }
    }

    @Test
    fun `Given history place - When HistoryPlaceSelected - Then visit is re-recorded keeping its original source`() {
        runTest {
            val historyPlace = TEST_PLACE.copy(placeSource = PlaceSource.DESTINATIONS)
            everySuspend { placeHistoryRepository.getPlace(any(), any()) } returns historyPlace
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.HistoryPlaceSelected(OsmType.NODE, historyPlace.osmId))
            advanceUntilIdle()

            verifySuspend { placeHistoryRepository.recordVisit(historyPlace) }
        }
    }

    @Test
    fun `When GPX becomes visible - Then isSearchBarVisible is false - and true again when closed`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().isSearchBarVisible shouldBe true

                viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))

                awaitItem().isSearchBarVisible shouldBe true // Loading
                with(awaitItem()) {
                    mapUiState.gpxLayerVisible shouldBe true
                    isSearchBarVisible shouldBe false
                }
                awaitItem().myLocationState.myLocationStatus shouldBe MyLocationStatus.Default

                viewModel.onEvent(GpxUiEvents.GpxCloseClicked)

                with(awaitItem()) {
                    mapUiState.gpxLayerVisible shouldBe false
                    isSearchBarVisible shouldBe true
                }
            }
        }
    }

    @Test
    fun `Given following state - When my location clicked - Then live compass analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MyLocationClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.MyLocationFollowed(MyLocationMode.LIVE_COMPASS),
            )
        }
    }

    @Test
    fun `Given live compass state - When my location clicked - Then following analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MyLocationClicked)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MyLocationClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.MyLocationFollowed(MyLocationMode.LIVE_COMPASS),
                AnalyticsEvent.MyLocationFollowed(MyLocationMode.FOLLOWING),
            )
        }
    }

    @Test
    fun `Given base layer selection - When onEvent - Then layer analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(LayersUiEvents.BaseLayerSelected(BaseLayer.SATELLITE))

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.LayerSelected(Layer.SATELLITE))
        }
    }

    @Test
    fun `Given TuHu selection - When onEvent - Then TuHu layer analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(LayersUiEvents.BaseLayerSelected(BaseLayer.TUHU))

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.LayerSelected(Layer.TUHU))
        }
    }

    @Test
    fun `Given bike layer selection - When onEvent - Then bike layer analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(LayersUiEvents.BikeLayerSelected)

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.LayerSelected(Layer.BIKE))
        }
    }

    @Test
    fun `Given Freemap layer selection - When onEvent - Then Freemap layer analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(LayersUiEvents.FreemapLayerSelected)

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.LayerSelected(Layer.FREEMAP))
        }
    }

    @Test
    fun `Given place selection from search - When onEvent - Then place analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.SearchPlaceSelected,
                AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.SEARCH),
            )
        }
    }

    @Test
    fun `Given recent place selection from search - When onEvent - Then history place analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchRecentPlaceSelected(TEST_PLACE))

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.HistoryPlaceSelected,
                AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.HISTORY),
            )
        }
    }

    @Test
    fun `Given destination selection from search - When onEvent - Then destination analytics event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.DestinationSelected(TEST_DESTINATION.id),
                AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.DESTINATION),
            )
        }
    }

    @Test
    fun `Given place history match from search results - When onEvent - Then search place history event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchResultPlaceHistorySelected(TEST_PLACE))

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.SearchPlaceHistorySelected,
                AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.HISTORY),
            )
        }
    }

    @Test
    fun `Given destination match from search results - When onEvent - Then search destination event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchResultDestinationSelected(TEST_DESTINATION))

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.SearchDestinationSelected(TEST_DESTINATION.id),
                AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.DESTINATION),
            )
        }
    }

    @Test
    fun `Given successful GPX import - When onEvent - Then gpx imported analytics event is logged`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxImported(GpxSource.FILES))
            analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.GPX_DETAILS))
        }
    }

    @Test
    fun `Given GPX imported from the Layers sheet - When onEvent - Then gpx imported layers event is logged`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri", GpxSource.LAYERS))
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxImported(GpxSource.LAYERS))
        }
    }

    @Test
    fun `Given loaded GPX - When GpxShareClicked - Then gpx shared details analytics event is logged`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxShareClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.GpxImported(GpxSource.FILES),
                AnalyticsEvent.GpxShared(GpxShareSource.DETAILS),
            )
        }
    }

    @Test
    fun `Given saved GPX reopened - When onEvent - Then history gpx selected analytics event is logged`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileReopened("uri"))
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.HistoryGpxSelected)
        }
    }

    @Test
    fun `Given GPX details - When GpxStartNavigationClicked - Then gpx navigation started event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxStartNavigationClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxNavigationStarted)
        }
    }

    @Test
    fun `Given GPX details - When GpxMapsNavigationClicked - Then gpx maps navigation opened event is logged`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS.copy(
                waypoints = listOf(GpxWaypoint(Location(47.0, 19.0), WaypointType.START)),
            )
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxMapsNavigationClicked(GpxMapsNavigationType.START))
            advanceUntilIdle()

            analyticsService.loggedEvents.last() shouldBe AnalyticsEvent.GpxMapsNavigationOpened
        }
    }

    @Test
    fun `Given failing GPX import - When onEvent - Then gpx import failed event is logged`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } throws NonGpxFileException()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxImportFailed)
        }
    }

    @Test
    fun `Given GPX details - When GpxCloseClicked - Then gpx closed event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxCloseClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxClosed)
        }
    }

    @Test
    fun `Given GPX details - When GpxRouteVisibilityToggled - Then gpx route visibility toggled event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxRouteVisibilityToggled)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxRouteVisibilityToggled)
        }
    }

    @Test
    fun `Given GPX details - When GpxDistancesVisibilityToggled - Then gpx distances toggled event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxDistancesVisibilityToggled)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxDistancesToggled)
        }
    }

    @Test
    fun `Given GPX details - When GpxOverviewClicked - Then gpx overview clicked event is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxOverviewClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(AnalyticsEvent.GpxOverviewClicked)
        }
    }

    @Test
    fun `Given unfinished offline areas - When the launch settles - Then the banner offers them`() {
        runTest {
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS

            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()

            viewModel.uiState.value.unfinishedDownloads shouldBe UNFINISHED_BANNER
        }
    }

    @Test
    fun `Given unfinished downloads banner - When nothing is tapped - Then it hides by itself`() {
        runTest {
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.value.unfinishedDownloads shouldBe null
        }
    }

    @Test
    fun `Given unfinished downloads banner - When continue - Then the areas are shown paused and the banner hides`() {
        runTest {
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS
            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()

            viewModel.onEvent(OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked)
            runCurrent()

            unfinishedOfflineDownloads.shownPaused shouldBe listOf(UNFINISHED_BANNER.areaIds)
            viewModel.uiState.value.unfinishedDownloads shouldBe null
        }
    }

    @Test
    fun `Given one unfinished drawn area - When continue - Then its download sheet opens`() {
        runTest {
            unfinishedOfflineDownloads.unoffered = listOf(UNFINISHED_DRAWN_AREA)
            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()

            viewModel.onEvent(OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked)
            advanceUntilIdle()

            unfinishedOfflineDownloads.shownPaused shouldBe listOf(listOf(UNFINISHED_DRAWN_AREA.id))
            val sheet = viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.OfflineDownload>()
            sheet.source shouldBe OfflineDownloadSource.Manual(UNFINISHED_DRAWN_AREA.name, DRAWN_AREA_BOUNDS)
        }
    }

    @Test
    fun `Given one unfinished GPX area - When continue - Then its download sheet opens`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile("uri") } returns TEST_GPX_DETAILS
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS
            unfinishedOfflineDownloads.gpxFileUri = "uri"
            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()

            viewModel.onEvent(OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked)
            advanceUntilIdle()

            val sheet = viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.OfflineDownload>()
            sheet.source shouldBe TEST_GPX_DETAILS.toOfflineDownloadSource()
        }
    }

    @Test
    fun `Given an unfinished area whose GPX file is gone - When continue - Then Offline areas opens`() {
        runTest {
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS
            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked)

                awaitItem() shouldBe MainUiEffects.NavigateToOfflineAreas
            }
            viewModel.uiState.value.sheet shouldBe null
        }
    }

    @Test
    fun `Given several unfinished areas - When continue - Then all are shown paused and Offline areas opens`() {
        runTest {
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS + UNFINISHED_DRAWN_AREA
            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked)

                awaitItem() shouldBe MainUiEffects.NavigateToOfflineAreas
            }
            unfinishedOfflineDownloads.shownPaused shouldBe listOf(listOf("area-1", UNFINISHED_DRAWN_AREA.id))
            viewModel.uiState.value.sheet shouldBe null
        }
    }

    @Test
    fun `Given an open GPX - When continue with one drawn area - Then the GPX stays and Offline areas opens`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            unfinishedOfflineDownloads.unoffered = listOf(UNFINISHED_DRAWN_AREA)
            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()
            viewModel.onEvent(GpxUiEvents.GpxFileReopened("uri"))
            runCurrent()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked)

                awaitItem() shouldBe MainUiEffects.NavigateToOfflineAreas
            }
            viewModel.uiState.value.mapUiState.gpxDetails shouldBe TEST_GPX_DETAILS
        }
    }

    @Test
    fun `Given whats new shown - When it closes - Then the unfinished downloads banner follows`() {
        runTest {
            everySuspend { whatsNewRepository.shouldShowWhatsNew() } returns true
            every { whatsNewRepository.currentWhatsNew } returns WhatsNewContent.toCurrentWhatsNew()
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS
            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()
            viewModel.uiState.value.unfinishedDownloads shouldBe null

            viewModel.onEvent(MainUiEvents.SheetDismissed)
            runCurrent()

            viewModel.uiState.value.unfinishedDownloads shouldBe UNFINISHED_BANNER
        }
    }

    @Test
    fun `Given app launched from a location link - When the launch settles - Then no unfinished downloads banner`() {
        runTest {
            locationLinkResolver.result = LocationLinkResult.Coordinates(TEST_LONG_TAP_LOCATION)
            incomingLinkStore.push(IncomingLink.Text(TEST_GEO_LINK))
            unfinishedOfflineDownloads.unoffered = UNFINISHED_AREAS

            val viewModel = createViewModel(grantedPermission = true)
            advanceTimeBy(UNFINISHED_BANNER_DELAY)
            runCurrent()

            viewModel.uiState.value.unfinishedDownloads shouldBe null
        }
    }

    @Test
    fun `Given whats new to show - When init - Then whats new screen view is logged`() {
        runTest {
            everySuspend { whatsNewRepository.shouldShowWhatsNew() } returns true
            every { whatsNewRepository.currentWhatsNew } returns WhatsNewContent.toCurrentWhatsNew()

            createViewModel(grantedPermission = true)
            advanceUntilIdle()

            analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.WHATS_NEW))
        }
    }

    @Test
    fun `Given whats new to show - When init - Then whats new is shown but not marked seen`() {
        runTest {
            everySuspend { whatsNewRepository.shouldShowWhatsNew() } returns true
            every { whatsNewRepository.currentWhatsNew } returns WhatsNewContent.toCurrentWhatsNew()

            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe Sheet.WhatsNew(WhatsNewContent.toCurrentWhatsNew())
            verifySuspend(VerifyMode.not) { whatsNewRepository.markCurrentWhatsNewSeen() }
        }
    }

    @Test
    fun `Given whats new shown - When SheetDismissed - Then whats new is marked seen`() {
        runTest {
            everySuspend { whatsNewRepository.shouldShowWhatsNew() } returns true
            every { whatsNewRepository.currentWhatsNew } returns WhatsNewContent.toCurrentWhatsNew()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SheetDismissed)
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe null
            verifySuspend(VerifyMode.exactly(1)) { whatsNewRepository.markCurrentWhatsNewSeen() }
        }
    }

    @Test
    fun `Given whats new shown - When SheetSwipeDismissed - Then whats new is marked seen`() {
        runTest {
            everySuspend { whatsNewRepository.shouldShowWhatsNew() } returns true
            every { whatsNewRepository.currentWhatsNew } returns WhatsNewContent.toCurrentWhatsNew()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SheetSwipeDismissed(Sheet.WhatsNew(WhatsNewContent.toCurrentWhatsNew())))
            advanceUntilIdle()

            verifySuspend(VerifyMode.exactly(1)) { whatsNewRepository.markCurrentWhatsNewSeen() }
        }
    }

    @Test
    fun `Given whats new shown - When another sheet opens - Then whats new is marked seen`() {
        runTest {
            everySuspend { whatsNewRepository.shouldShowWhatsNew() } returns true
            every { whatsNewRepository.currentWhatsNew } returns WhatsNewContent.toCurrentWhatsNew()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchClicked)
            advanceUntilIdle()

            verifySuspend(VerifyMode.exactly(1)) { whatsNewRepository.markCurrentWhatsNewSeen() }
        }
    }

    @Test
    fun `Given search sheet opened - When onEvent - Then search screen view is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchClicked)
            advanceUntilIdle()

            analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.SEARCH))
        }
    }

    @Test
    fun `Given discover sheet opened - When onEvent - Then discover screen view is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.DiscoverClicked)
            advanceUntilIdle()

            analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.DISCOVER))
        }
    }

    @Test
    fun `Given layers sheet opened - When onEvent - Then layers screen view is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(LayersUiEvents.LayersClicked)
            advanceUntilIdle()

            analyticsService.screenViews shouldBe listOf(AnalyticsEvent.ScreenView(Screen.LAYERS))
        }
    }

    @Test
    fun `Given search sheet dismissed and reopened - When onEvent - Then two search screen views are logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchClicked)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SheetDismissed)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchClicked)
            advanceUntilIdle()

            analyticsService.screenViews shouldBe listOf(
                AnalyticsEvent.ScreenView(Screen.SEARCH),
                AnalyticsEvent.ScreenView(Screen.SEARCH),
            )
        }
    }

    @Test
    fun `When MapCameraChanged - Then the camera is kept in the map camera store`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            val cameraPosition = MapConstants.HUNGARY_CAMERA_POSITION.copy(
                location = TEST_LONG_TAP_LOCATION,
                zoom = 12.0,
            )

            viewModel.onEvent(MainUiEvents.MapCameraChanged(cameraPosition))

            mapCameraStore.cameraPosition shouldBe cameraPosition
        }
    }

    @Test
    fun `When MapLongClicked - Then uiState has loading PlaceDetails - then the reverse geocoded place`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                awaitItem().sheet shouldBe null

                viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))

                with(awaitItem()) {
                    sheet shouldBe Sheet.PlaceDetails
                    mapUiState.placeDetails shouldBe PlaceDetails.Loading(TEST_LONG_TAP_LOCATION)
                }

                advanceUntilIdle()

                awaitItem().mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(
                    Place(
                        osmId = "2",
                        location = TEST_LONG_TAP_LOCATION,
                        name = "Dobogókő",
                        placeSource = PlaceSource.LONG_TAP_ON_MAP,
                        address = "Pilisszentkereszt, Pest, Hungary",
                        placeCategory = PlaceCategory.PEAK,
                        osmType = OsmType.NODE,
                    ),
                )
            }
        }
    }

    @Test
    fun `When MapPoiClicked - Then PlaceDetails shows the POI from the tile data`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapPoiClicked(TEST_MAP_POI))
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                sheet shouldBe Sheet.PlaceDetails
                mapUiState.placeDetails shouldBe PlaceDetails.PlaceLoaded(TEST_MAP_POI.toPlace())
            }
        }
    }

    @Test
    fun `When MapPoiClicked - Then visit is recorded and the opening is logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapPoiClicked(TEST_MAP_POI))
            advanceUntilIdle()

            verifySuspend { placeHistoryRepository.recordVisit(TEST_MAP_POI.toPlace()) }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.MAP_POI)
        }
    }

    @Test
    fun `Given route planner is open - When MapPoiClicked - Then the planner stays open`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapPoiClicked(TEST_MAP_POI))
            advanceUntilIdle()

            viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
        }
    }

    @Test
    fun `Given last known location - When MapLongClicked - Then PlaceDetails has the straight line distance`() {
        runTest {
            val userLocation = Location(TEST_LONG_TAP_LOCATION.latitude - 0.1, TEST_LONG_TAP_LOCATION.longitude)
            val viewModel = createViewModel(
                grantedPermission = true,
                locationMonitoringService = locationMonitoringService(lastKnownLocation = userLocation),
            )
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.uiState.test {
                val placeDetails = awaitItem().mapUiState.placeDetails

                placeDetails.shouldBeInstanceOf<PlaceDetails.PlaceLoaded>().place.distance shouldBe "11.1 km"
            }
        }
    }

    @Test
    fun `Given streamed location - When MapLongClicked - Then the first loading PlaceDetails has the distance`() {
        runTest {
            val userLocation = Location(TEST_LONG_TAP_LOCATION.latitude - 0.1, TEST_LONG_TAP_LOCATION.longitude)
            val updates = MutableSharedFlow<Location>(replay = 1)
            val viewModel = createViewModel(
                grantedPermission = true,
                locationMonitoringService = locationMonitoringService(lastKnownLocation = null, updates = updates),
            )
            advanceUntilIdle()
            updates.emit(userLocation)
            advanceUntilIdle()

            viewModel.uiState.test {
                skipItems(1)

                viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))

                awaitItem().mapUiState.placeDetails shouldBe PlaceDetails.Loading(
                    location = TEST_LONG_TAP_LOCATION,
                    distance = "11.1 km",
                )
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `Given fresher last known location - When MapLongClicked - Then PlaceDetails has its distance`() {
        runTest {
            val streamedLocation = Location(TEST_LONG_TAP_LOCATION.latitude - 0.1, TEST_LONG_TAP_LOCATION.longitude)
            val lastKnownLocation = Location(TEST_LONG_TAP_LOCATION.latitude - 0.2, TEST_LONG_TAP_LOCATION.longitude)
            val updates = MutableSharedFlow<Location>(replay = 1)
            val viewModel = createViewModel(
                grantedPermission = true,
                locationMonitoringService = locationMonitoringService(lastKnownLocation, updates = updates),
            )
            advanceUntilIdle()
            updates.emit(streamedLocation)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.uiState.test {
                val placeDetails = awaitItem().mapUiState.placeDetails

                placeDetails.shouldBeInstanceOf<PlaceDetails.PlaceLoaded>().place.distance shouldBe "22.2 km"
            }
        }
    }

    @Test
    fun `Given successful reverse geocode - When MapLongClicked - Then the long tapped place visit is recorded`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            verifySuspend {
                placeHistoryRepository.recordVisit(
                    Place(
                        osmId = "2",
                        location = TEST_LONG_TAP_LOCATION,
                        name = "Dobogókő",
                        placeSource = PlaceSource.LONG_TAP_ON_MAP,
                        address = "Pilisszentkereszt, Pest, Hungary",
                        placeCategory = PlaceCategory.PEAK,
                        osmType = OsmType.NODE,
                    ),
                )
            }
        }
    }

    @Test
    fun `Given failing reverse geocode - When MapLongClicked - Then no place visit is recorded`() {
        runTest {
            reverseGeocodeResult = NetworkResult.Error(NetworkError.NO_INTERNET)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            verifySuspend(VerifyMode.not) { placeHistoryRepository.recordVisit(any<Place>()) }
        }
    }

    @Test
    fun `Given failing reverse geocode - When MapLongClicked - Then PlaceDetails is Unresolved with the location`() {
        runTest {
            reverseGeocodeResult = NetworkResult.Error(NetworkError.NO_INTERNET)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem()) {
                    sheet shouldBe Sheet.PlaceDetails
                    mapUiState.placeDetails shouldBe PlaceDetails.Unresolved(TEST_LONG_TAP_LOCATION)
                }
            }
        }
    }

    @Test
    fun `Given failing reverse geocode and last known location - When MapLongClicked - Then distance is shown`() {
        runTest {
            reverseGeocodeResult = NetworkResult.Error(NetworkError.NO_INTERNET)
            val userLocation = Location(TEST_LONG_TAP_LOCATION.latitude - 0.1, TEST_LONG_TAP_LOCATION.longitude)
            val viewModel = createViewModel(
                grantedPermission = true,
                locationMonitoringService = locationMonitoringService(lastKnownLocation = userLocation),
            )
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.uiState.test {
                val placeDetails = awaitItem().mapUiState.placeDetails

                placeDetails shouldBe PlaceDetails.Unresolved(TEST_LONG_TAP_LOCATION, distance = "11.1 km")
            }
        }
    }

    @Test
    fun `Given Unresolved PlaceDetails - When PlaceDetailsMapsNavigationClicked - Then the tapped location opens`() {
        runTest {
            reverseGeocodeResult = NetworkResult.Error(NetworkError.NO_INTERNET)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.PlaceDetailsMapsNavigationClicked)

                awaitItem() shouldBe MainUiEffects.OpenMapsNavigation(TEST_LONG_TAP_LOCATION)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `Given shown PlaceDetails - When PlaceDetailsCloseClicked - Then sheet and marker are cleared`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.PlaceDetailsCloseClicked)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem()) {
                    sheet shouldBe null
                    mapUiState.placeDetails shouldBe null
                }
            }
        }
    }

    @Test
    fun `Given shown PlaceDetails - When SearchClicked - Then the place marker is cleared`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchClicked)
            advanceUntilIdle()

            viewModel.uiState.test {
                with(awaitItem()) {
                    sheet shouldBe Sheet.Search
                    mapUiState.placeDetails shouldBe null
                }
            }
        }
    }

    @Test
    fun `Given shown PlaceDetails - When PlaceDetailsRoutePlanClicked - Then the place marker is removed`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)

            with(viewModel.uiState.value) {
                sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
                mapUiState.placeDetails shouldBe null
            }
        }
    }

    @Test
    fun `Given shown place - When another place is shown - Then both are kept as route stops in order`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))
            advanceUntilIdle()

            with(viewModel.uiState.value.mapUiState) {
                placeDetails?.location shouldBe TEST_DESTINATION.location
                routeStops.map { it.location } shouldBe listOf(TEST_PLACE.location, TEST_DESTINATION.location)
            }
        }
    }

    @Test
    fun `Given a route stop - When the same place is shown again - Then it is not duplicated`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.routeStops.map { it.location } shouldBe listOf(TEST_PLACE.location)
        }
    }

    @Test
    fun `Given two route stops - When PlaceDetailsCloseClicked - Then all of them are removed`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.PlaceDetailsCloseClicked)

            with(viewModel.uiState.value) {
                sheet shouldBe null
                mapUiState.routeStops shouldBe emptyList()
            }
        }
    }

    @Test
    fun `Given two route stops - When Place Details is swipe dismissed - Then all of them are removed`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.SheetSwipeDismissed(Sheet.PlaceDetails))

            viewModel.uiState.value.mapUiState.routeStops shouldBe emptyList()
        }
    }

    @Test
    fun `Given two route stops - When PlaceDetailsRoutePlanClicked - Then the planner gets both in order`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)

            with(viewModel.uiState.value) {
                sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
                    .stops.map { it.location } shouldBe listOf(TEST_PLACE.location, TEST_DESTINATION.location)
                mapUiState.routeStops shouldBe emptyList()
            }
        }
    }

    @Test
    fun `Given unresolved long tap - When planned - Then it becomes a coordinate stop`() {
        runTest {
            reverseGeocodeResult = NetworkResult.Error(NetworkError.NO_INTERNET)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)

            viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
                .stops.map { it.location } shouldBe listOf(TEST_LONG_TAP_LOCATION)
        }
    }

    @Test
    fun `Given loading place details - When shown - Then it is not a route stop yet`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))

            viewModel.uiState.value.mapUiState.routeStops shouldBe emptyList()
        }
    }

    @Test
    fun `Given a HuKi GPX - When GpxReplanRequested - Then the route planner opens with its stops`() {
        runTest {
            val gpxDetails = TEST_GPX_DETAILS.copy(
                waypoints = listOf(
                    GpxWaypoint(TEST_PLACE.location, WaypointType.START, name = "Start"),
                    GpxWaypoint(TEST_LONG_TAP_LOCATION, WaypointType.INTERMEDIATE, name = "Stop"),
                    GpxWaypoint(TEST_DESTINATION.location, WaypointType.END, name = "End"),
                ),
            )
            everySuspend { gpxRepository.peekGpxFile("uri") } returns gpxDetails
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxReplanRequested("uri"))
            advanceUntilIdle()

            val restored = viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>().restored!!
            restored.routeProfile shouldBe RoutePlannerProfile.ON_TRAILS
            restored.waypoints.map { it.placeName } shouldBe listOf("Start", "Stop", "End", null)
            restored.waypoints.map { it.location } shouldBe
                listOf(TEST_PLACE.location, TEST_LONG_TAP_LOCATION, TEST_DESTINATION.location, null)
            verifySuspend(VerifyMode.not) { gpxRepository.readGpxFile(any()) }
        }
    }

    @Test
    fun `Given following my location - When a route link arrives - Then the route planner opens with its stops`() {
        runTest {
            every { destinationRepository.searchDestinations(any(), any()) } returns emptyList()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(
                IncomingLink.Text("https://huki.hu/route?v=1&s=Start@47.5,19.0&s=Stop@47.7,18.9&loop=1"),
            )
            advanceUntilIdle()

            val restored = viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>().restored!!
            restored.waypoints.map { it.placeName } shouldBe listOf("Start", "Stop", "Start", null)
            restored.waypoints.map { it.location } shouldBe
                listOf(Location(47.5, 19.0), Location(47.7, 18.9), Location(47.5, 19.0), null)
            viewModel.uiState.value.myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            incomingLinkStore.pendingLink.value shouldBe null
            analyticsService.loggedEvents shouldContain AnalyticsEvent.RouteLinkOpened(RouteLinkSource.LINK)
        }
    }

    @Test
    fun `Given a copied route link - When the route planner import link arrives - Then the planner opens with its stops`() {
        runTest {
            every { destinationRepository.searchDestinations(any(), any()) } returns emptyList()
            incomingLinkStore.push(IncomingLink.RoutePlannerImport.Pending)
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            val copiedLink = "https://huki.hu/route?v=1&s=Start@47.5,19.0&s=Stop@47.7,18.9"
            incomingLinkStore.push(IncomingLink.RoutePlannerImport.Clipboard(copiedLink))
            advanceUntilIdle()

            val restored = viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>().restored!!
            restored.waypoints.map { it.placeName } shouldBe listOf("Start", "Stop", null)
            viewModel.uiState.value.myLocationState.myLocationStatus shouldBe MyLocationStatus.Default
            analyticsService.loggedEvents shouldContain AnalyticsEvent.RouteLinkOpened(RouteLinkSource.CLIPBOARD)
        }
    }

    @Test
    fun `Given the AI route planner sheet is open - When the route planner import link arrives - Then the sheet closes`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(AiRoutePlannerUiEvents.AiRoutePlannerClicked)

            incomingLinkStore.push(IncomingLink.RoutePlannerImport.Pending)
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe null
        }
    }

    @Test
    fun `Given no route link on the clipboard - When the route planner import link arrives - Then an alert explains to copy it`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.RoutePlannerImport.Clipboard("See you at the trailhead!"))
            advanceUntilIdle()

            viewModel.uiState.value.alert shouldBe Alert(
                title = SharedRes.strings.route_planner_import_missing_title,
                message = SharedRes.strings.route_planner_import_missing_message,
            )
            viewModel.uiState.value.sheet shouldBe null
            analyticsService.loggedEvents shouldContain AnalyticsEvent.RouteLinkImportMissing
        }
    }

    @Test
    fun `Given an AI handoff - When the user returns with a copied route link - Then the route planner opens`() {
        runTest {
            every { destinationRepository.searchDestinations(any(), any()) } returns emptyList()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(AiRoutePlannerUiEvents.CopyPromptClicked("10 km loop"))
            advanceUntilIdle()

            val copiedLink = "https://huki.hu/route?v=1&s=Start@47.5,19.0&s=Stop@47.7,18.9"
            incomingLinkStore.push(IncomingLink.ClipboardOnReturn(copiedLink))
            advanceUntilIdle()

            viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
            incomingLinkStore.isAwaitingAiRoute() shouldBe false
            analyticsService.loggedEvents shouldContain AnalyticsEvent.RouteLinkOpened(RouteLinkSource.RETURN)
        }
    }

    @Test
    fun `Given the AI sheet is open - When the user returns without a route link - Then nothing changes`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(AiRoutePlannerUiEvents.AiRoutePlannerClicked)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.ClipboardOnReturn("https://example.com"))
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe Sheet.AiRoutePlanner
            viewModel.uiState.value.alert shouldBe null
        }
    }

    @Test
    fun `Given the prompt is still on the clipboard - When the user returns - Then its example route is not opened`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            incomingLinkStore.push(IncomingLink.ClipboardOnReturn(AiRoutePrompt.buildForOtherAssistant("10 km loop")))
            advanceUntilIdle()

            viewModel.uiState.value.sheet shouldBe null
        }
    }

    @Test
    fun `Given an unreadable GPX - When GpxReplanRequested - Then the replan error alert is shown`() {
        runTest {
            everySuspend { gpxRepository.peekGpxFile(any()) } throws UnreadableGpxFileException()
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxReplanRequested("uri"))
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                alert!!.title shouldBe SharedRes.strings.gpx_replan_error_title
                alert!!.message shouldBe SharedRes.strings.gpx_replan_error_message
                sheet shouldBe null
            }
            analyticsService.loggedEvents shouldContain AnalyticsEvent.GpxReplanFailed
            analyticsService.loggedEvents shouldNotContain AnalyticsEvent.GpxImportFailed
            crashlyticsService.recordedExceptions.shouldNotBeEmpty()
        }
    }

    @Test
    fun `Given a GPX without a track - When GpxReplanRequested - Then the replan error alert is shown`() {
        runTest {
            everySuspend { gpxRepository.peekGpxFile(any()) } returns TEST_GPX_DETAILS.copy(waypoints = emptyList())
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxReplanRequested("uri"))
            advanceUntilIdle()

            with(viewModel.uiState.value) {
                alert!!.title shouldBe SharedRes.strings.gpx_replan_error_title
                sheet shouldBe null
            }
        }
    }

    @Test
    fun `Given full route stops - When another place is shown - Then the oldest is dropped and it joins`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            val places = List(RoutePlanConstants.MAX_ROUTE_STOPS) { index ->
                TEST_PLACE.copy(osmId = "$index", location = Location(47.0 + index * 0.01, 19.0))
            }
            places.forEach { place ->
                viewModel.onEvent(MainUiEvents.SearchPlaceSelected(place))
                advanceUntilIdle()
            }

            viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.routeStops.map { it.location } shouldBe
                places.drop(1).map { it.location } + TEST_DESTINATION.location
        }
    }

    @Test
    fun `Given loading long tap - When PlaceDetailsRoutePlanClicked - Then the pressed location joins the plan`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))

            viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)

            viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
                .stops.map { it.location } shouldBe listOf(TEST_PLACE.location, TEST_LONG_TAP_LOCATION)
        }
    }

    @Test
    fun `Given a route stop - When a GPX is opened - Then the route stops are cleared`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()

            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.uiState.value.mapUiState.routeStops shouldBe emptyList()
        }
    }

    @Test
    fun `Given a route stop with an old distance - When RouteStopClicked - Then the distance is refreshed`() {
        runTest {
            val service = locationMonitoringService(lastKnownLocation = TEST_LONG_TAP_LOCATION)
            val viewModel = createViewModel(grantedPermission = true, locationMonitoringService = service)
            advanceUntilIdle()
            val stop = PlaceDetails.PlaceLoaded(TEST_PLACE.copy(distance = "99 km"))

            viewModel.onEvent(MainUiEvents.RouteStopClicked(stop))
            advanceUntilIdle()

            val expected = TEST_PLACE.withDistanceFrom(TEST_LONG_TAP_LOCATION).distance
            viewModel.uiState.value.mapUiState.placeDetails
                .shouldBeInstanceOf<PlaceDetails.PlaceLoaded>()
                .place.distance shouldBe expected
        }
    }

    @Test
    fun `Given two route stops - When RouteStopClicked - Then its place details are shown without moving the camera`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchDestinationSelected(TEST_DESTINATION))
            advanceUntilIdle()
            val firstStop = viewModel.uiState.value.mapUiState.routeStops.first()

            viewModel.mapUiEffects.test {
                expectMostRecentItem()

                viewModel.onEvent(MainUiEvents.RouteStopClicked(firstStop))
                advanceUntilIdle()

                expectNoEvents()
            }
            with(viewModel.uiState.value.mapUiState) {
                placeDetails shouldBe firstStop
                routeStops.size shouldBe 2
            }
        }
    }

    @Test
    fun `Given a route stop - When RoutePlannerClicked - Then the planner gets the route stops`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchPlaceSelected(TEST_PLACE))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.SearchClicked)

            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
                .stops.map { it.location } shouldBe listOf(TEST_PLACE.location)
        }
    }

    @Test
    fun `Given loaded GPX - When RoutePlannerClicked - Then GPX is closed and Route Planner is shown`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            with(viewModel.uiState.value) {
                sheet shouldBe Sheet.RoutePlanner()
                mapUiState.gpxDetails shouldBe null
                mapUiState.gpxLayerVisible shouldBe false
            }
        }
    }

    @Test
    fun `Given loaded GPX and shown PlaceDetails - When PlaceDetailsRoutePlanClicked - Then GPX is closed`() {
        runTest {
            everySuspend { gpxRepository.readGpxFile(any()) } returns TEST_GPX_DETAILS
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(GpxUiEvents.GpxFileSelected("uri"))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)

            with(viewModel.uiState.value) {
                sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
                mapUiState.gpxDetails shouldBe null
                mapUiState.gpxLayerVisible shouldBe false
                mapUiState.placeDetails shouldBe null
            }
        }
    }

    @Test
    fun `Given open Route Planner - When MapLongClicked - Then the location is emitted instead of PlaceDetails`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
                advanceUntilIdle()

                awaitItem() shouldBe MainUiEffects.RoutePlannerLocationPicked(TEST_LONG_TAP_LOCATION)
            }

            with(viewModel.uiState.value) {
                sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
                mapUiState.placeDetails shouldBe null
            }
        }
    }

    @Test
    fun `Given open Route Planner - When RoutePlannerClicked - Then the long press hint is hidden`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.uiState.value.isRoutePlannerLongPressHintVisible shouldBe false
        }
    }

    @Test
    fun `Given open Route Planner - When pick on map starts - Then the long press hint is visible`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = true))

            viewModel.uiState.value.isRoutePlannerLongPressHintVisible shouldBe true
        }
    }

    @Test
    fun `Given a shown hint - When pick on map ends - Then the long press hint is hidden`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = true))

            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = false))

            viewModel.uiState.value.isRoutePlannerLongPressHintVisible shouldBe false
        }
    }

    @Test
    fun `Given a shown hint - When RoutePlannerHintDismissed - Then it hides and is logged once`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = true))

            viewModel.onEvent(MainUiEvents.RoutePlannerHintDismissed)
            viewModel.onEvent(MainUiEvents.RoutePlannerHintDismissed)

            viewModel.uiState.value.isRoutePlannerLongPressHintVisible shouldBe false
            analyticsService.loggedEvents.count { it == AnalyticsEvent.RoutePlanLongPressHintDismissed } shouldBe 1
        }
    }

    @Test
    fun `Given a dismissed hint - When pick on map starts again - Then the long press hint shows again`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = true))
            viewModel.onEvent(MainUiEvents.RoutePlannerHintDismissed)
            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = false))

            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = true))

            viewModel.uiState.value.isRoutePlannerLongPressHintVisible shouldBe true
        }
    }

    @Test
    fun `Given a selected stop - When stop moving starts - Then the camera centers on its marker`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlanUpdated(TEST_ROUTE_PLAN, TEST_ROUTE_PLAN.toGpxWaypoints()))
            val marker = TEST_ROUTE_PLAN.waypoints.last()
            viewModel.onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(marker))
            advanceUntilIdle()

            viewModel.mapUiEffects.test {
                viewModel.onEvent(MainUiEvents.RoutePlannerMoveStopChanged(isMovingStop = true))
                advanceUntilIdle()

                expectMostRecentItem() shouldBe MapUiEffects.UpdateCamera(
                    target = CameraTarget.Center(marker),
                    contentPadding = ContentPadding.MAP_ROUTE_PLANNER,
                )
            }
        }
    }

    @Test
    fun `Given open Route Planner - When stop moving starts - Then the move hint is visible`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.onEvent(MainUiEvents.RoutePlannerMoveStopChanged(isMovingStop = true))

            viewModel.uiState.value.visibleRoutePlannerHint shouldBe RoutePlannerHint.MOVE_STOP
            viewModel.uiState.value.isRoutePlannerLongPressHintVisible shouldBe false
        }
    }

    @Test
    fun `Given a move hint - When a marker is dragged - Then the hint hides and the planner gets the move`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerMoveStopChanged(isMovingStop = true))
            val to = Location(47.7, 18.9)

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.RoutePlanMarkerDragged(from = TEST_LONG_TAP_LOCATION, to = to))

                awaitItem() shouldBe MainUiEffects.RoutePlannerStopDragged(TEST_LONG_TAP_LOCATION, to)
                viewModel.uiState.value.visibleRoutePlannerHint shouldBe null
            }
        }
    }

    @Test
    fun `Given an open Route Planner - When a marker is clicked - Then the planner gets the click`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.RoutePlanMarkerClicked(TEST_LONG_TAP_LOCATION))

                awaitItem() shouldBe MainUiEffects.RoutePlannerMarkerClicked(TEST_LONG_TAP_LOCATION)
            }
        }
    }

    @Test
    fun `Given a selected stop - When MapClicked - Then the planner deselects it`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(TEST_LONG_TAP_LOCATION))

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.MapClicked)

                awaitItem() shouldBe MainUiEffects.RoutePlannerStopDeselected
            }
        }
    }

    @Test
    fun `Given a selected stop - When HikingTrailClicked - Then the planner deselects it and no trails sheet opens`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerSelectedStopChanged(TEST_LONG_TAP_LOCATION))

            viewModel.mainUiEffects.test {
                viewModel.onEvent(HikingTrailsUiEvents.HikingTrailClicked(TRAIL_ROUTES_JSON))

                awaitItem() shouldBe MainUiEffects.RoutePlannerStopDeselected
            }
            viewModel.uiState.value.sheet.shouldBeInstanceOf<Sheet.RoutePlanner>()
        }
    }

    @Test
    fun `Given no selected stop - When MapClicked - Then nothing is sent to the planner`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.MapClicked)

                expectNoEvents()
            }
        }
    }

    @Test
    fun `Given a shown hint - When MapLongClicked - Then the long press hint hides`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.RoutePlannerClicked)
            viewModel.onEvent(MainUiEvents.RoutePlannerPickOnMapChanged(isPickingOnMap = true))

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.uiState.value.isRoutePlannerLongPressHintVisible shouldBe false
            analyticsService.loggedEvents shouldNotContain AnalyticsEvent.RoutePlanLongPressHintDismissed
        }
    }

    @Test
    fun `Given shown PlaceDetails - When PlaceDetailsMapsNavigationClicked - Then effect is OpenMapsNavigation`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()

            viewModel.mainUiEffects.test {
                viewModel.onEvent(MainUiEvents.PlaceDetailsMapsNavigationClicked)

                awaitItem() shouldBe MainUiEffects.OpenMapsNavigation(TEST_LONG_TAP_LOCATION)
                ensureAllEventsConsumed()
            }
        }
    }

    @Test
    fun `When MapLongClicked - Then place details analytics events are logged`() {
        runTest {
            val viewModel = createViewModel(grantedPermission = true)
            advanceUntilIdle()

            viewModel.onEvent(MainUiEvents.MapLongClicked(TEST_LONG_TAP_LOCATION))
            advanceUntilIdle()
            viewModel.onEvent(MainUiEvents.PlaceDetailsRoutePlanClicked)
            viewModel.onEvent(MainUiEvents.PlaceDetailsCloseClicked)
            advanceUntilIdle()

            analyticsService.loggedEvents shouldBe listOf(
                AnalyticsEvent.PlaceDetailsOpened(PlaceDetailsSource.LONG_TAP),
                AnalyticsEvent.PlaceDetailsRoutePlanClicked,
                AnalyticsEvent.PlaceDetailsClosed,
            )
        }
    }
}
