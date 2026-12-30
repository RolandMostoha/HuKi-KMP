@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

struct MapView: View {
    let uiState: MainUiState
    let onFollowingDisabled: () -> Void
    let onMyLocationReceived: () -> Void
    let onCompassClicked: () -> Void
    let onWaypointClicked: (GpxWaypoint) -> Void
    let onDistanceInfoWindowDismissed: () -> Void
    let onMapLongClicked: (Shared.Location) -> Void
    let onMapCameraChanged: (Shared.CameraPosition) -> Void
    var onOktLineClicked: (Shared.Location) -> Void = { _ in }
    var onHikingTrailClicked: (String) -> Void = { _ in }
    var onMapPoiClicked: (MapPoi) -> Void = { _ in }
    var onOktMarkerClicked: (OktMarker) -> Void = { _ in }
    var onOktInfoWindowPlaceDetailsClicked: () -> Void = {}
    var onOktInfoWindowDismissed: () -> Void = {}
    var onLandscapesEvent: (LandscapesUiEvents) -> Void = { _ in }
    var onRouteStopClicked: (PlaceDetails) -> Void = { _ in }
    var onRoutePlanMarkerDragged: (Shared.Location, Shared.Location) -> Void = { _, _ in }
    var onRoutePlanMarkerClicked: (Shared.Location) -> Void = { _ in }
    var onMapClicked: () -> Void = {}
    let mapUiEffects: SkieSwiftFlow<MapUiEffects>
    var routePlannerDetent: RoutePlannerDetent = .expanded
    var routePlannerSheetHeight: CGFloat = Dimens.routePlannerDetentHeight
    var listSheetHeight: CGFloat = Dimens.oktDetentMinHeight
    /// Width the side panel covers past the leading safe area, 0 without a panel.
    var sidePanelInset: CGFloat = 0
    var zoomOutController: MapZoomOutController?

    @Environment(\.colorScheme) private var colorScheme

    var isDarkMode: Bool { colorScheme == .dark }
    private let viewportObserver = ViewportObserver()
    let strings = Strings()

    @State var cameraBearing: Double = 0
    @State var cameraZoom: Double = 0
    @State private var cameraCenter = CLLocationCoordinate2D()
    @State var isMapLandscape = false
    @State private var isDebugCameraPanelVisible = false
    @State private var isDraggingRoutePlanMarker = false
    @State private var lastRoutePlannerCamera: MapUiEffectsUpdateCamera?
    @State private var lastOfflineAreaDrawCamera: MapUiEffectsUpdateCamera?
    @State var hiddenBaseLabelLayerIds: [String]?

    @State var routePlannerMapInset = Dimens.routePlannerDetentHeight
    @State private var listSheetMapInset = Dimens.oktDetentMinHeight
    // The effects task's copy of the view keeps the inset it started with, so the camera reads this one
    @State private var sidePanelMapInset: CGFloat = 0

    // Panning turns the viewport idle and drops its padding while the camera keeps it, so it is tracked here
    @State var appliedCameraPadding = SwiftUI.EdgeInsets()

    @State var cameraFit: CameraFit?
    @State var viewport = Viewport.camera(
        center: MapConstants.shared.HUNGARY_CAMERA_POSITION.location.coordinate,
        zoom: MapConstants.shared.HUNGARY_CAMERA_POSITION.zoom,
        bearing: MapConstants.shared.HUNGARY_CAMERA_POSITION.bearing,
        pitch: MapConstants.shared.HUNGARY_CAMERA_POSITION.pitch
    )

    var body: some View {
        MapReader { proxy in
            ZStack(alignment: .topTrailing) {
                Map(viewport: $viewport) {
                    BaseLayerMapContent(baseLayer: uiState.mapUiState.baseLayer, isDarkMode: isDarkMode,
                                        tileScale: uiState.mapUiState.tileScale,
                                        offlineTileUrl: uiState.mapUiState.offlineBaseMapTileUrl)
                    mapInteractions
                    if let landscapes = uiState.mapUiState.landscapes {
                        LandscapesMapContent(strings: strings, landscapes: landscapes,
                                             isDarkMode: mapColorScheme == .dark, onEvent: onLandscapesEvent)
                    }
                    overlaysMapContent
                    if let highlight = offlineAreaHighlight {
                        OfflineAreaHighlightMapContent(highlight: highlight, colorScheme: mapColorScheme)
                    }
                    if let okt = uiState.mapUiState.okt {
                        OktMapContent(
                            strings: strings,
                            okt: okt, colorScheme: mapColorScheme,
                            onLineClicked: onOktLineClicked,
                            onMarkerClicked: onOktMarkerClicked,
                            onInfoWindowPlaceDetailsClicked: onOktInfoWindowPlaceDetailsClicked
                        )
                    }
                    PlaceMarkersMapContent(mapUiState: uiState.mapUiState, colorScheme: mapColorScheme,
                                           onRouteStopClicked: onRouteStopClicked)
                    if uiState.mapUiState.gpxLayerVisible, let gpxDetails = uiState.mapUiState.gpxDetails {
                        if uiState.mapUiState.gpxRouteVisible {
                            GpxRouteMapContent(gpxDetails: gpxDetails, colorScheme: mapColorScheme,
                                               slopeColorsVisible: uiState.mapUiState.gpxSlopeColorsVisible)
                        }
                        GpxWaypointsMapContent(
                            waypoints: gpxDetails.waypoints,
                            jelSymbol: gpxDetails.jelSymbol,
                            baseLayer: uiState.mapUiState.baseLayer,
                            colorScheme: mapColorScheme,
                            onWaypointClicked: onWaypointClicked
                        )
                        ForEvery(uiState.mapUiState.distanceInfoWindows, id: \.id) { info in
                            let waypointType = gpxDetails.waypoints
                                .first { $0.location.id == info.location.id }?.type
                            let iconScale = CGFloat(
                                waypointType == .intermediate
                                    ? SharedDimens.shared.GPX_WAYPOINT_MARKER_SCALE
                                    : SharedDimens.shared.GPX_EDGE_LOCATION_MARKER_SCALE
                            )
                            let markerHeight = (waypointType?.icon.toUIImage()?.size.height ?? 0) * iconScale
                            let offsetY = markerHeight / 2 + Dimens.infoWindowMarkerPadding
                            MapViewAnnotation(coordinate: info.location.coordinate) {
                                DistanceInfoWindowView(info: info)
                                    .onTapGesture {
                                        onDistanceInfoWindowDismissed()
                                    }
                            }
                            .variableAnchors([
                                ViewAnnotationAnchorConfig(anchor: .bottom, offsetY: offsetY)
                            ])
                            .allowOverlap(false)
                            .allowOverlapWithPuck(true)
                            .priority(Int(info.priority))
                            .ignoreCameraPadding(true)
                        }
                    }
                    if isRoutePlanVisible {
                        RoutePlanMapContent(
                            mapUiState: uiState.mapUiState, colorScheme: mapColorScheme,
                            onMarkerDragChanged: { isDraggingRoutePlanMarker = $0 },
                            onMarkerDropped: { dropRoutePlanMarker($0, from: $1, to: $2, map: proxy.map) },
                            onMarkerTapped: { onRoutePlanMarkerClicked($0.location) }
                        )
                    }
                    if uiState.myLocationState.permissionState == PermissionState.granted {
                        myLocationPuck
                    }
                }
                .mapStyle(uiState.mapUiState.baseLayer.mapStyle(isDarkMode: isDarkMode))
                .gestureOptions(GestureOptions(
                    panEnabled: !isDraggingRoutePlanMarker,
                    rotateEnabled: uiState.mapUiState.rotationEnabled
                ))
                .ornamentOptions(OrnamentOptions(
                    scaleBar: ScaleBarViewOptions(
                        position: .topLeft,
                        margins: .init(x: 16.0, y: 16.0),
                        visibility: .adaptive,
                        units: .metric
                    ),
                    // The built-in compass is hidden, we are using a custom one
                    compass: CompassViewOptions(visibility: .hidden),
                    logo: LogoViewOptions(
                        position: .topRight,
                        margins: .init(x: 40.0, y: 22.0)
                    ),
                    attributionButton: AttributionButtonOptions(
                        position: .topRight,
                        margins: .init(x: 0.0, y: 0.0)
                    )
                ))
                .onAppear {
                    viewportObserver.onFollowingDisabled = {
                        onFollowingDisabled()
                    }
                    proxy.viewport?.addStatusObserver(viewportObserver)
                }
                .onDisappear { proxy.viewport?.removeStatusObserver(viewportObserver) }
                .accessibilityIdentifier(TestTags.shared.MAP_MAPBOX)
                .task {
                    for await effect in mapUiEffects {
                        handleMapEffects(effect, proxy: proxy)
                    }
                }
                .task(id: proxy.map != nil) { await addJelStackImagesOnDemand(map: proxy.map) }
                .task(id: proxy.map != nil) {
                    // Retries once the map is created, otherwise the compass would never track the bearing.
                    guard let map = proxy.map else { return }
                    cameraBearing = map.cameraState.bearing
                    let bearingChanges = AsyncStream<Double> { continuation in
                        let cancelable = map.onCameraChanged.observe { event in
                            continuation.yield(event.cameraState.bearing)
                        }
                        continuation.onTermination = { _ in cancelable.cancel() }
                    }
                    for await newBearing in bearingChanges {
                        // Camera changes fire every frame; only a real rotation may re-render the map.
                        guard abs(newBearing - cameraBearing) >= MapConstants.shared.MAP_BEARING_EPSILON else {
                            continue
                        }
                        cameraBearing = newBearing
                    }
                }
                .task(id: proxy.map != nil) { zoomOutController?.map = proxy.map }
                .task(id: proxy.map != nil) {
                    guard let map = proxy.map else { return }
                    let cameraChanges = AsyncStream<CameraState> { continuation in
                        let cancelable = map.onCameraChanged.observe { event in
                            continuation.yield(event.cameraState)
                        }
                        continuation.onTermination = { _ in cancelable.cancel() }
                    }
                    for await state in cameraChanges {
                        onMapCameraChanged(state.cameraPosition)
                        let isZoomShown = isDebugCameraPanelVisible || FeatureFlags.shared.DEBUG_ZOOM_LEVEL_ENABLED
                        guard isZoomShown else { continue }
                        cameraZoom = state.zoom
                        cameraCenter = state.center
                    }
                }
                .onChange(of: isDebugCameraPanelVisible) { _, isVisible in
                    guard isVisible, let cameraState = proxy.map?.cameraState else { return }
                    cameraZoom = cameraState.zoom
                    cameraCenter = cameraState.center
                }
                .mapLabelScale(uiState.mapUiState.labelScale, map: proxy.map)
                .outdoorsDarkStyle(baseLayer: uiState.mapUiState.baseLayer, map: proxy.map)
                .task(id: [isBaseLabelsHidden, proxy.map != nil]) {
                    await syncBaseLabelsVisibility(proxy: proxy)
                }
                .task(id: uiState.myLocationState.permissionState == PermissionState.granted) {
                    // Waits for the first GPS fix, then stops. Auto-cancelled on disappear.
                    guard uiState.myLocationState.permissionState == PermissionState.granted,
                          let location = proxy.location else { return }
                    let locationChanges = AsyncStream<Void> { continuation in
                        let cancelable = location.onLocationChange.observe { _ in
                            continuation.yield(())
                        }
                        continuation.onTermination = { _ in
                            cancelable.cancel()
                        }
                    }
                    for await _ in locationChanges {
                        onMyLocationReceived()
                        break
                    }
                }
                .ignoresSafeArea()
                .onGeometryChange(for: CGSize.self) { $0.size } action: {
                    isMapLandscape = AdaptiveLayout.isLandscapeViewport(mapSize: $0)
                    refitCameraForLayout()
                }
                .onChange(of: sidePanelInset, initial: true) {
                    sidePanelMapInset = $1
                    refitCameraForLayout()
                }
                .onChange(of: routePlannerSheetHeight, initial: true) { routePlannerMapInset = $1 }
                .task(id: uiState.mapUiState.selectedRoutePlanStop == nil) { await refitAfterStopSelection() }
                .onChange(of: listSheetHeight, initial: true) { listSheetHeightChanged(from: $0, to: $1) }
                // An idle map only places a new view annotation on its next frame, so the pin would wait for a pan
                .onChange(of: placeMarkerLocations) { proxy.map?.triggerRepaint() }
                .onChange(of: routePlannerDetent) {
                    // A minimize can show the long-press hint, whose inset arrives a moment later than the detent.
                    // The task's copy of the view is stale by then, so it refits with the tracked inset
                    Task {
                        try? await Task.sleep(for: .milliseconds(50))
                        refitRoutePlannerCamera(inset: routePlannerMapInset)
                    }
                }

                compassOrnament
                altitudeOrnament
                debugZoomLevelOrnament
                debugCameraPanel
            }
            .animation(.stateChange, value: isCompassVisible)
        }
    }
}

extension MapView {
    @MapContentBuilder var mapInteractions: some MapContent {
        TapInteraction { _ in handleMapTap() }
        LongPressInteraction { context in
            // Holding a route plan marker starts its drag, which must not also drop a new stop
            if !isDraggingRoutePlanMarker { onMapLongClicked(context.coordinate.location) }
            return true
        }
        BaseMapPoiInteractions(baseLayer: uiState.mapUiState.baseLayer) { handlePoiTap($0) }
    }

    /// Light-only base maps keep light markers and lines, whatever the app theme is.
    var mapColorScheme: ColorScheme {
        uiState.mapUiState.baseLayer.isDarkMap(isDarkMode: isDarkMode) ? .dark : .light
    }

    // Mirrors the Mapbox compass: always shown while the live compass drives the bearing,
    // otherwise only once the camera is rotated away from north.
    var isCompassVisible: Bool {
        if case .followingLiveCompass = onEnum(of: uiState.myLocationState.myLocationStatus) {
            return true
        }
        return !isFacingNorth(cameraBearing)
    }

    var placeMarkerLocations: [Shared.Location] {
        uiState.mapUiState.routeStops.map(\.location) + [uiState.mapUiState.placeDetails?.location].compactMap { $0 }
    }

    var isRoutePlanVisible: Bool {
        uiState.mapUiState.routePlan != nil || !uiState.mapUiState.routePlanMarkers.isEmpty
    }

    @ViewBuilder
    var debugCameraPanel: some View {
        if FeatureFlags.shared.DEBUG_CAMERA_PANEL_ENABLED && !isDebugCameraPanelVisible {
            // DEBUG only: tapping the scale bar opens the debug camera panel
            Button(
                action: { isDebugCameraPanelVisible = true },
                label: {
                    Color.clear
                        .frame(width: 200, height: 32)
                        .contentShape(Rectangle())
                }
            )
            .buttonStyle(.plain)
            .accessibilityIdentifier(TestTags.shared.MAP_DEBUG_CAMERA_PANEL)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .padding(.leading, 16)
        }
        if FeatureFlags.shared.DEBUG_CAMERA_PANEL_ENABLED && isDebugCameraPanelVisible {
            MapCameraDebugOverlay(
                zoom: cameraZoom,
                center: cameraCenter,
                onMoveCamera: { position in
                    updateCamera(MapUiEffectsUpdateCamera(
                        target: CameraTargetCenter(
                            location: position.location,
                            zoom: KotlinDouble(value: position.zoom)
                        ),
                        bearing: KotlinDouble(value: position.bearing),
                        pitch: KotlinDouble(value: position.pitch),
                        contentPadding: nil,
                        animated: true,
                        durationMs: Int64(AnimationConstants.shared.MAP_CAMERA_ANIM_DURATION_S * 1000)
                    ))
                },
                onClose: { isDebugCameraPanelVisible = false }
            )
        }
    }

    func updateCamera(_ effect: MapUiEffectsUpdateCamera) {
        if effect.contentPadding == .mapRoutePlanner {
            lastRoutePlannerCamera = effect
        }
        lastOfflineAreaDrawCamera = effect.contentPadding == .mapOfflineAreaDraw ? effect : nil
        let targetPadding = cameraPadding(for: effect)
        let duration = Double(effect.durationMs) / 1000
        let animation: ViewportAnimation = targetPadding == appliedCameraPadding
            ? .default(maxDuration: duration)
            : .easeInOut(duration: duration)
        appliedCameraPadding = targetPadding
        let target = Viewport.target(
            for: effect,
            isLandscape: isMapLandscape,
            routePlannerSheetHeight: routePlannerMapInset,
            listSheetHeight: listSheetMapInset,
            sidePanelInset: sidePanelMapInset
        )
        cameraFit = effect.contentPadding != nil ? CameraFit(effect: effect, viewport: target) : nil
        withViewportAnimation(effect.animated ? animation : .default(maxDuration: 0)) {
            viewport = target
        }
    }

    private func cameraPadding(for effect: MapUiEffectsUpdateCamera) -> SwiftUI.EdgeInsets {
        effect.contentPadding?.edgeInsets(
            isLandscape: isMapLandscape,
            routePlannerSheetHeight: routePlannerMapInset,
            listSheetHeight: listSheetMapInset,
            sidePanelInset: sidePanelMapInset
        ) ?? SwiftUI.EdgeInsets()
    }

    func refitRoutePlannerCamera(inset: CGFloat? = nil) {
        guard uiState.mapUiState.routePlan != nil,
              let effect = lastRoutePlannerCamera else { return }
        routePlannerMapInset = inset ?? routePlannerSheetHeight
        updateCamera(effect)
    }
}

extension MapView {
    var offlineAreaHighlight: OfflineAreaHighlight? {
        (uiState.sheet as? Sheet.OfflineDownload)?.highlight ?? (uiState.sheet as? Sheet.OfflineAreaDraw)?.highlight
    }

    // The drawing panel is measured after the camera moved to the area: its frame is centered above the panel
    fileprivate func listSheetHeightChanged(from oldHeight: CGFloat, to height: CGFloat) {
        listSheetMapInset = height
        guard oldHeight == 0, height > 0, uiState.sheet is Sheet.OfflineAreaDraw,
              let effect = lastOfflineAreaDrawCamera else { return }
        updateCamera(effect)
    }
}
