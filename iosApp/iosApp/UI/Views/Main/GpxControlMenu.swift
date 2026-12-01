import Shared
import SwiftUI

struct GpxControlMenu: View {
    let strings: Strings
    var isRouteVisible: Bool = true
    var isAllDistancesVisible: Bool = false
    var isSlopeColorsAvailable: Bool = true
    var isSlopeColorsVisible: Bool = true
    var isReversible: Bool = true
    var onToggleLine: () -> Void = {}
    var onToggleDistances: () -> Void = {}
    var onToggleSlopeColors: () -> Void = {}
    var onReverseDirection: () -> Void = {}
    var onOverview: () -> Void = {}
    var onClear: () -> Void = {}

    @State private var isExpanded = false
    @State private var isRouteFabVisible = true
    @Namespace private var glassNamespace

    private let menuGlassID = "gpx_control_menu_glass"
    private let fabUnionID = "gpx_control_fab_union"

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            // Any interaction outside the panel (tap or scroll) collapses the menu
            Color.clear
                .ignoresSafeArea()
                .contentShape(Rectangle())
                .onTapGesture { collapse() }
                .simultaneousGesture(
                    DragGesture(minimumDistance: 10).onChanged { _ in collapse() }
                )
                .allowsHitTesting(isExpanded)
            menuGlass
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
    }

    @ViewBuilder
    private var menuGlass: some View {
        if #available(iOS 26.0, *) {
            GlassEffectContainer(spacing: 24) {
                if isExpanded {
                    gpxPanel
                        .glassEffect(in: RoundedRectangle(cornerRadius: 28, style: .continuous))
                        .glassEffectID(menuGlassID, in: glassNamespace)
                } else {
                    VStack {
                        if isRouteFabVisible {
                            routeVisibilityFab
                                .glassEffectUnion(id: fabUnionID, namespace: glassNamespace)
                        }
                        gpxControlFab
                            .glassEffectUnion(id: fabUnionID, namespace: glassNamespace)
                            .glassEffectID(menuGlassID, in: glassNamespace)
                    }
                }
            }
        } else {
            Group {
                if isExpanded {
                    gpxPanel
                        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
                } else {
                    GlassContainer {
                        VStack {
                            if isRouteFabVisible {
                                routeVisibilityFab
                                    .transition(.move(edge: .bottom).combined(with: .opacity))
                            }
                            gpxControlFab
                        }
                    }
                }
            }
        }
    }

    private var routeVisibilityFab: some View {
        Button {
            onToggleLine()
        } label: {
            Image(systemName: isRouteVisible ? "eye.slash" : "eye")
                .fontWeight(.bold)
                // The glass pill sizes to its widest icon; this matches the layers/location pill
                .frame(width: 22)
                .floatingButtonPadding(.top)
        }
        .glassButtonStyle()
        .accessibilityLabel(
            strings.get(
                id: isRouteVisible
                    ? SharedRes.strings().gpx_control_route_visibility_hide
                    : SharedRes.strings().gpx_control_route_visibility_show
            )
        )
        .accessibilityIdentifier(TestTags.shared.MAIN_FAB_GPX_TOGGLE_LINE_BUTTON)
    }

    private var gpxControlFab: some View {
        Button {
            expand()
        } label: {
            Image(systemName: "slider.horizontal.3")
                .fontWeight(.bold)
                .floatingButtonPadding(.bottom)
        }
        .glassButtonStyle()
        .accessibilityLabel(strings.get(id: SharedRes.strings().gpx_control_a11y_fab))
        .accessibilityIdentifier(TestTags.shared.MAIN_FAB_GPX_CONTROL_BUTTON)
    }

    private var gpxPanel: some View {
        GlassMenuPanel {
            GlassMenuRow(
                icon: "ruler",
                title: strings.get(
                    id: isAllDistancesVisible
                        ? SharedRes.strings().gpx_control_distances_hide
                        : SharedRes.strings().gpx_control_distances_show
                ),
                description: strings.get(id: SharedRes.strings().gpx_control_distances_title),
                action: onToggleDistances
            )
            .accessibilityIdentifier(TestTags.shared.MAIN_FAB_GPX_TOGGLE_DISTANCES_BUTTON)
            if isSlopeColorsAvailable {
                GlassMenuRow(
                    icon: "paintpalette",
                    title: strings.get(
                        id: isSlopeColorsVisible
                            ? SharedRes.strings().gpx_control_slope_colors_hide
                            : SharedRes.strings().gpx_control_slope_colors_show
                    ),
                    description: strings.get(id: SharedRes.strings().gpx_control_slope_colors_title),
                    action: onToggleSlopeColors
                )
                .accessibilityIdentifier(TestTags.shared.MAIN_FAB_GPX_TOGGLE_SLOPE_COLORS_BUTTON)
            }
            if isReversible {
                GlassMenuRow(
                    icon: "arrow.left.arrow.right",
                    title: strings.get(id: SharedRes.strings().gpx_control_direction_reverse),
                    description: strings.get(id: SharedRes.strings().gpx_control_direction_title),
                    action: onReverseDirection
                )
                .accessibilityIdentifier(TestTags.shared.MAIN_FAB_GPX_REVERSE_DIRECTION_BUTTON)
            }
            GlassMenuRow(
                icon: "rectangle.expand.diagonal",
                title: strings.get(id: SharedRes.strings().gpx_control_overview_desc),
                description: strings.get(id: SharedRes.strings().gpx_control_overview_title),
                action: onOverview
            )
            .accessibilityIdentifier(TestTags.shared.MAIN_FAB_GPX_OVERVIEW_BUTTON)
            GlassMenuRow(
                icon: "xmark",
                title: strings.get(id: SharedRes.strings().gpx_control_clear_title),
                description: strings.get(id: SharedRes.strings().gpx_control_clear_desc),
                isDestructive: true,
                action: onClear
            )
            .accessibilityIdentifier(TestTags.shared.MAIN_FAB_GPX_CLEAR_BUTTON)
        }
    }

    private func expand() {
        withAnimation(.menuExpand) {
            isExpanded = true
            isRouteFabVisible = false
        }
    }

    private func collapse() {
        guard isExpanded else { return }
        withAnimation(.menuExpand) {
            isExpanded = false
        } completion: {
            guard !isExpanded else { return }
            withAnimation(.fabReveal) { isRouteFabVisible = true }
        }
    }
}
