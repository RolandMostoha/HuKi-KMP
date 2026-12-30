import Shared
import SwiftUI

#Preview("Select layers") {
    OfflineDownloadContentView(
        strings: Strings(),
        uiState: OfflineDownloadUiState(
            areaId: nil,
            kind: .gpx,
            step: .selectLayers,
            options: [
                OfflineLayerOption(id: "mapbox:OUTDOORS", title: SharedRes.strings().layers_base_outdoors_title,
                                   image: SharedRes.images().ic_layers_outdoors, kind: .baseMap,
                                   isSelected: true, estimate: OfflineSizeEstimateLoading.shared,
                                   isOnlineOnly: false, isRaster: false),
                OfflineLayerOption(id: "tileset:turistautak", title: SharedRes.strings().layers_overlay_hiking_title,
                                   image: SharedRes.images().ic_layers_hiking, kind: .overlay,
                                   isSelected: true, estimate: OfflineSizeEstimateLoading.shared,
                                   isOnlineOnly: false, isRaster: false)
            ],
            layerDownloads: [],
            fraction: 0,
            downloadedBytes: nil,
            isComplete: false,
            isPaused: false,
            isCancelConfirmShown: false,
            isStarting: false,
            remainingTime: nil,
            isOffline: false,
            availableBytes: nil,
            usedTilePacks: nil,
            trackAreaSquareKilometers: nil,
            sourceReference: nil
        ),
        onEvent: { _ in },
        onClose: {}
    )
}

#Preview("Downloading") {
    OfflineDownloadContentView(
        strings: Strings(),
        uiState: OfflineDownloadUiState(
            areaId: "area",
            kind: .gpx,
            step: .downloading,
            options: [],
            layerDownloads: [
                OfflineLayerDownload(id: "mapbox:OUTDOORS", title: SharedRes.strings().layers_base_outdoors_title,
                                     image: SharedRes.images().ic_layers_outdoors, unit: .packs, fraction: 0.7,
                                     completedCount: 11, totalCount: 16, downloadedBytes: 30_000_000,
                                     expectedBytes: 42_000_000, isComplete: false, hasFailed: false, failure: nil),
                OfflineLayerDownload(id: "tileset:turistautak", title: SharedRes.strings().layers_overlay_hiking_title,
                                     image: SharedRes.images().ic_layers_hiking, unit: .tiles, fraction: 0.3,
                                     completedCount: 355, totalCount: 1_184, downloadedBytes: 5_000_000,
                                     expectedBytes: 18_000_000, isComplete: false, hasFailed: false, failure: nil)
            ],
            fraction: 0.5,
            downloadedBytes: 12_400_000,
            isComplete: false,
            isPaused: false,
            isCancelConfirmShown: false,
            isStarting: false,
            remainingTime: nil,
            isOffline: false,
            availableBytes: nil,
            usedTilePacks: nil,
            trackAreaSquareKilometers: nil,
            sourceReference: nil
        ),
        onEvent: { _ in },
        onClose: {}
    )
}

#Preview("Paused") {
    OfflineDownloadContentView(
        strings: Strings(),
        uiState: OfflineDownloadUiState(
            areaId: "area",
            kind: .gpx,
            step: .downloading,
            options: [],
            layerDownloads: [
                OfflineLayerDownload(id: "mapbox:OUTDOORS", title: SharedRes.strings().layers_base_outdoors_title,
                                     image: SharedRes.images().ic_layers_outdoors, unit: .packs, fraction: 0.7,
                                     completedCount: 11, totalCount: 16, downloadedBytes: 30_000_000,
                                     expectedBytes: 42_000_000, isComplete: false, hasFailed: false, failure: nil),
                OfflineLayerDownload(id: "tileset:turistautak", title: SharedRes.strings().layers_overlay_hiking_title,
                                     image: SharedRes.images().ic_layers_hiking, unit: .tiles, fraction: 0.3,
                                     completedCount: 355, totalCount: 1_184, downloadedBytes: 5_000_000,
                                     expectedBytes: 18_000_000, isComplete: false, hasFailed: false, failure: nil)
            ],
            fraction: 0.5,
            downloadedBytes: 12_400_000,
            isComplete: false,
            isPaused: true,
            isCancelConfirmShown: false,
            isStarting: false,
            remainingTime: nil,
            isOffline: false,
            availableBytes: nil,
            usedTilePacks: nil,
            trackAreaSquareKilometers: nil,
            sourceReference: nil
        ),
        onEvent: { _ in },
        onClose: {}
    )
}

#Preview("Offline") {
    OfflineDownloadContentView(
        strings: Strings(),
        uiState: OfflineDownloadUiState(
            areaId: nil,
            kind: .gpx,
            step: .selectLayers,
            options: [
                OfflineLayerOption(id: "mapbox:OUTDOORS", title: SharedRes.strings().layers_base_outdoors_title,
                                   image: SharedRes.images().ic_layers_outdoors, kind: .baseMap,
                                   isSelected: true, estimate: OfflineSizeEstimateUnavailable.shared,
                                   isOnlineOnly: false, isRaster: false),
                OfflineLayerOption(id: "tileset:turistautak", title: SharedRes.strings().layers_overlay_hiking_title,
                                   image: SharedRes.images().ic_layers_hiking, kind: .overlay,
                                   isSelected: true,
                                   estimate: OfflineSizeEstimateReady(counts: [.tiles: 897], sizeBytes: 1_750_000),
                                   isOnlineOnly: false, isRaster: false)
            ],
            layerDownloads: [],
            fraction: 0,
            downloadedBytes: nil,
            isComplete: false,
            isPaused: false,
            isCancelConfirmShown: false,
            isStarting: false,
            remainingTime: nil,
            isOffline: true,
            availableBytes: nil,
            usedTilePacks: nil,
            trackAreaSquareKilometers: nil,
            sourceReference: nil
        ),
        onEvent: { _ in },
        onClose: {}
    )
}

#Preview("Incomplete") {
    OfflineDownloadContentView(
        strings: Strings(),
        uiState: OfflineDownloadUiState(
            areaId: "area",
            kind: .gpx,
            step: .done,
            options: [],
            layerDownloads: [
                OfflineLayerDownload(id: "mapbox:OUTDOORS", title: SharedRes.strings().layers_base_outdoors_title,
                                     image: SharedRes.images().ic_layers_outdoors, unit: .packs, fraction: 1,
                                     completedCount: 26, totalCount: 26, downloadedBytes: 61_500_000,
                                     expectedBytes: 61_500_000, isComplete: true, hasFailed: false, failure: nil),
                OfflineLayerDownload(id: "tileset:turistautak", title: SharedRes.strings().layers_overlay_hiking_title,
                                     image: SharedRes.images().ic_layers_hiking, unit: .tiles, fraction: 0.4,
                                     completedCount: 355, totalCount: 897, downloadedBytes: 600_000,
                                     expectedBytes: 1_750_000, isComplete: false, hasFailed: true,
                                     failure: .rateLimited)
            ],
            fraction: 0.7,
            downloadedBytes: 62_100_000,
            isComplete: false,
            isPaused: false,
            isCancelConfirmShown: false,
            isStarting: false,
            remainingTime: nil,
            isOffline: true,
            availableBytes: nil,
            usedTilePacks: nil,
            trackAreaSquareKilometers: nil,
            sourceReference: nil
        ),
        onEvent: { _ in },
        onClose: {}
    )
}

#Preview("Done") {
    OfflineDownloadContentView(
        strings: Strings(),
        uiState: OfflineDownloadUiState(
            areaId: "area",
            kind: .gpx,
            step: .done,
            options: [],
            layerDownloads: [],
            fraction: 1,
            downloadedBytes: 24_800_000,
            isComplete: true,
            isPaused: false,
            isCancelConfirmShown: false,
            isStarting: false,
            remainingTime: nil,
            isOffline: false,
            availableBytes: nil,
            usedTilePacks: nil,
            trackAreaSquareKilometers: nil,
            sourceReference: nil
        ),
        onEvent: { _ in },
        onClose: {}
    )
}

#Preview("Limits") {
    OfflineDownloadContentView(
        strings: Strings(),
        uiState: OfflineDownloadUiState(
            areaId: nil,
            kind: .gpx,
            step: .selectLayers,
            options: [
                OfflineLayerOption(id: "online_only_MAPNIK", title: SharedRes.strings().layers_base_mapnik_title,
                                   image: SharedRes.images().ic_layers_mapnik, kind: .baseMap,
                                   isSelected: false, estimate: OfflineSizeEstimateLoading.shared,
                                   isOnlineOnly: true, isRaster: false),
                OfflineLayerOption(id: "tileset:turistautak", title: SharedRes.strings().layers_overlay_hiking_title,
                                   image: SharedRes.images().ic_layers_hiking, kind: .overlay,
                                   isSelected: true,
                                   estimate: OfflineSizeEstimateReady(counts: [.tiles: 4_260], sizeBytes: 8_000_000),
                                   isOnlineOnly: false, isRaster: false)
            ],
            layerDownloads: [],
            fraction: 0,
            downloadedBytes: nil,
            isComplete: false,
            isPaused: false,
            isCancelConfirmShown: false,
            isStarting: false,
            remainingTime: nil,
            isOffline: false,
            availableBytes: 5_000_000,
            usedTilePacks: nil,
            trackAreaSquareKilometers: nil,
            sourceReference: nil
        ),
        onEvent: { _ in },
        onClose: {}
    )
}
