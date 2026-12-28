import Shared
import SwiftUI

struct OfflineDownloadSheetView: View {
    let viewModel: OfflineDownloadViewModel
    let source: OfflineDownloadSource
    let mapUiState: MapUiState
    var onHeightChange: (CGFloat) -> Void = { _ in }
    let onDismiss: () -> Void
    let onManageAreas: () -> Void

    private let strings = Strings()

    @State private var sheetHeight = Dimens.offlineDownloadSheetHeight
    @State private var detent: PresentationDetent = .height(Dimens.offlineDownloadSheetHeight)

    var body: some View {
        Observing(viewModel.uiState) { uiState in
            let isOpened = uiState.isOpenedFor(source: source)
            ZStack {
                if isOpened {
                    OfflineDownloadContentView(
                        strings: strings,
                        uiState: uiState,
                        onEvent: { viewModel.onEvent(event: $0) },
                        onClose: onDismiss,
                        onContentHeightChange: updateSheetHeight,
                        onManageAreas: onManageAreas
                    )
                    .transition(.opacity)
                } else {
                    Color.clear
                }
            }
            .animation(.default, value: isOpened)
        }
        .task {
            viewModel.onEvent(event: OfflineDownloadUiEventsOpened(
                source: source,
                baseLayer: mapUiState.baseLayer,
                visibleOverlays: mapUiState.visibleOverlays,
                isDrawn: false
            ))
        }
        .task {
            for await effect in viewModel.uiEffects {
                switch onEnum(of: effect) {
                case .dismiss:
                    onDismiss()
                case .started:
                    break
                }
            }
        }
        .presentationDetents(
            [.height(sheetHeight), .large],
            selection: $detent
        )
        .presentationDragIndicator(.visible)
        .presentationBackgroundInteraction(.enabled(upThrough: .height(sheetHeight)))
        .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_SHEET)
    }

    private func updateSheetHeight(_ contentHeight: CGFloat) {
        let height = min(contentHeight.rounded(), Dimens.offlineDownloadSheetMaxHeight)
        onHeightChange(height)
        guard abs(height - sheetHeight) > 1 else { return }
        let followsContent = detent != .large
        withAnimation {
            sheetHeight = height
            if followsContent { detent = .height(height) }
        }
    }
}

struct OfflineDownloadContentView: View {
    let strings: Strings
    let uiState: OfflineDownloadUiState
    let onEvent: (OfflineDownloadUiEvents) -> Void
    let onClose: () -> Void
    var onContentHeightChange: (CGFloat) -> Void = { _ in }
    var onManageAreas: () -> Void = {}
    /// Replaces the total of an area that can't be downloaded.
    var areaLimitText: String?

    private var limitText: String? {
        areaLimitText ?? uiState.downloadLimitText.map { strings.get(desc: $0) }
    }

    @Environment(\.isInSidePanel) private var isInSidePanel
    @State private var headerHeight: CGFloat = 0
    @State private var bodyHeight: CGFloat = 0
    @State private var bottomBarHeight: CGFloat = 0

    var body: some View {
        VStack(spacing: 0) {
            header
                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { headerHeight = $0 }
            ScrollView {
                VStack(spacing: 16) {
                    switch uiState.step {
                    case .selectLayers:
                        selectLayers
                    case .downloading:
                        downloading
                    case .done:
                        done
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, uiState.step == .done ? 16 : 8)
                .padding(.bottom, 16)
                .transition(.opacity)
                .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { bodyHeight = $0 }
            }
            .scrollBounceBehavior(.basedOnSize)
            .safeAreaInset(edge: .bottom, spacing: 0) {
                bottomBar
                    .padding(.horizontal, 16)
                    .padding(.bottom, isInSidePanel ? Dimens.sidePanelBottomPadding : 8)
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { bottomBarHeight = $0 }
            }
        }
        .onChange(of: headerHeight + bodyHeight + bottomBarHeight) { _, height in onContentHeightChange(height) }
        .onChange(of: uiState.step == .downloading && !uiState.isPaused, initial: true) { _, isDownloading in
            UIApplication.shared.isIdleTimerDisabled = isDownloading
        }
        .onDisappear { UIApplication.shared.isIdleTimerDisabled = false }
        .tint(Color(SharedRes.colors().primary.getUIColor()))
        .animation(.default, value: uiState.step)
        .animation(.default, value: uiState.isOffline)
    }

    @ViewBuilder
    private var bottomBar: some View {
        switch uiState.step {
        case .selectLayers:
            PrimaryButton(
                icon: .system("arrow.down.circle"),
                title: downloadButtonTitle,
                iconPlacement: .inline,
                action: { onEvent(OfflineDownloadUiEventsDownloadClicked.shared) }
            )
            .disabled(!uiState.isDownloadEnabled || areaLimitText != nil)
            .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_START_BUTTON)
        case .downloading:
            OfflineDownloadingActions(strings: strings, uiState: uiState, onEvent: onEvent)
        case .done:
            PrimaryButton(
                title: strings.get(id: SharedRes.strings().offline_download_done),
                action: { onEvent(OfflineDownloadUiEventsDoneClicked.shared) }
            )
            .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_DONE_BUTTON)
        }
    }

    private var header: some View {
        HStack {
            Text(title)
                .font(.title2)
                .fontWeight(.bold)
                .lineLimit(1)
                .accessibilityAddTraits(.isHeader)
            Spacer()
            CloseButton(action: onClose, accessibilityIdentifier: TestTags.shared.OFFLINE_DOWNLOAD_CLOSE_BUTTON)
        }
        .padding(.horizontal, 20)
        .padding(.top, 20)
    }

    private var title: String {
        switch uiState.step {
        case .selectLayers:
            strings.get(id: SharedRes.strings().offline_download_title)
        case .downloading:
            strings.get(id: uiState.isPaused
                ? SharedRes.strings().offline_download_paused_title
                : SharedRes.strings().offline_download_downloading_title)
        case .done:
            ""
        }
    }

    // MARK: Select layers

    @ViewBuilder
    private var selectLayers: some View {
        OfflineSection {
            ForEach(uiState.options, id: \.id) { option in
                OfflineLayerOptionRow(strings: strings, option: option, showsEstimate: areaLimitText == nil) {
                    onEvent(OfflineDownloadUiEventsLayerToggled(id: option.id))
                }
            }
            if !uiState.hasDownloadableLayers {
                Text(strings.get(id: SharedRes.strings().offline_download_no_layers))
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        if uiState.hasDownloadableLayers {
            limitOrTotal
        }
        if uiState.canManageAreas {
            manageAreasButton
        }
        if uiState.isOffline {
            offlineNotice
        }
    }

    private var manageAreasButton: some View {
        OfflineSection {
            Button(strings.get(id: SharedRes.strings().offline_download_manage_areas), action: onManageAreas)
                .frame(maxWidth: .infinity)
                .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_MANAGE_AREAS_BUTTON)
        }
    }

    @ViewBuilder
    private var limitOrTotal: some View {
        if let limitText {
            OfflineSection {
                // Sized like the total it replaces, so the panel keeps its height while the area changes
                ZStack(alignment: .leading) {
                    totalRow.hidden()
                    Text(limitText)
                        .font(.subheadline)
                        .foregroundStyle(.red)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        } else {
            OfflineSection {
                totalRow
            }
        }
    }

    private var downloadButtonTitle: String {
        if limitText == nil, let total = uiState.totalEstimate as? OfflineSizeEstimateReady, total.sizeBytes > 0 {
            return strings.get(
                id: SharedRes.strings().offline_download_start_with_size,
                args: [FileSizeFormatter.shared.formatEstimate(bytes: total.sizeBytes)]
            )
        }
        return strings.get(id: SharedRes.strings().offline_download_start)
    }

    private var totalRow: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(strings.get(id: SharedRes.strings().offline_download_total_title))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                // Kept while the estimate loads, so the row doesn't grow when the counts arrive
                Text(totalCounts ?? " ")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .opacity(totalCounts == nil ? 0 : 1)
                    .accessibilityHidden(totalCounts == nil)
            }
            Spacer()
            OfflineEstimateValue(strings: strings, estimate: uiState.totalEstimate, font: .headline)
        }
        .frame(minHeight: Dimens.offlineDownloadTotalRowHeight)
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_TOTAL)
    }

    private var totalCounts: String? {
        guard case .ready(let ready) = onEnum(of: uiState.totalEstimate), !ready.counts.isEmpty,
              !ready.isAlreadyDownloaded else { return nil }
        return OfflineCountText.counts(ready.counts, strings: strings)
    }

    private var offlineNotice: some View {
        OfflineSection {
            Label(strings.get(id: SharedRes.strings().offline_download_offline), systemImage: "icloud.slash")
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .labelStyle(NoticeLabelStyle(iconColor: .red))
                .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_OFFLINE_NOTICE)
        }
    }

    // MARK: Downloading

    @ViewBuilder
    private var downloading: some View {
        OfflineSection {
            OfflineDownloadSummary(strings: strings, uiState: uiState)
        }
        layerDownloads
    }

    private var layerDownloads: some View {
        OfflineSection {
            ForEach(uiState.layerDownloads, id: \.id) { layer in
                OfflineLayerDownloadRow(strings: strings, layer: layer)
            }
        }
    }

    // MARK: Done

    @ViewBuilder
    private var done: some View {
        OfflineSection {
            OfflineDownloadDoneHeader(strings: strings, uiState: uiState)
        }
        if uiState.isComplete {
            OfflineSection {
                OfflineAirplaneModeTip(strings: strings)
            }
        } else {
            layerDownloads
            if uiState.isOffline {
                offlineNotice
            }
            if uiState.canManageAreas {
                manageAreasButton
            }
            OfflineSection {
                Button(strings.get(id: SharedRes.strings().offline_download_retry)) {
                    onEvent(OfflineDownloadUiEventsRetryClicked.shared)
                }
                .frame(maxWidth: .infinity)
                .disabled(uiState.isOffline)
                .accessibilityIdentifier(TestTags.shared.OFFLINE_DOWNLOAD_RETRY_BUTTON)
            }
        }
    }
}
