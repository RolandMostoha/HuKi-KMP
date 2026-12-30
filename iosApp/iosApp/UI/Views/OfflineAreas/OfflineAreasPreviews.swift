import Shared
import SwiftUI

private func previewArea(
    id: String,
    name: String,
    kind: OfflineAreaKind = .gpx,
    status: OfflineAreaStatus = .complete,
    tiles: Int32 = 1_240,
    packs: Int64 = 42,
    age: OfflineAreaAge = .fresh,
    megabytes: Int64
) -> OfflineAreaItem {
    OfflineAreaItem(
        id: id,
        name: name,
        kind: kind,
        status: status,
        sizeBytes: megabytes * 1_000_000,
        rasterTiles: tiles,
        mapboxTilePacks: packs,
        downloadedAt: Kotlinx_datetimeLocalDate(year: 2026, month: 12, day: 10),
        age: age,
        gpxFileUri: "external/\(id).gpx",
        sourceReference: "external/\(id).gpx"
    )
}

private let previewStorage = OfflineStorageUiModel(
    usedBytes: 170_000_000,
    availableBytes: KotlinLong(value: 21_400_000_000),
    mapboxTilePacks: 210,
    mapboxTilePackLimit: 750
)

#Preview("Areas") {
    OfflineAreasContentView(
        strings: Strings(),
        uiState: OfflineAreasUiState(
            isLoading: false,
            areas: [
                previewArea(id: "okt15", name: "OKT-15 - Rozália téglagyár - Dobogókő", megabytes: 60),
                previewArea(id: "borzsony", name: "Börzsöny", age: .aging, megabytes: 45),
                previewArea(id: "bukk", name: "Bükk-fennsík", age: .old, megabytes: 51),
                previewArea(id: "pilis", name: "Pilis kör", status: .incomplete, packs: 0, megabytes: 38),
                previewArea(id: "visegrad", name: "Visegrádi-hegység", status: .downloading, megabytes: 72)
            ],
            storage: previewStorage,
            pendingDelete: nil,
            pendingRefresh: nil,
            pendingRename: nil,
            isDeleteAllPending: false
        ),
        onEvent: { _ in }
    )
}

#Preview("Empty") {
    OfflineAreasContentView(
        strings: Strings(),
        uiState: OfflineAreasUiState(
            isLoading: false,
            areas: [],
            storage: previewStorage,
            pendingDelete: nil,
            pendingRefresh: nil,
            pendingRename: nil,
            isDeleteAllPending: false
        ),
        onEvent: { _ in }
    )
}
