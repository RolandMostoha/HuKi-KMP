import Shared
import SwiftUI

struct OfflineDownloadSummary: View {
    let strings: Strings
    let uiState: OfflineDownloadUiState

    var body: some View {
        let downloaded = uiState.downloadedBytes?.int64Value ?? 0
        let expected = uiState.expectedBytes?.int64Value
        return VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .firstTextBaseline) {
                Text("\(Int((uiState.fraction * 100).rounded()))%")
                    .font(.title.weight(.bold))
                    .monospacedDigit()
                    .contentTransition(.numericText(value: Double(uiState.fraction)))
                Spacer()
                Text(bytesProgress(downloaded: downloaded, expected: expected))
                    .font(.subheadline.weight(.semibold))
                    .monospacedDigit()
            }
            ProgressView(value: Double(uiState.fraction))
                .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_PROGRESS)
            HStack {
                Text(uiState.remainingTimeText.map { strings.get(desc: $0) } ?? " ")
                Spacer()
                if let expected {
                    Text(strings.get(
                        id: SharedRes.strings().offline_download_size_left,
                        args: [FileSizeFormatter.shared.formatSize(bytes: max(expected - downloaded, 0))]
                    ))
                }
            }
            .font(.footnote)
            .foregroundStyle(.secondary)
        }
        .padding(.vertical, 4)
        .animation(.default, value: uiState.fraction)
    }

    private func bytesProgress(downloaded: Int64, expected: Int64?) -> String {
        guard let expected else {
            return strings.get(
                id: SharedRes.strings().offline_download_size,
                args: [FileSizeFormatter.shared.formatSize(bytes: downloaded)]
            )
        }
        return FileSizeFormatter.shared.formatSizeProgress(bytes: downloaded, totalBytes: expected)
    }

}

struct OfflineDownloadDoneHeader: View {
    let strings: Strings
    let uiState: OfflineDownloadUiState

    private var doneDescription: StringResource {
        if !uiState.isComplete { return SharedRes.strings().offline_download_incomplete_description }
        return uiState.kind == .manual
            ? SharedRes.strings().offline_download_done_description_manual
            : SharedRes.strings().offline_download_done_description
    }

    var body: some View {
        let accent = uiState.isComplete
            ? SwiftUI.Color(SharedRes.colors().primary.getUIColor())
            : SwiftUI.Color(SharedRes.colors().error.getUIColor())
        let container = uiState.isComplete
            ? SwiftUI.Color(SharedRes.colors().primaryContainer.getUIColor())
            : SwiftUI.Color(SharedRes.colors().errorContainer.getUIColor())
        return VStack(spacing: 6) {
            Image(systemName: uiState.isComplete ? "checkmark" : "arrow.down")
                .font(.title3.weight(.bold))
                .foregroundStyle(accent)
                .frame(width: 44, height: 44)
                .background(container, in: Circle())
                .accessibilityHidden(true)
            Text(strings.get(id: uiState.isComplete
                ? SharedRes.strings().offline_download_done_title
                : SharedRes.strings().offline_download_incomplete_title))
                .font(.title3.weight(.bold))
                .accessibilityAddTraits(.isHeader)
            Text(strings.get(id: doneDescription))
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
            if let bytes = uiState.downloadedBytes {
                Text(strings.get(
                    id: SharedRes.strings().offline_download_size,
                    args: [FileSizeFormatter.shared.formatSize(bytes: bytes.int64Value)]
                ))
                .font(.subheadline)
                .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 2)
    }
}

struct OfflineAirplaneModeTip: View {
    let strings: Strings

    var body: some View {
        let airplaneMode = strings.get(id: SharedRes.strings().offline_download_airplane_mode)
        var tip = AttributedString(
            strings.get(id: SharedRes.strings().offline_download_airplane_tip, args: [airplaneMode])
        )
        if let range = tip.range(of: airplaneMode) {
            tip[range].font = .subheadline.weight(.bold)
        }
        return Label {
            Text(tip)
        } icon: {
            Image(systemName: "airplane")
        }
        .font(.subheadline)
        .foregroundStyle(.secondary)
        .labelStyle(NoticeLabelStyle(iconColor: SwiftUI.Color(SharedRes.colors().primary.getUIColor())))
    }
}

struct OfflineEstimateValue: View {
    let strings: Strings
    let estimate: OfflineSizeEstimate
    let font: Font

    var body: some View {
        switch onEnum(of: estimate) {
        case .loading:
            ProgressView()
                .controlSize(.small)
        case .unavailable:
            Text(strings.get(id: SharedRes.strings().offline_download_size_unavailable))
                .font(.footnote)
                .foregroundStyle(.secondary)
        case .ready(let ready) where ready.isAlreadyDownloaded:
            Text(strings.get(id: SharedRes.strings().offline_download_already_downloaded))
                .font(.footnote)
                .foregroundStyle(.secondary)
        case .ready(let ready):
            VStack(alignment: .trailing, spacing: 2) {
                Text(FileSizeFormatter.shared.formatEstimate(bytes: ready.sizeBytes))
                    .font(font.weight(.bold))
                if font != .headline {
                    Text(OfflineCountText.counts(ready.counts, strings: strings))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
        }
    }
}

struct OfflineLayerDownloadRow: View {
    let strings: Strings
    let layer: OfflineLayerDownload

    var body: some View {
        HStack(spacing: 12) {
            OfflineLayerThumbnail(image: layer.image, size: 32)
            VStack(alignment: .leading, spacing: 4) {
                HStack(alignment: .firstTextBaseline, spacing: 8) {
                    Text(strings.get(id: layer.title))
                        .font(.body.weight(.semibold))
                        .lineLimit(1)
                        .minimumScaleFactor(0.85)
                        .layoutPriority(1)
                    Spacer(minLength: 0)
                    headline
                        .font(.subheadline.weight(.bold))
                        .monospacedDigit()
                        .lineLimit(1)
                }
                HStack(alignment: .firstTextBaseline, spacing: 8) {
                    status
                    Spacer(minLength: 0)
                    detail
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                        .lineLimit(1)
                }
                .font(.footnote)
                .minimumScaleFactor(0.8)
                if !layer.hasFailed {
                    // Stays full once the layer is done, so the row keeps its height while the others continue
                    ProgressView(value: layer.isComplete ? 1 : Double(layer.fraction))
                }
            }
        }
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder
    private var headline: some View {
        if layer.hasFailed {
            EmptyView()
        } else if layer.isComplete {
            if let bytes = layer.downloadedBytes {
                Text(FileSizeFormatter.shared.formatSize(bytes: bytes.int64Value))
            }
        } else {
            Text("\(Int((layer.fraction * 100).rounded()))%")
        }
    }

    @ViewBuilder
    private var status: some View {
        if layer.isComplete {
            Label(strings.get(id: SharedRes.strings().offline_download_layer_done), systemImage: "checkmark")
                .labelStyle(CompactLabelStyle())
                .foregroundStyle(.tint)
        } else if layer.hasFailed {
            Text(strings.get(id: layer.failureText))
                .foregroundStyle(.red)
                .lineLimit(2)
        } else if layer.totalCount > 0 {
            Text(OfflineCountText.count(
                unit: layer.unit,
                text: "\(layer.completedCount.formatted()) / \(layer.totalCount.formatted())",
                strings: strings
            ))
            .foregroundStyle(.secondary)
            .monospacedDigit()
            .lineLimit(1)
        }
    }

    @ViewBuilder
    private var detail: some View {
        if layer.hasFailed {
            EmptyView()
        } else if layer.isComplete {
            Text(OfflineCountText.count(unit: layer.unit, text: layer.totalCount.formatted(), strings: strings))
        } else {
            Text(bytesText)
        }
    }

    private var bytesText: String {
        let downloaded = layer.downloadedBytes?.int64Value ?? 0
        guard let expected = layer.expectedBytes?.int64Value else {
            return FileSizeFormatter.shared.formatSize(bytes: downloaded)
        }
        return FileSizeFormatter.shared.formatSizeProgress(bytes: downloaded, totalBytes: expected)
    }
}

/// An inset grouped card of rows split by dividers, measurable unlike a `List`, so the sheet can fit its content.
struct OfflineDownloadingActions: View {
    let strings: Strings
    let uiState: OfflineDownloadUiState
    let onEvent: (OfflineDownloadUiEvents) -> Void

    var body: some View {
        HStack(spacing: 12) {
            if uiState.isPaused {
                actionButton(SharedRes.strings().offline_download_resume) {
                    onEvent(OfflineDownloadUiEventsResumeClicked.shared)
                }
                .disabled(uiState.isOffline)
                .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_RESUME_BUTTON)
            } else {
                actionButton(SharedRes.strings().offline_download_pause) {
                    onEvent(OfflineDownloadUiEventsPauseClicked.shared)
                }
                .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_PAUSE_BUTTON)
            }
            actionButton(SharedRes.strings().offline_download_cancel, role: .destructive) {
                onEvent(OfflineDownloadUiEventsCancelClicked.shared)
            }
            .tint(.red)
            .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_CANCEL_BUTTON)
        }
        .background {
            // A neutral tint keeps the alert's dismiss button out of the app's accent colour
            Color.clear
                .alert(
                    strings.get(id: SharedRes.strings().offline_download_cancel_dialog_title),
                    isPresented: Binding(
                        get: { uiState.isCancelConfirmShown },
                        set: { if !$0 { onEvent(OfflineDownloadUiEventsCancelDismissed.shared) } }
                    )
                ) {
                    Button(
                        strings.get(id: SharedRes.strings().offline_download_cancel_dialog_confirm),
                        role: .destructive
                    ) {
                        onEvent(OfflineDownloadUiEventsCancelConfirmed.shared)
                    }
                    .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_CANCEL_DIALOG_CONFIRM_BUTTON)
                    Button(
                        strings.get(id: SharedRes.strings().offline_download_cancel_dialog_dismiss),
                        role: .cancel
                    ) {}
                } message: {
                    Text(strings.get(id: SharedRes.strings().offline_download_cancel_dialog_message))
                }
                .tint(.primary)
        }
    }

    private func actionButton(
        _ title: StringResource,
        role: ButtonRole? = nil,
        action: @escaping () -> Void
    ) -> some View {
        Button(role: role, action: action) {
            ButtonLabel(icon: nil, title: strings.get(id: title))
                .padding(.vertical, ButtonSize.regular.verticalPadding)
        }
        .glassButtonStyle()
    }
}

struct OfflineSection<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            VStack(spacing: 0) {
                Group(subviews: content) { rows in
                    ForEach(Array(rows.enumerated()), id: \.element.id) { index, row in
                        if index > 0 {
                            Divider()
                        }
                        row
                            .padding(.vertical, 12)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 2)
            .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
        }
    }
}

struct OfflineLayerThumbnail: View {
    let image: Shared.ImageResource
    let size: CGFloat

    var body: some View {
        Group {
            if let uiImage = image.toUIImage() {
                Image(uiImage: uiImage)
                    .resizable()
                    .scaledToFill()
            } else {
                SwiftUI.Color.secondary.opacity(0.2)
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: 8))
        .accessibilityHidden(true)
    }
}

struct NoticeLabelStyle: LabelStyle {
    let iconColor: SwiftUI.Color

    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: 12) {
            configuration.icon
                .foregroundStyle(iconColor)
                .font(.body)
            configuration.title
        }
        .padding(.vertical, 4)
    }
}

struct CompactLabelStyle: LabelStyle {
    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: 3) {
            configuration.icon
                .font(.caption.weight(.bold))
            configuration.title
        }
    }
}

enum OfflineCountText {
    static func counts(_ counts: [OfflineCountUnit: KotlinLong], strings: Strings) -> String {
        [OfflineCountUnit.tiles, OfflineCountUnit.packs].compactMap { unit in
            counts[unit].map { count(unit: unit, text: $0.int64Value.formatted(), strings: strings) }
        }
        .joined(separator: " · ")
    }

    static func count(unit: OfflineCountUnit, text: String, strings: Strings) -> String {
        strings.get(
            id: unit == .tiles
                ? SharedRes.strings().offline_download_tile_count
                : SharedRes.strings().offline_download_pack_count,
            args: [text]
        )
    }
}
