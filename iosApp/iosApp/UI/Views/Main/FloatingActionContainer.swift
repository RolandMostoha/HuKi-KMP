import Shared
import SwiftUI
import UIKit

struct FloatingActionContainer: View {
    let strings: Strings
    let uiState: MainUiState
    let mainActionGlassID: String
    let mainActionGlassNamespace: Namespace.ID
    /// True while the side panel shows a page with no sheet behind it, which hides the controls like a sheet does.
    var isMapCovered = false
    /// Raises the FABs above a camera in the bottom-trailing corner.
    var fabBottomLift: CGFloat = 0
    let onLayersClicked: () -> Void
    let onDiscoverClicked: () -> Void
    let onMyLocationClicked: () -> Void
    let onMyLocationLongClicked: () -> Void
    let onZoomInClicked: () -> Void
    let onZoomOutClicked: () -> Void
    let onSearchTap: () -> Void
    let onMenuClick: () -> Void
    let onSupportClick: () -> Void

    @Environment(\.layoutMode) private var layoutMode

    private var isWideLayout: Bool { layoutMode.isWide }

    var body: some View {
        Group {
            if isWideLayout {
                HStack(alignment: .bottom, spacing: 16) {
                    VStack(alignment: .leading, spacing: 20) {
                        discoverFab
                        searchBar
                    }
                    Spacer(minLength: 0)
                    fabControls
                        .padding(.bottom, fabBottomLift)
                }
            } else {
                VStack(spacing: 20) {
                    HStack(alignment: .bottom) {
                        discoverFab
                        Spacer()
                        fabControls
                    }
                    searchBar
                }
                .padding(.horizontal, 6)
            }
        }
        .animation(.stateChange, value: uiState.sheet)
        .animation(.stateChange, value: isMapCovered)
        .animation(.stateChange, value: uiState.isSearchBarVisible)
        .animation(.stateChange, value: uiState.isZoomControlsVisible)
    }

    @ViewBuilder
    private var fabControls: some View {
        if isMapUncovered {
            VStack(alignment: .trailing, spacing: 16) {
                if uiState.isZoomControlsVisible {
                    MapZoomControls(
                        strings: strings,
                        onZoomInClicked: onZoomInClicked,
                        onZoomOutClicked: onZoomOutClicked
                    )
                    .transition(.scale.combined(with: .opacity))
                }
                fabColumn
            }
            .transition(.move(edge: .trailing).combined(with: .opacity))
        }
    }

    private var isDiscoverFabVisible: Bool {
        isMapUncovered && uiState.isSearchBarVisible
    }

    private var isMapUncovered: Bool {
        uiState.sheet == nil && !isMapCovered
    }

    @ViewBuilder
    private var discoverFab: some View {
        if isDiscoverFabVisible {
            VStack {
                Button(action: onDiscoverClicked) {
                    Image(systemName: "backpack.fill")
                        .fontWeight(.bold)
                        .frame(width: Dimens.discoverFabSize, height: Dimens.discoverFabSize)
                        .contentShape(Circle())
                }
                .buttonStyle(.plain)
                .glassBackground(.regular, in: Circle(), interactive: true)
                .accessibilityIdentifier(TestTags.shared.MAIN_FAB_DISCOVER_BUTTON)
                .accessibilityLabel(strings.get(id: SharedRes.strings().discover_a11y_fab))
            }
            .transition(.move(edge: .leading).combined(with: .opacity))
        }
    }

    @ViewBuilder
    private var searchBar: some View {
        if isMapUncovered && uiState.isSearchBarVisible {
            SearchBarView(
                strings: strings,
                supporterAnimal: uiState.supporterAnimal,
                onSupportClick: onSupportClick,
                onSearchTap: onSearchTap,
                onMenuClick: onMenuClick
            )
            .frame(maxWidth: isWideLayout ? AdaptiveLayout.searchBarMaxWidth : .infinity, alignment: .leading)
            .transition(.move(edge: .bottom).combined(with: .opacity))
        }
    }

    @ViewBuilder
    private var fabColumn: some View {
        GlassContainer {
                VStack {
                    Button(action: {
                        onLayersClicked()
                    }, label: {
                        Group {
                            if uiState.isGpxLoading || uiState.isOktLoading {
                                ProgressView()
                            } else {
                                Image(systemName: "map.fill")
                                    .fontWeight(.bold)
                            }
                        }
                        .floatingButtonPadding(.top)
                    })
                    .glassButtonStyle()
                    .glassUnion(id: mainActionGlassID, namespace: mainActionGlassNamespace)
                    .disabled(uiState.isGpxLoading || uiState.isOktLoading)
                    .accessibilityLabel(strings.get(id: SharedRes.strings().layers_a11y_fab))
                    Button(action: {
                        onMyLocationClicked()
                    }, label: {
                        Group {
                            if uiState.isMyLocationLoading {
                                ProgressView()
                                    .tint(Color(SharedRes.colors().primary.getUIColor()))
                            } else {
                                let imageSystemName = switch onEnum(of: uiState.myLocationState.myLocationStatus) {
                                case .default, .notAvailable:
                                    "location.north"
                                case .following:
                                    "location.fill"
                                case .followingLiveCompass:
                                    "location.north.line.fill"
                                }
                                Image(systemName: imageSystemName)
                                    .fontWeight(.bold)
                                    .foregroundColor(Color(SharedRes.colors().primary.getUIColor()))
                            }
                        }
                        .floatingButtonPadding(.bottom)
                    })
                    .glassButtonStyle()
                    .glassUnion(id: mainActionGlassID, namespace: mainActionGlassNamespace)
                    .disabled(uiState.isMyLocationLoading)
                    .highPriorityGesture(
                        LongPressGesture().onEnded { _ in
                            guard !uiState.isMyLocationLoading else { return }
                            UIImpactFeedbackGenerator(style: .medium).impactOccurred()
                            onMyLocationLongClicked()
                        }
                    )
                    .accessibilityIdentifier(TestTags.shared.MAIN_FAB_MY_LOCATION_BUTTON)
                    .accessibilityLabel(strings.get(id: uiState.myLocationState.myLocationStatus.a11yId))
            }
        }
    }
}
