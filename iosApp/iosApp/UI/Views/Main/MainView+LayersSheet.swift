import Shared
import SwiftUI

extension MainView {
    func layersSheet(uiState: MainUiState) -> some View {
        LayersSheetView(
            strings: strings,
            selectedBaseLayer: uiState.mapUiState.baseLayer,
            isHikingLayerSelected: uiState.mapUiState.hikingLayerVisible,
            isBikeLayerSelected: uiState.mapUiState.bikeLayerVisible,
            isFreemapLayerSelected: uiState.mapUiState.freemapLayerVisible,
            isGpxLayerSelected: uiState.mapUiState.gpxLayerVisible,
            isGpxLoaded: uiState.mapUiState.gpxDetails != nil,
            gpxLayerMenuFiles: uiState.gpxLayerMenuFiles,
            isGpxLayerMenuVisible: uiState.isGpxLayerMenuVisible,
            onBaseLayerSelected: { baseLayer in
                viewModel.onEvent(event: LayersUiEventsBaseLayerSelected(baseLayer: baseLayer))
            },
            onHikingLayerSelected: {
                viewModel.onEvent(event: LayersUiEventsHikingLayerSelected())
            },
            onBikeLayerSelected: {
                viewModel.onEvent(event: LayersUiEventsBikeLayerSelected())
            },
            onFreemapLayerSelected: {
                viewModel.onEvent(event: LayersUiEventsFreemapLayerSelected())
            },
            onGpxLayerSelected: {
                viewModel.onEvent(event: GpxUiEventsGpxLayerSelected())
            },
            onGpxLayerRemoveClick: {
                viewModel.onEvent(event: GpxUiEventsGpxLayerRemoveClicked())
            },
            onGpxMenuFileClick: { file in
                viewModel.onEvent(event: GpxUiEventsGpxLayerMenuFileClicked(uri: file.fileUri))
            },
            onGpxMenuShowAllClick: {
                viewModel.onEvent(event: GpxUiEventsGpxLayerMenuShowAllClicked())
            },
            onGpxMenuImportClick: {
                viewModel.onEvent(event: GpxUiEventsGpxLayerMenuImportClicked())
            },
            onGpxMenuDismissRequest: {
                viewModel.onEvent(event: GpxUiEventsGpxLayerMenuDismissed())
            },
            onSettingsClick: {
                viewModel.onEvent(event: MapScaleUiEventsMapLabelScaleClicked.shared)
            },
            onDismissRequest: {
                viewModel.onEvent(event: MainUiEventsSheetDismissed())
            }
        )
        .presentationDetents([layersDetent])
        .presentationDragIndicator(.hidden)
        // Taps outside go to `layersShield`, which closes the GPX panel first, and Layers only after it
        .presentationBackgroundInteraction(.enabled)
    }

    func layersShield(uiState: MainUiState) -> some View {
        // Dims the map like the system sheet dimming, which background interaction turns off
        ZStack {
            if isLayersSheet(uiState.sheet) {
                Color.black.opacity(0.145)
                    .ignoresSafeArea()
                    .contentShape(Rectangle())
                    .onTapGesture { onLayersShieldTouched(uiState: uiState) }
                    .simultaneousGesture(
                        DragGesture(minimumDistance: 10).onEnded { _ in onLayersShieldTouched(uiState: uiState) }
                    )
                    // Keeps VoiceOver off the map and buttons behind the sheet, as the system dimming did
                    .accessibilityAddTraits([.isModal, .isButton])
                    .accessibilityLabel(strings.get(id: SharedRes.strings().a11y_close))
                    .accessibilityAction { onLayersShieldTouched(uiState: uiState) }
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.25), value: isLayersSheet(uiState.sheet))
    }

    private func isLayersSheet(_ sheet: Sheet?) -> Bool {
        guard let sheet, case .layers = onEnum(of: sheet) else { return false }
        return true
    }

    private func onLayersShieldTouched(uiState: MainUiState) {
        if uiState.isGpxLayerMenuVisible {
            viewModel.onEvent(event: GpxUiEventsGpxLayerMenuDismissed())
        } else if isLayersSheet(uiState.sheet) {
            viewModel.onEvent(event: MainUiEventsSheetDismissed())
        }
    }

    private var layersDetent: PresentationDetent {
        if isPad {
            return .height(Dimens.layersPadDetentHeight)
        }
        return isLandscape ? .large : .height(Dimens.layersDetentHeight)
    }

    // The sheets the map layers open: layer settings and the tapped hiking trails
    @ViewBuilder
    func layerSheet(for sheet: Sheet, uiState: MainUiState) -> some View {
        switch onEnum(of: sheet) {
        case .hikingLayerSettings:
            hikingLayerSettingsSheet(uiState: uiState)
        case .hikingTrails(let hikingTrails):
            hikingTrailsSheet(hikingTrails)
        default:
            mapLabelScaleSheet(uiState: uiState)
        }
    }

    func hikingLayerSettingsSheet(uiState: MainUiState) -> some View {
        HikingLayerSettingsSheetView(
            strings: strings,
            settings: uiState.mapUiState.hikingLayerSettings,
            onEvent: { event in viewModel.onEvent(event: event) },
            onBack: { viewModel.onEvent(event: MapScaleUiEventsMapLabelScaleClicked()) },
            onDismissRequest: { viewModel.onEvent(event: MainUiEventsSheetDismissed()) },
            isFloating: layoutMode.isWide
        )
        .presentationDragIndicator(.hidden)
    }

    func openMapLabelScaleSheet() {
        viewModel.onEvent(event: MapScaleUiEventsMapLabelScaleClicked.shared)
        navigationPath = NavigationPath()
    }

    func openHikingLayerSettingsSheet() {
        viewModel.onEvent(event: MapScaleUiEventsHikingLayerSettingsClicked.shared)
        navigationPath = NavigationPath()
    }
}
