import Shared
import SwiftUI
import FirebaseCore
import MapboxMaps

class AppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        FirebaseApp.configure()
        return true
    }
}

@main
struct HukiApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate

    init() {
        MapboxOptions.accessToken = Secrets.shared.MAPBOX_ACCESS_TOKEN
        // Maestro launch arguments
        let args = ProcessInfo.processInfo.arguments
        if let index = args.firstIndex(of: "skipWhatsNew"), index + 1 < args.count {
            AppLaunchConfig.shared.skipWhatsNew = (args[index + 1] as NSString).boolValue
        }
        #if DEBUG
        if let index = args.firstIndex(of: "importGpx"), index + 1 < args.count,
           (args[index + 1] as NSString).boolValue {
            AppLaunchConfig.shared.importGpxPath = Bundle.main.path(
                forResource: "gpx_test_smoke",
                ofType: "gpx"
            )
        }
        if let index = args.firstIndex(of: AppLaunchConfig.shared.ARG_SCREENSHOT_SCENE), index + 1 < args.count,
           let id = Int32(args[index + 1]) {
            AppLaunchConfig.shared.screenshotScene = ScreenshotScene.companion.fromId(id: id)
            if let gpxIndex = args.firstIndex(of: AppLaunchConfig.shared.ARG_SCREENSHOT_GPX),
               gpxIndex + 1 < args.count {
                AppLaunchConfig.shared.screenshotGpxPath = args[gpxIndex + 1]
            }
            AppLaunchConfig.shared.skipWhatsNew = true
        }
        #endif
        doInitKoin(
            analyticsService: IosAnalyticsService(),
            crashlyticsService: IosCrashlyticsService(),
            billingService: IosBillingService(),
            mapboxOfflineService: IosMapboxOfflineService()
        )
        HttpServiceFactory.setHttpServiceInterceptorForInterceptor(
            TileHttpInterceptor(storedTileIndex: KoinRepositoryProvider.shared.storedTileIndex)
        )
    }

    var body: some Scene {
        WindowGroup {
            MainSceneView()
        }
    }
}
