@preconcurrency import MapboxMaps
import Shared

/// Callbacks run on Mapbox's worker threads.
final class IosMapboxOfflineService: MapboxOfflineService {
    private lazy var offlineManager = OfflineManager()
    private var tileStore: TileStore { TileStore.default }

    func loadTileRegion(
        request: MapboxTileRegionRequest,
        onProgress: @escaping (MapboxTileRegionProgress) -> Void,
        onFinished: @escaping (MapboxOfflineError?) -> Void
    ) -> MapboxOfflineTask {
        guard let options = loadOptions(request) else {
            onFinished(MapboxOfflineError(type: .other, message: "Invalid tile region options"))
            return IosMapboxOfflineTask(cancelable: nil)
        }
        let cancelable = tileStore.loadTileRegion(
            forId: request.regionId,
            loadOptions: options,
            progress: { progress in
                onProgress(MapboxTileRegionProgress(
                    completedResourceCount: Int64(progress.completedResourceCount),
                    requiredResourceCount: Int64(progress.requiredResourceCount),
                    completedResourceSize: Int64(progress.completedResourceSize)
                ))
            },
            completion: { result in
                switch result {
                case .success:
                    onFinished(nil)
                case .failure(let error):
                    onFinished(Self.offlineError(error))
                }
            }
        )
        return IosMapboxOfflineTask(cancelable: cancelable)
    }

    func removeTileRegion(regionId: String, onFinished: @escaping () -> Void) {
        tileStore.removeRegion(forId: regionId) { _ in onFinished() }
    }

    func tileRegions(onResult: @escaping ([Shared.MapboxTileRegion]) -> Void) {
        tileStore.allTileRegions { result in
            let regions = (try? result.get()) ?? []
            onResult(regions.map { region in
                Shared.MapboxTileRegion(
                    id: region.id,
                    completedResourceCount: Int64(region.completedResourceCount),
                    requiredResourceCount: Int64(region.requiredResourceCount),
                    completedResourceSize: Int64(region.completedResourceSize)
                )
            })
        }
    }

    func clearAmbientCache(onFinished: @escaping (String?) -> Void) {
        MapboxMap.clearData { error in
            onFinished(error?.localizedDescription)
        }
    }

    func clearTileStoreAmbientCache(onFinished: @escaping (String?) -> Void) {
        tileStore.clearAmbientCache { result in
            if case .failure(let error) = result {
                onFinished(error.localizedDescription)
            } else {
                onFinished(nil)
            }
        }
    }

    private func loadOptions(_ request: MapboxTileRegionRequest) -> TileRegionLoadOptions? {
        let stylePackOptions = StylePackLoadOptions(glyphsRasterizationMode: .ideographsRasterizedLocally,
                                                    acceptExpired: request.acceptsExpired)
        let zoomRange = UInt8(request.minZoom)...UInt8(request.maxZoom)
        let descriptors = request.styleUris.map { styleUri in
            offlineManager.createTilesetDescriptor(
                for: TilesetDescriptorOptions(styleURI: StyleURI(rawValue: styleUri) ?? .outdoors,
                                              zoomRange: zoomRange,
                                              tilesets: nil,
                                              stylePackOptions: stylePackOptions)
            )
        }
        let geometry = request.polygons.map { polygons in
            Geometry.multiPolygon(MultiPolygon(polygons.map { ring in
                Polygon([ring.map { CLLocationCoordinate2D(latitude: $0.latitude, longitude: $0.longitude) }])
            }))
        }
        return TileRegionLoadOptions(
            geometry: geometry,
            descriptors: descriptors,
            acceptExpired: request.acceptsExpired
        )
    }

    private static func offlineError(_ error: Error) -> MapboxOfflineError {
        let type: MapboxOfflineErrorType = switch error as? TileRegionError {
        case .canceled: .canceled
        case .tileCountExceeded: .tileCountExceeded
        case .diskFull: .diskFull
        default: .other
        }
        return MapboxOfflineError(type: type, message: error.localizedDescription)
    }
}

private final class IosMapboxOfflineTask: MapboxOfflineTask {
    private let cancelable: Cancelable?

    init(cancelable: Cancelable?) {
        self.cancelable = cancelable
    }

    func cancel() {
        cancelable?.cancel()
    }
}
