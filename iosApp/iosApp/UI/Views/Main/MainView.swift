import MapboxMaps
import Shared
import SwiftUI
import UniformTypeIdentifiers

struct MainView: View {
    let viewModel: MainViewModel
    @State var navigationPath = NavigationPath()
    @State var gpxDetent: PresentationDetent = .height(Dimens.gpxDetailsCollapsedDetentHeight)
    @State var gpxCollapsedHeight: CGFloat = Dimens.gpxDetailsCollapsedDetentHeight
    @State var gpxExpandedHeight: CGFloat = Dimens.gpxDetailsExpandedDetentHeight
    @State var oktDetent: PresentationDetent = .height(Dimens.oktDetentMinHeight)
    @State var landscapesDetent: PresentationDetent = .height(Dimens.oktDetentMinHeight)
    @State var screenHeight: CGFloat = 0
    @State var topSafeAreaInset: CGFloat = 0
    @State var safeAreaInsets = EdgeInsets()
    @State var sidePanelAvailableHeight: CGFloat = 0
    @State var routePlannerLiveSession = RoutePlannerLiveSession()
    @State var sidePanelPath = NavigationPath()
    @State var sidePanelList: SidePanelList?
    @State var currentLayout = CurrentLayout()
    @State var menuSheet = MenuSheetNavigation()
    @State var placeDetailsHeight: CGFloat = Dimens.placeDetailsDetentHeight
    @State var hikingTrailsHeight: CGFloat = Dimens.placeDetailsDetentHeight
    @State var placeDetailsCollapsedHeight: CGFloat = Dimens.placeDetailsCollapsedDetentHeight
    @State var placeDetailsDetent: PresentationDetent = .height(Dimens.placeDetailsCollapsedDetentHeight)
    @State var offlineAreaDrawPanelHeight: CGFloat = 0
    @State var offlineDownloadHeight: CGFloat = Dimens.offlineDownloadSheetHeight
    // Outlives the sheet, which moves between a sheet and the side panel when the window changes width
    @StateObject var offlineDownloadHolder = ViewModelHolder(KoinViewModelProvider.shared.getOfflineDownloadViewModel)
    @State var mapZoomOutController = MapZoomOutController()
    @State var discoverHeight: CGFloat = Dimens.discoverDetentHeight
    @State var whatsNewHeight: CGFloat = Dimens.whatsNewDetentHeight
    @State var routePlannerHeights = RoutePlannerSheetHeights.initial
    @State var routePlannerDetent: RoutePlannerDetent = .expanded
    @State var routePlannerMapEvent: RoutePlannerMapEvent?
    @State var routePlannerSheetFrame = RoutePlannerSheetFrame()
    @State var gpxShareItem: ShareItem?
    @State var presentedSheet: Sheet?
    @State private var isRoutePlannerPresented = false
    @State var showFileImporter = false
    @State private var showAlert = false
    @State private var themeMode: ThemeMode = .system

    let strings = Strings()
    private let filePickerTypes = [UTType(filenameExtension: "gpx")!]
    private let searchBarHeight: CGFloat = 80
    private let mainActionGlassID: String = "main_action_glass_id"

    @Environment(\.layoutMode) var layoutMode
    @Namespace private var mainActionGlassNamespace

    var isLandscape: Bool { layoutMode.isLandscape }
    var isPad: Bool { layoutMode.isPad }

    var oktDetentHeight: CGFloat {
        Dimens.oktDetentHeight(screenHeight: screenHeight)
    }

    var landscapesDetentHeight: CGFloat {
        Dimens.landscapesDetentHeight(screenHeight: screenHeight)
    }

    var routePlannerSheetHeight: CGFloat {
        routePlannerDetent == .minimized ? routePlannerHeights.minimized : routePlannerHeights.expanded
    }

    func routePlannerMapInset(uiState: MainUiState) -> CGFloat {
        let isHintShown = uiState.isRoutePlannerLongPressHintVisible && !isRoutePlannerAtMaxHeight
        let inset = routePlannerSheetHeight + (isHintShown ? Dimens.routePlannerHintCameraOffset : 0)
        // Past this the route would only shrink into a thin strip, so it frames higher and runs under the sheet
        guard screenHeight > 0 else { return inset }
        return min(inset, screenHeight * Dimens.routePlannerMaxCameraInsetFraction)
    }

    init(viewModel: MainViewModel) {
        self.viewModel = viewModel
    }

    var body: some View {
        NavigationStack(path: $navigationPath) {
            navigationDestinations {
                mainContent
            }
        }
        .overlay { sidePanelLayer }
        .sheet(isPresented: $menuSheet.isPresented, onDismiss: onMenuSheetDismissed, content: menuSheetContent)
        .preferredColorScheme(themeMode.colorScheme)
        .task {
            for await uiState in viewModel.uiState where uiState.themeMode != themeMode {
                themeMode = uiState.themeMode
            }
        }
        .onOpenURL { url in
            if url.isFileURL {
                handleIncomingGpx(url)
            } else {
                handleIncomingLink(url)
            }
        }
    }

    private var mainContent: some View {
        ZStack {
            Observing(viewModel.uiState) { uiState in
                MapView(
                    uiState: uiState,
                    onFollowingDisabled: {
                        viewModel.onEvent(event: MainUiEventsFollowingDisabled())
                    },
                    onMyLocationReceived: {
                        viewModel.onEvent(event: MainUiEventsMyLocationReceived.shared)
                    },
                    onCompassClicked: {
                        viewModel.onEvent(event: MainUiEventsCompassClicked.shared)
                    },
                    onWaypointClicked: { waypoint in
                        viewModel.onEvent(event: GpxUiEventsGpxWaypointClicked(waypoint: waypoint))
                    },
                    onDistanceInfoWindowDismissed: {
                        viewModel.onEvent(event: GpxUiEventsDistanceInfoWindowDismissed.shared)
                    },
                    onMapLongClicked: { location in
                        viewModel.onEvent(event: MainUiEventsMapLongClicked(location: location))
                    },
                    onMapCameraChanged: { cameraPosition in
                        viewModel.onEvent(event: MainUiEventsMapCameraChanged(cameraPosition: cameraPosition))
                    },
                    onOktLineClicked: { location in
                        viewModel.onEvent(event: OktUiEventsOktLineClicked(location: location))
                    },
                    onHikingTrailClicked: { routesJson in
                        viewModel.onEvent(event: HikingTrailsUiEventsHikingTrailClicked(routesJson: routesJson))
                    },
                    onMapPoiClicked: { viewModel.onEvent(event: MainUiEventsMapPoiClicked(poi: $0)) },
                    onOktMarkerClicked: { marker in
                        viewModel.onEvent(event: OktUiEventsOktMarkerClicked(marker: marker))
                    },
                    onOktInfoWindowPlaceDetailsClicked: {
                        viewModel.onEvent(event: OktUiEventsOktInfoWindowPlaceDetailsClicked.shared)
                    },
                    onOktInfoWindowDismissed: {
                        viewModel.onEvent(event: OktUiEventsOktInfoWindowDismissed.shared)
                    },
                    onLandscapesEvent: { viewModel.onEvent(event: $0) },
                    onRouteStopClicked: { stop in
                        viewModel.onEvent(event: MainUiEventsRouteStopClicked(stop: stop))
                    },
                    onRoutePlanMarkerDragged: { origin, target in
                        viewModel.onEvent(event: MainUiEventsRoutePlanMarkerDragged(from: origin, to: target))
                    },
                    onRoutePlanMarkerClicked: { location in
                        viewModel.onEvent(event: MainUiEventsRoutePlanMarkerClicked(location: location))
                    },
                    onMapClicked: { viewModel.onEvent(event: MainUiEventsMapClicked.shared) },
                    mapUiEffects: viewModel.mapUiEffects,
                    routePlannerDetent: routePlannerDetent,
                    routePlannerSheetHeight: routePlannerMapInset(uiState: uiState),
                    listSheetHeight: mapListSheetHeight(uiState: uiState),
                    sidePanelInset: sidePanelMapInset,
                    zoomOutController: mapZoomOutController
                )
                offlineAreaDrawLayer(uiState: uiState)
                VStack {
                    Spacer()
                    FloatingActionContainer(
                        strings: strings,
                        uiState: uiState,
                        mainActionGlassID: mainActionGlassID,
                        mainActionGlassNamespace: mainActionGlassNamespace,
                        isMapCovered: isSidePanelListOpen,
                        fabBottomLift: cornerCutout == .bottomTrailing ? safeAreaInsets.trailing : 0,
                        onLayersClicked: {
                            viewModel.onEvent(event: LayersUiEventsLayersClicked.shared)
                        },
                        onDiscoverClicked: {
                            viewModel.onEvent(event: MainUiEventsDiscoverClicked.shared)
                        },
                        onMyLocationClicked: {
                            viewModel.onEvent(event: MainUiEventsMyLocationClicked.shared)
                        },
                        onMyLocationLongClicked: {
                            viewModel.onEvent(event: MainUiEventsMyLocationLongClicked.shared)
                        },
                        onZoomInClicked: {
                            viewModel.onEvent(event: MainUiEventsZoomInClicked.shared)
                        },
                        onZoomOutClicked: {
                            viewModel.onEvent(event: MainUiEventsZoomOutClicked.shared)
                        },
                        onSearchTap: {
                            viewModel.onEvent(event: MainUiEventsSearchClicked.shared)
                        },
                        onMenuClick: openMenu,
                        onSupportClick: {
                            viewModel.onEvent(event: MainUiEventsSearchBarSupportClicked.shared)
                            navigationPath.append(SupportRoute.support)
                        }
                    )
                    .padding(.bottom, isLandscape ? 12 : 0)
                }
                .floatingControlsInsets(isLandscape: isLandscape, cornerCutout: cornerCutout)
                    .sheet(
                        item: nativeSheetBinding(uiState: uiState),
                        onDismiss: handleSheetDismiss
                    ) { sheet in
                        sheetContent(for: sheet, uiState: uiState)
                            .ignoresSideStatusBarInset(!isLandscape)
                            .onAppear {
                                presentedSheet = sheet
                                if case .routePlanner = onEnum(of: sheet) {
                                    isRoutePlannerPresented = true
                                }
                            }
                    }
                .alert(
                    uiState.alert.map { strings.get(id: $0.title) } ?? "",
                    isPresented: $showAlert,
                    presenting: uiState.alert
                ) { _ in
                    Button(strings.get(id: SharedRes.strings().alert_ok)) {
                        viewModel.onEvent(event: MainUiEventsAlertDismissed.shared)
                    }
                } message: { alert in
                    Text(strings.get(id: alert.message))
                }
                .onChange(of: uiState.alert != nil) { _, newValue in
                    showAlert = newValue
                }
                // A sheet keeps its id across content updates (e.g. a reversed GPX), so track its latest value
                .onChange(of: uiState.sheet) { _, newSheet in
                    if let newSheet, newSheet.id == presentedSheet?.id { presentedSheet = newSheet }
                }
                gpxControlMenu(uiState: uiState)
                oktResumeButton(uiState: uiState)
                landscapesResumeButton(uiState: uiState)
                routePlannerHint(uiState: uiState)
                unfinishedDownloadsBanner(uiState: uiState)
                layersShield(uiState: uiState)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .task {
            for await effect in viewModel.mainUiEffects {
                handleMainEffects(effect)
            }
        }
        .fileImporter(isPresented: $showFileImporter, allowedContentTypes: filePickerTypes) { result in
            switch result {
            case .success(let url):
                viewModel.onEvent(event: GpxUiEventsGpxFileSelected(uri: url.absoluteString, source: .layers))
            case .failure(let error):
                logError(message: "Failed to import GPX file: \(error)")
            }
        }
        .onGeometryChange(for: CGFloat.self) { proxy in
            proxy.size.height + proxy.safeAreaInsets.top + proxy.safeAreaInsets.bottom
        } action: { height in
            screenHeight = height
        }
        .onGeometryChange(for: CGFloat.self) { $0.safeAreaInsets.top } action: { inset in
            topSafeAreaInset = inset
        }
        .onGeometryChange(for: EdgeInsets.self) { $0.safeAreaInsets } action: { insets in
            safeAreaInsets = insets
        }
    }

}

private extension MainView {
    func navigationDestinations<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        guideDestinations {
            infoDestinations { offlineAreasDestination(content()) }
                .navigationDestination(for: MenuRoute.self) { _ in
                    menuDestination
                }
                .navigationDestination(for: SettingsRoute.self) { _ in
                    SettingsView(
                        onMapLabelScaleClicked: openMapLabelScaleSheet,
                        onHikingLayerSettingsClicked: openHikingLayerSettingsSheet
                    )
                }
                .navigationDestination(for: DestinationsRoute.self) { _ in
                    DestinationsView(
                        onShowOnMap: { destination in
                            viewModel.onEvent(event: MainUiEventsSearchDestinationSelected(destination: destination))
                            navigationPath = NavigationPath()
                        },
                        onOpenRoute: { destination in
                            viewModel.onEvent(event: MainUiEventsDestinationRouteSelected(id: destination.id))
                            navigationPath = NavigationPath()
                        }
                    )
                }
                .navigationDestination(for: GpxCollectionRoute.self) { _ in
                    GpxCollectionView(
                        onOpenTutorial: { navigationPath.append(GpxGuideRoute.gpxGuide) },
                        onOpenGpx: { uri in
                            viewModel.onEvent(event: GpxUiEventsGpxFileReopened(uri: uri))
                            navigationPath = NavigationPath()
                        },
                        onOpenRoutePlanner: { uri in
                            viewModel.onEvent(event: GpxUiEventsGpxReplanRequested(uri: uri))
                            navigationPath = NavigationPath()
                        }
                    )
                }
                .navigationDestination(for: PlaceHistoryRoute.self) { _ in
                    PlaceHistoryView(
                        onOpenPlace: { osmType, osmId in
                            let event = MainUiEventsHistoryPlaceSelected(osmType: osmType, osmId: osmId)
                            viewModel.onEvent(event: event)
                            navigationPath = NavigationPath()
                        }
                    )
                }
        }
    }

    func guideDestinations<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        content()
            .navigationDestination(for: GpxGuideRoute.self) { _ in
                GpxGuideView()
            }
            .navigationDestination(for: TrailSymbolsGuideRoute.self) { _ in
                TrailSymbolsGuideView()
            }
            .navigationDestination(for: QuickGuideRoute.self) { _ in
                QuickGuideView()
            }
    }

    var menuDestination: some View {
        MenuView(
            onSettingsClicked: { navigationPath.append(SettingsRoute.settings) },
            onRoutePlannerClicked: {
                viewModel.onEvent(event: MainUiEventsRoutePlannerClicked.shared)
                navigationPath = NavigationPath()
            },
            onRoundTripWizardClicked: {
                viewModel.onEvent(event: MainUiEventsRoundTripWizardClicked.shared)
                navigationPath = NavigationPath()
            },
            onAiRoutePlannerClicked: {
                viewModel.onEvent(event: AiRoutePlannerUiEventsAiRoutePlannerClicked.shared)
                navigationPath = NavigationPath()
            },
            onDiscoverClicked: {
                viewModel.onEvent(event: MainUiEventsDiscoverClicked.shared)
                navigationPath = NavigationPath()
            },
            onGpxCollectionClicked: { navigationPath.append(GpxCollectionRoute.gpxCollection) },
            onOfflineAreasClicked: { navigationPath.append(OfflineAreasRoute.offlineAreas) },
            onGpxGuideClicked: { navigationPath.append(GpxGuideRoute.gpxGuide) },
            onOfflineGuideClicked: { navigationPath.append(OfflineGuideRoute.offlineGuide) },
            onTrailSymbolsGuideClicked: { navigationPath.append(TrailSymbolsGuideRoute.trailSymbolsGuide) },
            onQuickGuideClicked: { navigationPath.append(QuickGuideRoute.quickGuide) },
            onPlaceHistoryClicked: { navigationPath.append(PlaceHistoryRoute.placeHistory) },
            onLicencesClicked: { navigationPath.append(LicencesRoute.licences) },
            onSupportClicked: { navigationPath.append(SupportRoute.support) }
        )
    }

    @ViewBuilder
    func oktResumeButton(uiState: MainUiState) -> some View {
        if uiState.sheet == nil, !isSidePanelListOpen, let okt = uiState.mapUiState.okt {
            OktResumeButton(
                strings: strings,
                section: okt.selectedSection,
                onClick: {
                    viewModel.onEvent(event: OktUiEventsOktResumeClicked.shared)
                }
            )
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
            .padding(.leading, 11)
            .padding(.bottom, isLandscape ? 12 : 0)
            .bottomLeadingControlInsets(isLandscape: isLandscape, cornerCutout: cornerCutout)
            .transition(.scale.combined(with: .opacity))
        }
    }

    @ViewBuilder
    func landscapesResumeButton(uiState: MainUiState) -> some View {
        if uiState.sheet == nil, !isSidePanelListOpen, let landscapes = uiState.mapUiState.landscapes {
            LandscapesResumeButton(strings: strings, grouping: landscapes.grouping) {
                viewModel.onEvent(event: LandscapesUiEventsLandscapesResumeClicked.shared)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
            .padding(.leading, 11)
            .padding(.bottom, isLandscape ? 12 : 0)
            .bottomLeadingControlInsets(isLandscape: isLandscape, cornerCutout: cornerCutout)
            .transition(.scale.combined(with: .opacity))
        }
    }

    func handleSheetDismiss() {
        guard isRoutePlannerPresented else { return }
        isRoutePlannerPresented = false
        routePlannerMapEvent = nil
    }
}
