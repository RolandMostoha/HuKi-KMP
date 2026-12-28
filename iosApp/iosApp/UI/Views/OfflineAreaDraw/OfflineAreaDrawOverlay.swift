import Shared
import SwiftUI

struct OfflineAreaDrawOverlay: View {
    let sheet: Sheet.OfflineAreaDraw
    let mapUiState: MapUiState
    let sidePanelInset: CGFloat
    let safeAreaInsets: EdgeInsets
    let onPanelHeightChange: (CGFloat) -> Void
    let onDownloadStarted: (OfflineAreaBounds) -> Void
    let onLayoutChanged: () -> Void
    let onClose: () -> Void
    let onZoomOut: (Double) -> Void
    let onManageAreas: () -> Void

    @StateObject private var drawHolder = ViewModelHolder(KoinViewModelProvider.shared.getOfflineAreaDrawViewModel)
    @StateObject private var downloadHolder = ViewModelHolder(KoinViewModelProvider.shared.getOfflineDownloadViewModel)
    private var drawViewModel: OfflineAreaDrawViewModel { drawHolder.viewModel }
    private var downloadViewModel: OfflineDownloadViewModel { downloadHolder.viewModel }
    @State private var isDownloadOpened = false

    private let strings = Strings()

    var body: some View {
        Observing(drawViewModel.uiState) { drawState in
            Observing(downloadViewModel.uiState) { downloadState in
                let shownState = isDownloadOpened ? downloadState : pendingState
                OfflineAreaDrawContentView(
                    strings: strings,
                    drawState: drawState,
                    downloadState: shownState,
                    isLocked: sheet.highlight != nil || (
                        isDownloadOpened && (downloadState.step != .selectLayers || downloadState.isStarting)
                    ),
                    sidePanelInset: sidePanelInset,
                    safeAreaInsets: safeAreaInsets,
                    onDrawEvent: { drawViewModel.onEvent(event: $0) },
                    onDownloadEvent: { downloadViewModel.onEvent(event: $0) },
                    onPanelHeightChange: onPanelHeightChange,
                    onLayoutChanged: onLayoutChanged,
                    onClose: close,
                    areaSquareKilometers: { drawViewModel.uiState.value.areaSquareKilometers?.doubleValue },
                    onZoomOut: onZoomOut,
                    onManageAreas: onManageAreas
                )
                .onChange(of: shownState.maxAreaSquareKilometers, initial: true) { _, maxArea in
                    drawViewModel.onEvent(event: OfflineAreaDrawUiEventsMaxAreaChanged(squareKilometers: maxArea))
                }
            }
            .onChange(of: drawState.bounds, initial: true) { _, bounds in
                areaChanged(bounds)
            }
        }
        .task {
            drawViewModel.onEvent(event: OfflineAreaDrawUiEventsOpened.shared)
        }
        .task {
            for await effect in downloadViewModel.uiEffects {
                switch onEnum(of: effect) {
                case .dismiss:
                    close()
                case .started(let started):
                    if let source = started.source as? OfflineDownloadSourceManual {
                        onDownloadStarted(source.bounds)
                    }
                }
            }
        }
        .onDisappear {
            drawViewModel.onEvent(event: OfflineAreaDrawUiEventsDismissed.shared)
            onPanelHeightChange(0)
        }
    }

    private func close() {
        downloadViewModel.onEvent(event: OfflineDownloadUiEventsAreaClosed.shared)
        onClose()
    }

    private var pendingState: OfflineDownloadUiState {
        OfflineDownloadUiState.companion.pendingArea(
            baseLayer: mapUiState.baseLayer,
            visibleOverlays: mapUiState.visibleOverlays
        )
    }

    private func areaChanged(_ bounds: OfflineAreaBounds?) {
        guard let bounds else { return }
        if isDownloadOpened {
            downloadViewModel.onEvent(event: OfflineDownloadUiEventsAreaChanged(bounds: bounds))
        } else {
            downloadViewModel.onEvent(event: OfflineDownloadUiEventsOpened(
                source: OfflineDownloadSourceManual(name: sheet.name, bounds: bounds),
                baseLayer: mapUiState.baseLayer,
                visibleOverlays: mapUiState.visibleOverlays,
                isDrawn: true
            ))
            isDownloadOpened = true
        }
    }
}

struct OfflineAreaDrawContentView: View {
    let strings: Strings
    let drawState: OfflineAreaDrawUiState
    let downloadState: OfflineDownloadUiState
    let isLocked: Bool
    /// Room the side panel takes on wide windows, 0 when the panel sits at the bottom.
    let sidePanelInset: CGFloat
    let safeAreaInsets: EdgeInsets
    let onDrawEvent: (OfflineAreaDrawUiEvents) -> Void
    let onDownloadEvent: (OfflineDownloadUiEvents) -> Void
    let onPanelHeightChange: (CGFloat) -> Void
    let onLayoutChanged: () -> Void
    let onClose: () -> Void
    var areaSquareKilometers: () -> Double? = { nil }
    var onZoomOut: (Double) -> Void = { _ in }
    var onManageAreas: () -> Void = {}

    private static let frameSpace = "OfflineAreaDrawFrame"

    @State private var contentHeight: CGFloat = 0
    // Measured once per orientation: the camera is padded with it, a later change would move the frame off its center
    @State private var panelHeight: CGFloat?

    private var usesSidePanel: Bool { sidePanelInset > 0 }

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: usesSidePanel ? .bottomLeading : .bottom) {
                if let panelHeight, !isLocked {
                    areaFrame(in: proxy.size, panelHeight: panelHeight)
                        .transition(.opacity)
                }
                panel(maxHeight: proxy.size.height)
            }
            .frame(
                width: proxy.size.width,
                height: proxy.size.height,
                alignment: usesSidePanel ? .bottomLeading : .bottom
            )
            .animation(.default, value: isLocked)
        }
        .onChange(of: sidePanelInset) {
            guard panelHeight != nil, contentHeight > 0 else { return }
            panelHeight = contentHeight
            onPanelHeightChange(contentHeight)
            onLayoutChanged()
        }
    }

    @ViewBuilder
    private func panel(maxHeight: CGFloat) -> some View {
        if usesSidePanel {
            MapSidePanel(height: .fixed(contentHeight)) {
                downloadContent
            }
            .frame(maxHeight: max(maxHeight - 8, 0), alignment: .bottom)
            .padding(.leading, Dimens.sidePanelMargin)
        } else {
            downloadContent
                .frame(height: min(contentHeight, max(maxHeight - 16, 0)))
                .padding(.bottom, bottomInset)
                .panelGlass()
                .frame(maxWidth: 560)
                .padding(.horizontal, Dimens.offlineAreaDrawPanelEdgeMargin)
                .padding(.bottom, Dimens.offlineAreaDrawPanelEdgeMargin)
                .ignoresSafeArea(edges: .bottom)
        }
    }

    private var downloadContent: some View {
        OfflineDownloadContentView(
            strings: strings,
            uiState: downloadState,
            onEvent: onDownloadEvent,
            onClose: onClose,
            onContentHeightChange: contentHeightChanged,
            onManageAreas: onManageAreas,
            areaLimitText: areaLimitText
        )
    }

    // The panel floats over the home indicator like a system sheet, its top edge stays where the camera expects it
    private var bottomInset: CGFloat {
        max(safeAreaInsets.bottom - Dimens.offlineAreaDrawPanelEdgeMargin, 0)
    }

    private func contentHeightChanged(_ height: CGFloat) {
        guard panelHeight == nil else {
            withAnimation(.default) { contentHeight = height.rounded() }
            return
        }
        contentHeight = height.rounded()
        guard height > 0 else { return }
        panelHeight = contentHeight
        onPanelHeightChange(contentHeight)
    }

    // The square sits in the middle of the camera's padded region, so the camera's center is the square's
    private func areaFrame(in size: CGSize, panelHeight: CGFloat) -> some View {
        let padding = Dimens.offlineAreaDrawFramePadding(sidePanelInset: sidePanelInset, panelHeight: panelHeight)
        let left = padding.leading
        let top = padding.top
        let regionWidth = size.width - left - padding.trailing
        let regionHeight = size.height - top - padding.bottom
        let maxSide = max(min(regionWidth, regionHeight), 0)
        let center = CGPoint(x: left + regionWidth / 2, y: top + regionHeight / 2)
        let edges = drawState.frame
        let frame = CGRect(
            x: center.x - maxSide * CGFloat(edges.left),
            y: center.y - maxSide * CGFloat(edges.top),
            width: maxSide * CGFloat(edges.width),
            height: maxSide * CGFloat(edges.height)
        )
        return ZStack(alignment: .topLeading) {
            AreaMask(frame: frame.offsetBy(dx: safeAreaInsets.leading, dy: safeAreaInsets.top))
                .fill(.black.opacity(0.3), style: FillStyle(eoFill: true))
                .ignoresSafeArea()
                .allowsHitTesting(false)
            frameBorder(frame)
            sizePill(frame)
            OfflineAreaFrameHandles(
                rect: frame,
                center: center,
                maxSide: maxSide,
                frame: drawState.frame,
                coordinateSpace: Self.frameSpace,
                onFrameChange: { onDrawEvent(OfflineAreaDrawUiEventsFrameChanged(frame: $0)) },
                areaSquareKilometers: areaSquareKilometers,
                maxAreaSquareKilometers: drawState.maxAreaSquareKilometers,
                onZoomOut: onZoomOut
            )
        }
        .frame(width: size.width, height: size.height, alignment: .topLeading)
        .coordinateSpace(.named(Self.frameSpace))
        .onChange(of: maxSide, initial: true) { _, side in
            onDrawEvent(OfflineAreaDrawUiEventsFrameMeasured(sidePoints: Double(side)))
        }
    }

    @ViewBuilder
    private func frameBorder(_ frame: CGRect) -> some View {
        Rectangle()
            .stroke(.white, lineWidth: Dimens.offlineAreaDrawFrameBorder)
            .frame(width: frame.width, height: frame.height)
            .position(x: frame.midX, y: frame.midY)
            .allowsHitTesting(false)
            .accessibilityElement()
            .accessibilityLabel(strings.get(id: SharedRes.strings().offline_area_draw_a11y_handle))
            .accessibilityAction(named: strings.get(id: SharedRes.strings().offline_area_draw_a11y_increase)) {
                scaleFrame(by: OfflineAreaFrame.companion.ACCESSIBILITY_SCALE_STEP)
            }
            .accessibilityAction(named: strings.get(id: SharedRes.strings().offline_area_draw_a11y_decrease)) {
                scaleFrame(by: 1 / OfflineAreaFrame.companion.ACCESSIBILITY_SCALE_STEP)
            }
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREA_DRAW_FRAME)
    }

    private func scaleFrame(by factor: Float) {
        onDrawEvent(OfflineAreaDrawUiEventsFrameChanged(frame: drawState.frame.scaled(factor: factor)))
    }

    @ViewBuilder
    private func sizePill(_ frame: CGRect) -> some View {
        if let area = drawState.areaSquareKilometers?.doubleValue {
            OfflineAreaSizePill(
                areaSquareKilometers: area,
                isError: drawState.isTooLarge || drawState.isTooSmall,
                testTag: TestTags.shared.OFFLINE_AREA_DRAW_SIZE
            )
            .fixedSize()
            .position(x: frame.midX, y: frame.maxY + 34)
            .allowsHitTesting(false)
        }
    }

    private var areaLimitText: String? {
        if drawState.isTooLarge {
            let max = DistanceFormatter.shared.formatArea(
                squareKilometers: drawState.maxAreaSquareKilometers
            )
            if let layer = downloadState.areaLimitingLayer {
                return strings.get(
                    id: SharedRes.strings().offline_area_draw_too_large_for_layer,
                    args: [strings.get(id: layer.title), max]
                )
            }
            return strings.get(id: SharedRes.strings().offline_area_draw_too_large, args: [max])
        }
        if drawState.isTooSmall {
            let min = DistanceFormatter.shared.formatArea(
                squareKilometers: OfflineLimits.shared.MIN_AREA_SQUARE_KILOMETERS
            )
            return strings.get(id: SharedRes.strings().offline_area_draw_too_small, args: [min])
        }
        return nil
    }
}

private extension View {
    @ViewBuilder
    func panelGlass() -> some View {
        if #available(iOS 26.0, *) {
            glassEffect(.regular, in: ConcentricRectangle(corners: .concentric(minimum: 32), isUniform: false))
        } else {
            glassBackground(.regular, in: RoundedRectangle(cornerRadius: 32, style: .continuous))
        }
    }
}

/// The screen with the frame cut out, for an even-odd fill.
private struct AreaMask: Shape {
    let frame: CGRect

    func path(in rect: CGRect) -> Path {
        var path = Path(rect)
        path.addRect(frame)
        return path
    }
}

#Preview("Bottom") {
    OfflineAreaDrawContentView(
        strings: Strings(),
        drawState: OfflineAreaDrawUiState(
            frame: OfflineAreaFrame(left: 0.425, top: 0.3, right: 0.425, bottom: 0.425),
            bounds: nil,
            areaSquareKilometers: 48.6,
            maxAreaSquareKilometers: OfflineLimits.shared.MAX_AREA_SQUARE_KILOMETERS
        ),
        downloadState: OfflineDownloadUiState.companion.pendingArea(
            baseLayer: .outdoors,
            visibleOverlays: [.turistautak]
        ),
        isLocked: false,
        sidePanelInset: 0,
        safeAreaInsets: EdgeInsets(top: 62, leading: 0, bottom: 34, trailing: 0),
        onDrawEvent: { _ in },
        onDownloadEvent: { _ in },
        onPanelHeightChange: { _ in },
        onLayoutChanged: {},
        onClose: {}
    )
    .background(Color.green.opacity(0.5))
}

#Preview("Side panel", traits: .landscapeLeft) {
    OfflineAreaDrawContentView(
        strings: Strings(),
        drawState: OfflineAreaDrawUiState(
            frame: OfflineAreaFrame(left: 0.425, top: 0.3, right: 0.425, bottom: 0.425),
            bounds: nil,
            areaSquareKilometers: 48.6,
            maxAreaSquareKilometers: OfflineLimits.shared.MAX_AREA_SQUARE_KILOMETERS
        ),
        downloadState: OfflineDownloadUiState.companion.pendingArea(
            baseLayer: .outdoors,
            visibleOverlays: [.turistautak]
        ),
        isLocked: false,
        sidePanelInset: Dimens.sidePanelMargin + Dimens.sidePanelWidth,
        safeAreaInsets: EdgeInsets(top: 0, leading: 62, bottom: 21, trailing: 62),
        onDrawEvent: { _ in },
        onDownloadEvent: { _ in },
        onPanelHeightChange: { _ in },
        onLayoutChanged: {},
        onClose: {}
    )
    .background(Color.green.opacity(0.5))
}
