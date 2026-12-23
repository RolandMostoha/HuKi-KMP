package hu.mostoha.mobile.kmp.huki.di

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter
import hu.mostoha.mobile.kmp.huki.database.HukiDatabase
import hu.mostoha.mobile.kmp.huki.database.migration.Migration1To2
import hu.mostoha.mobile.kmp.huki.database.migration.Migration2To3
import hu.mostoha.mobile.kmp.huki.features.destinations.DestinationsViewModel
import hu.mostoha.mobile.kmp.huki.features.gpxcollection.GpxCollectionViewModel
import hu.mostoha.mobile.kmp.huki.features.gpxguide.GpxGuideViewModel
import hu.mostoha.mobile.kmp.huki.features.licences.LicencesViewModel
import hu.mostoha.mobile.kmp.huki.features.locationiq.LocationIqViewModel
import hu.mostoha.mobile.kmp.huki.features.main.MainViewModel
import hu.mostoha.mobile.kmp.huki.features.menu.MenuViewModel
import hu.mostoha.mobile.kmp.huki.features.placefinder.PlaceFinderViewModel
import hu.mostoha.mobile.kmp.huki.features.placehistory.PlaceHistoryViewModel
import hu.mostoha.mobile.kmp.huki.features.quickguide.QuickGuideViewModel
import hu.mostoha.mobile.kmp.huki.features.routeplanner.RoutePlannerViewModel
import hu.mostoha.mobile.kmp.huki.features.settings.SettingsViewModel
import hu.mostoha.mobile.kmp.huki.features.support.SupportViewModel
import hu.mostoha.mobile.kmp.huki.features.trailsymbolsguide.TrailSymbolsGuideViewModel
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerMode
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerWaypoint
import hu.mostoha.mobile.kmp.huki.model.domain.RoutingMode
import hu.mostoha.mobile.kmp.huki.network.createHttpClient
import hu.mostoha.mobile.kmp.huki.repository.DefaultDestinationRepository
import hu.mostoha.mobile.kmp.huki.repository.DefaultGpxMetadataStore
import hu.mostoha.mobile.kmp.huki.repository.DefaultGpxRepository
import hu.mostoha.mobile.kmp.huki.repository.DefaultGpxStorage
import hu.mostoha.mobile.kmp.huki.repository.DefaultIncomingLinkStore
import hu.mostoha.mobile.kmp.huki.repository.DefaultLandscapeLocator
import hu.mostoha.mobile.kmp.huki.repository.DefaultLandscapeRepository
import hu.mostoha.mobile.kmp.huki.repository.DefaultLocationLinkResolver
import hu.mostoha.mobile.kmp.huki.repository.DefaultMapCameraStore
import hu.mostoha.mobile.kmp.huki.repository.DefaultOktRepository
import hu.mostoha.mobile.kmp.huki.repository.DefaultPlaceHistoryRepository
import hu.mostoha.mobile.kmp.huki.repository.DefaultRoutingQuotaStore
import hu.mostoha.mobile.kmp.huki.repository.DefaultSettingsRepository
import hu.mostoha.mobile.kmp.huki.repository.DefaultSupporterRepository
import hu.mostoha.mobile.kmp.huki.repository.DefaultWhatsNewRepository
import hu.mostoha.mobile.kmp.huki.repository.DestinationRepository
import hu.mostoha.mobile.kmp.huki.repository.FallbackRoutePlannerRepository
import hu.mostoha.mobile.kmp.huki.repository.GeocodingRepository
import hu.mostoha.mobile.kmp.huki.repository.GpxMetadataStore
import hu.mostoha.mobile.kmp.huki.repository.GpxRepository
import hu.mostoha.mobile.kmp.huki.repository.GpxStorage
import hu.mostoha.mobile.kmp.huki.repository.GraphhopperRoutePlannerRepository
import hu.mostoha.mobile.kmp.huki.repository.HukiRoutingRoutePlannerRepository
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore
import hu.mostoha.mobile.kmp.huki.repository.LandscapeLocator
import hu.mostoha.mobile.kmp.huki.repository.LandscapeRepository
import hu.mostoha.mobile.kmp.huki.repository.LocationIqGeocodingRepository
import hu.mostoha.mobile.kmp.huki.repository.LocationLinkResolver
import hu.mostoha.mobile.kmp.huki.repository.MapCameraStore
import hu.mostoha.mobile.kmp.huki.repository.OktRepository
import hu.mostoha.mobile.kmp.huki.repository.PlaceHistoryRepository
import hu.mostoha.mobile.kmp.huki.repository.RoutePlannerRepository
import hu.mostoha.mobile.kmp.huki.repository.RoutingQuotaStore
import hu.mostoha.mobile.kmp.huki.repository.SettingsRepository
import hu.mostoha.mobile.kmp.huki.repository.SupporterRepository
import hu.mostoha.mobile.kmp.huki.repository.WhatsNewRepository
import hu.mostoha.mobile.kmp.huki.util.FeatureFlags
import hu.mostoha.mobile.kmp.huki.util.isDebugBuild
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import kotlin.time.Clock

val appModule = module {
    single<GpxStorage> { DefaultGpxStorage() }
    single<GpxMetadataStore> { DefaultGpxMetadataStore(get()) }
    single<GpxRepository> { DefaultGpxRepository(get(), get(), get(), get(), get()) }
    single<LandscapeLocator> { DefaultLandscapeLocator(get()) }
    single<DestinationRepository> { DefaultDestinationRepository() }
    single<MapCameraStore> { DefaultMapCameraStore() }
    single<IncomingLinkStore> { DefaultIncomingLinkStore() }
    single<OktRepository> { DefaultOktRepository(get(), get(named(Dispatcher.Default))) }
    single<LandscapeRepository> { DefaultLandscapeRepository(get(), get(named(Dispatcher.Default))) }
    single {
        get<RoomDatabase.Builder<HukiDatabase>>()
            .setDriver(BundledSQLiteDriver())
            .addMigrations(Migration1To2, Migration2To3)
            .setQueryCoroutineContext(Dispatchers.IO)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
    single { get<HukiDatabase>().placeHistoryDao() }
    single<PlaceHistoryRepository> { DefaultPlaceHistoryRepository(get(), get()) }
    single<SettingsRepository> { DefaultSettingsRepository(get()) }
    single<WhatsNewRepository> { DefaultWhatsNewRepository(get()) }
    single<SupporterRepository>(createdAtStart = true) {
        DefaultSupporterRepository(
            billingService = get(),
            dataStore = get(),
            analyticsService = get(),
            scope = CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named(Dispatcher.Main))),
        )
    }
    single<Clock> { Clock.System }
    single<CoroutineDispatcher>(named(Dispatcher.Default)) { Dispatchers.Default }
    single<CoroutineDispatcher>(named(Dispatcher.IO)) { Dispatchers.IO }
    single<CoroutineDispatcher>(named(Dispatcher.Main)) { Dispatchers.Main }
}

val viewModelModule = module {
    viewModel { params ->
        MainViewModel(
            get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(),
            get(),
            defaultDispatcher = get(named(Dispatcher.Default)),
            savedStateHandle = params.getOrNull() ?: get(),
        )
    }
    viewModel {
        PlaceFinderViewModel(get(), get(), get(), get(), get(), get(), get(), get(named(Dispatcher.Default)))
    }
    viewModelOf(::MenuViewModel)
    viewModelOf(::GpxCollectionViewModel)
    viewModelOf(::GpxGuideViewModel)
    viewModelOf(::TrailSymbolsGuideViewModel)
    viewModelOf(::QuickGuideViewModel)
    viewModelOf(::LocationIqViewModel)
    viewModelOf(::LicencesViewModel)
    viewModelOf(::PlaceHistoryViewModel)
    viewModel { params ->
        RoutePlannerViewModel(
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            initialStops = params.getOrNull<List<RoutePlannerWaypoint>>().orEmpty(),
            restoredSession = params.getOrNull(),
            mode = params.getOrNull<RoutePlannerMode>() ?: RoutePlannerMode.PLANNER,
        )
    }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::SupportViewModel)
    viewModel {
        DestinationsViewModel(get(), get(), get(named(Dispatcher.Default)), get(), get())
    }
}

val networkModule = module {
    single<HttpClient> { createHttpClient(get()) }
    single<GeocodingRepository> { LocationIqGeocodingRepository(get(), get()) }
    single<LocationLinkResolver> { DefaultLocationLinkResolver(get(), get(), get()) }
    single<RoutingQuotaStore> { DefaultRoutingQuotaStore(get()) }
    single { GraphhopperRoutePlannerRepository(get(), get(), get(), get(), get()) }
    single { HukiRoutingRoutePlannerRepository(get(), get()) }
    single<RoutePlannerRepository> {
        FallbackRoutePlannerRepository(
            graphhopperRepository = get<GraphhopperRoutePlannerRepository>(),
            hukiRoutingRepository = get<HukiRoutingRoutePlannerRepository>(),
            routingQuotaStore = get(),
            analyticsService = get(),
            clock = get(),
            routingMode = if (isDebugBuild) FeatureFlags.DEBUG_ROUTING_MODE else RoutingMode.AUTO,
        )
    }
}

fun initKoin(config: KoinAppDeclaration? = null) {
    Logger.setLogWriters(platformLogWriter())
    Logger.setTag("HuKi")
    Logger.setMinSeverity(if (isDebugBuild) Severity.Verbose else Severity.Warn)

    startKoin {
        config?.invoke(this)
        modules(appModule, viewModelModule, networkModule)
    }
}
