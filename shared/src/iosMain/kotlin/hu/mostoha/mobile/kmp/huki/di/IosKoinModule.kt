package hu.mostoha.mobile.kmp.huki.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.icerock.moko.permissions.ios.PermissionsController
import dev.icerock.moko.permissions.ios.PermissionsControllerProtocol
import hu.mostoha.mobile.kmp.huki.database.HukiDatabase
import hu.mostoha.mobile.kmp.huki.datastore.SETTINGS_DATA_STORE_FILE_NAME
import hu.mostoha.mobile.kmp.huki.datastore.createDataStore
import hu.mostoha.mobile.kmp.huki.db.documentDirectoryPath
import hu.mostoha.mobile.kmp.huki.db.mapboxTileStoreDatabasePath
import hu.mostoha.mobile.kmp.huki.db.offlineTilesDirectoryPath
import hu.mostoha.mobile.kmp.huki.features.destinations.DestinationsViewModel
import hu.mostoha.mobile.kmp.huki.features.gpxcollection.GpxCollectionViewModel
import hu.mostoha.mobile.kmp.huki.features.gpxguide.GpxGuideViewModel
import hu.mostoha.mobile.kmp.huki.features.licences.LicencesViewModel
import hu.mostoha.mobile.kmp.huki.features.locationiq.LocationIqViewModel
import hu.mostoha.mobile.kmp.huki.features.main.MainViewModel
import hu.mostoha.mobile.kmp.huki.features.menu.MenuViewModel
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaDrawViewModel
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreasViewModel
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadViewModel
import hu.mostoha.mobile.kmp.huki.features.offlineguide.OfflineGuideViewModel
import hu.mostoha.mobile.kmp.huki.features.placefinder.PlaceFinderViewModel
import hu.mostoha.mobile.kmp.huki.features.placehistory.PlaceHistoryViewModel
import hu.mostoha.mobile.kmp.huki.features.quickguide.QuickGuideViewModel
import hu.mostoha.mobile.kmp.huki.features.routeplanner.RoutePlannerViewModel
import hu.mostoha.mobile.kmp.huki.features.settings.SettingsViewModel
import hu.mostoha.mobile.kmp.huki.features.support.SupportViewModel
import hu.mostoha.mobile.kmp.huki.features.trailsymbolsguide.TrailSymbolsGuideViewModel
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerMode
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerSession
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerWaypoint
import hu.mostoha.mobile.kmp.huki.repository.BundledFileReader
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore
import hu.mostoha.mobile.kmp.huki.repository.IosBundledFileReader
import hu.mostoha.mobile.kmp.huki.repository.StoredTileIndex
import hu.mostoha.mobile.kmp.huki.repository.SupporterRepository
import hu.mostoha.mobile.kmp.huki.service.AnalyticsService
import hu.mostoha.mobile.kmp.huki.service.AppForegroundMonitor
import hu.mostoha.mobile.kmp.huki.service.BillingService
import hu.mostoha.mobile.kmp.huki.service.CrashlyticsDecoratorService
import hu.mostoha.mobile.kmp.huki.service.CrashlyticsService
import hu.mostoha.mobile.kmp.huki.service.DeviceStorageService
import hu.mostoha.mobile.kmp.huki.service.IosAppForegroundMonitor
import hu.mostoha.mobile.kmp.huki.service.IosDeviceStorageService
import hu.mostoha.mobile.kmp.huki.service.IosLocationMonitoringService
import hu.mostoha.mobile.kmp.huki.service.IosNetworkMonitor
import hu.mostoha.mobile.kmp.huki.service.LocationMonitoringService
import hu.mostoha.mobile.kmp.huki.service.MapboxOfflineService
import hu.mostoha.mobile.kmp.huki.service.NetworkMonitor
import hu.mostoha.mobile.kmp.huki.util.IosTileImageInspector
import hu.mostoha.mobile.kmp.huki.util.TileImageInspector
import hu.mostoha.mobile.kmp.huki.util.mainSessionSavedStateHandle
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.ParametersDefinition
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val iosPlatformModule = module {
    single<HttpClientEngine> { Darwin.create() }
    single<TileImageInspector> { IosTileImageInspector() }
    single<PermissionsControllerProtocol> { PermissionsController() }
    single<LocationMonitoringService> {
        IosLocationMonitoringService(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
        )
    }
    single<BundledFileReader> { IosBundledFileReader() }
    single<NetworkMonitor> { IosNetworkMonitor() }
    single<AppForegroundMonitor> { IosAppForegroundMonitor() }
    single<DeviceStorageService> { IosDeviceStorageService() }
    single<Path>(named(OFFLINE_TILES_DIRECTORY)) { offlineTilesDirectoryPath().toPath() }
    single<Path>(named(MAPBOX_TILE_STORE_DATABASE)) { mapboxTileStoreDatabasePath().toPath() }
    single<RoomDatabase.Builder<HukiDatabase>> {
        Room.databaseBuilder<HukiDatabase>(name = documentDirectoryPath() + "/${HukiDatabase.DATABASE_NAME}")
    }
    single<DataStore<Preferences>> {
        createDataStore { documentDirectoryPath() + "/$SETTINGS_DATA_STORE_FILE_NAME" }
    }
}

fun initKoin(
    analyticsService: AnalyticsService,
    crashlyticsService: CrashlyticsService,
    billingService: BillingService,
    mapboxOfflineService: MapboxOfflineService,
) {
    initKoin {
        modules(iosPlatformModule)
        modules(module { single { mapboxOfflineService } })
        modules(module { single { crashlyticsService } })
        modules(module { single { billingService } })
        modules(
            module {
                single<AnalyticsService> {
                    CrashlyticsDecoratorService(analyticsService, crashlyticsService)
                }
            },
        )
    }
}

object KoinRepositoryProvider : KoinComponent {
    val supporterRepository: SupporterRepository
        get() = get()
    val storedTileIndex: StoredTileIndex
        get() = get()

    val incomingLinkStore: IncomingLinkStore
        get() = get()
}

object KoinViewModelProvider : KoinComponent {
    /**
     * [session] is the JSON of `MainViewModel.sessionSnapshot`.
     */
    fun getMainViewModel(session: String?): MainViewModel = get { parametersOf(mainSessionSavedStateHandle(session)) }
    fun getPlaceFinderViewModel(owner: IosViewModelStoreOwner): PlaceFinderViewModel = owner.resolve()
    fun getMenuViewModel(owner: IosViewModelStoreOwner): MenuViewModel = owner.resolve()
    fun getGpxCollectionViewModel(owner: IosViewModelStoreOwner): GpxCollectionViewModel = owner.resolve()
    fun getOfflineDownloadViewModel(owner: IosViewModelStoreOwner): OfflineDownloadViewModel = owner.resolve()
    fun getOfflineAreasViewModel(owner: IosViewModelStoreOwner): OfflineAreasViewModel = owner.resolve()
    fun getOfflineAreaDrawViewModel(owner: IosViewModelStoreOwner): OfflineAreaDrawViewModel = owner.resolve()
    fun getGpxGuideViewModel(owner: IosViewModelStoreOwner): GpxGuideViewModel = owner.resolve()
    fun getOfflineGuideViewModel(owner: IosViewModelStoreOwner): OfflineGuideViewModel = owner.resolve()
    fun getTrailSymbolsGuideViewModel(owner: IosViewModelStoreOwner): TrailSymbolsGuideViewModel = owner.resolve()
    fun getQuickGuideViewModel(owner: IosViewModelStoreOwner): QuickGuideViewModel = owner.resolve()
    fun getLocationIqViewModel(owner: IosViewModelStoreOwner): LocationIqViewModel = owner.resolve()

    fun getLicencesViewModel(owner: IosViewModelStoreOwner): LicencesViewModel = owner.resolve()
    fun getPlaceHistoryViewModel(owner: IosViewModelStoreOwner): PlaceHistoryViewModel = owner.resolve()
    fun getRoutePlannerViewModel(
        owner: IosViewModelStoreOwner,
        stops: List<RoutePlannerWaypoint>,
        restored: RoutePlannerSession?,
        mode: RoutePlannerMode,
    ): RoutePlannerViewModel = owner.resolve { parametersOf(stops, restored, mode) }
    fun getSettingsViewModel(owner: IosViewModelStoreOwner): SettingsViewModel = owner.resolve()
    fun getDestinationsViewModel(owner: IosViewModelStoreOwner): DestinationsViewModel = owner.resolve()
    fun getSupportViewModel(owner: IosViewModelStoreOwner): SupportViewModel = owner.resolve()

    private inline fun <reified T : ViewModel> ViewModelStoreOwner.resolve(
        noinline parameters: ParametersDefinition? = null,
    ): T {
        val factory = viewModelFactory { initializer { get<T>(parameters = parameters) } }
        return ViewModelProvider.create(this, factory)[T::class]
    }
}
