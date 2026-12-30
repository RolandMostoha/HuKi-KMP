import Shared
import SwiftUI

struct OfflineStorageCard: View {
    let strings: Strings
    let storage: OfflineStorageUiModel
    @State private var isInfoPresented = false

    var body: some View {
        Button {
            isInfoPresented = true
        } label: {
            meters
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityHint(strings.get(id: SharedRes.strings().offline_areas_a11y_vector_packs_info))
        .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_STORAGE)
    }

    private var meters: some View {
        HStack(spacing: 16) {
            meter(
                title: strings.get(id: SharedRes.strings().offline_areas_storage),
                value: FileSizeFormatter.shared.formatSize(bytes: storage.usedBytes),
                limit: storage.availableBytes.map { FileSizeFormatter.shared.formatSize(bytes: $0.int64Value) },
                fraction: Double(storage.usedFraction)
            )
            Divider()
            meter(
                title: strings.get(id: SharedRes.strings().offline_areas_vector_packs),
                value: "\(storage.mapboxTilePacks)",
                limit: "\(storage.mapboxTilePackLimit)",
                fraction: Double(storage.mapboxTilePackFraction),
                hasInfoIcon: true
            )
            .infoPopover(
                isPresented: $isInfoPresented,
                title: strings.get(id: SharedRes.strings().offline_areas_vector_packs),
                text: strings.get(
                    id: SharedRes.strings().offline_areas_vector_packs_info,
                    args: ["\(storage.mapboxTilePackLimit)"]
                )
            )
        }
        .fixedSize(horizontal: false, vertical: true)
        .padding(16)
        .background(
            Color(.secondarySystemGroupedBackground),
            in: RoundedRectangle(cornerRadius: 20, style: .continuous)
        )
        .contentShape(Rectangle())
    }

    private func meter(
        title: String,
        value: String,
        limit: String?,
        fraction: Double,
        hasInfoIcon: Bool = false
    ) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 4) {
                Text(title)
                if hasInfoIcon {
                    Image(systemName: "questionmark.circle")
                        .accessibilityHidden(true)
                }
            }
            .font(.footnote)
            .foregroundStyle(.secondary)
            HStack(alignment: .firstTextBaseline, spacing: 0) {
                Text(value)
                    .font(.headline)
                    .contentTransition(.numericText())
                if let limit {
                    Text(" / \(limit)")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }
            .lineLimit(1)
            .minimumScaleFactor(0.8)
            ProgressView(value: min(max(fraction, 0), 1))
                .tint(Color(SharedRes.colors().primary.getUIColor()))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

#Preview {
    OfflineStorageCard(
        strings: Strings(),
        storage: OfflineStorageUiModel(
            usedBytes: 170_000_000,
            availableBytes: KotlinLong(value: 21_400_000_000),
            mapboxTilePacks: 210,
            mapboxTilePackLimit: 750
        )
    )
    .padding()
    .background(Color(.systemGroupedBackground))
}
