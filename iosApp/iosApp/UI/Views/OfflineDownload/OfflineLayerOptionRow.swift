import Shared
import SwiftUI

struct OfflineLayerOptionRow: View {
    let strings: Strings
    let option: OfflineLayerOption
    var showsEstimate = true
    let onToggle: () -> Void
    @State private var isOnlineOnlyInfoPresented = false

    var body: some View {
        Button {
            if option.isOnlineOnly {
                isOnlineOnlyInfoPresented = true
            } else {
                onToggle()
            }
        } label: {
            HStack(spacing: 12) {
                OfflineLayerThumbnail(image: option.image, size: 36)
                VStack(alignment: .leading, spacing: 2) {
                    HStack(alignment: .firstTextBaseline, spacing: 8) {
                        Text(strings.get(id: option.title))
                            .font(.body.weight(.semibold))
                            .foregroundStyle(.primary)
                            .lineLimit(1)
                            .layoutPriority(1)
                        Spacer(minLength: 0)
                        if showsEstimate && !option.isOnlineOnly {
                            sizeValue
                        }
                    }
                    HStack(alignment: .firstTextBaseline, spacing: 8) {
                        Text(strings.get(id: option.kind == .baseMap
                            ? SharedRes.strings().offline_download_base_map
                            : SharedRes.strings().offline_download_overlay))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                        Spacer(minLength: 0)
                        if option.isOnlineOnly {
                            Text(strings.get(id: SharedRes.strings().offline_download_online_only))
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        } else if showsEstimate, case .ready(let ready) = onEnum(of: option.estimate),
                                  !ready.isAlreadyDownloaded {
                            Text(OfflineCountText.counts(ready.counts, strings: strings))
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                                .multilineTextAlignment(.trailing)
                        }
                    }
                }
                .overlay(alignment: .trailing) {
                    if isLoadingEstimate {
                        ProgressView()
                            .controlSize(.small)
                    } else if isAlreadyDownloaded {
                        alreadyDownloadedText
                    }
                }
                Image(systemName: option.isSelected ? "checkmark.circle.fill" : "circle")
                    .font(.title2)
                    .foregroundStyle(option.isSelected ? AnyShapeStyle(.tint) : AnyShapeStyle(.tertiary))
                    .contentTransition(.symbolEffect(.replace))
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .opacity(option.isOnlineOnly ? 0.6 : 1)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(option.isSelected ? [.isButton, .isSelected] : .isButton)
        .alert(
            strings.get(id: SharedRes.strings().offline_download_online_only),
            isPresented: $isOnlineOnlyInfoPresented
        ) {
            Button(strings.get(id: SharedRes.strings().alert_ok), role: .cancel) {}
        } message: {
            Text(strings.get(
                id: SharedRes.strings().offline_download_online_only_message,
                args: [strings.get(id: option.title)]
            ))
        }
    }

    private var isLoadingEstimate: Bool {
        showsEstimate && !option.isOnlineOnly && option.estimate is OfflineSizeEstimateLoading
    }

    private var isAlreadyDownloaded: Bool {
        guard showsEstimate, !option.isOnlineOnly else { return false }
        return (option.estimate as? OfflineSizeEstimateReady)?.isAlreadyDownloaded == true
    }

    private var alreadyDownloadedText: some View {
        Text(strings.get(id: SharedRes.strings().offline_download_already_downloaded))
            .font(.footnote)
            .foregroundStyle(.secondary)
    }

    @ViewBuilder private var sizeValue: some View {
        switch onEnum(of: option.estimate) {
        case .loading:
            // Keeps the row height and the space of the spinner drawn over the row
            Text(verbatim: "0 MB")
                .font(.subheadline.weight(.bold))
                .hidden()
        case .unavailable:
            Text(strings.get(id: SharedRes.strings().offline_download_size_unavailable))
                .font(.footnote)
                .foregroundStyle(.secondary)
        case .ready(let ready) where ready.isAlreadyDownloaded:
            // Keeps the title clear of the text drawn over the row
            alreadyDownloadedText
                .hidden()
        case .ready(let ready):
            Text(FileSizeFormatter.shared.formatEstimate(bytes: ready.sizeBytes))
                .font(.subheadline.weight(.bold))
                .fixedSize()
        }
    }
}
