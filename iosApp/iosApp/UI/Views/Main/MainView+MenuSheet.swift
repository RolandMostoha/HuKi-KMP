import Shared
import SwiftUI

/// The Menu's form sheet on wide windows, with its own navigation inside.
struct MenuSheetNavigation {
    var isPresented = false
    var path = NavigationPath()
    /// Runs once the sheet is gone, as another sheet cannot be presented while it is still dismissing.
    var afterDismiss: (() -> Void)?
}

extension MainView {
    /// The Menu opens in a form sheet on wide windows and as a full-screen page on narrow ones.
    func openMenu() {
        guard layoutMode.usesSidePanel else {
            navigationPath.append(MenuRoute.menu)
            return
        }
        menuSheet.path = NavigationPath()
        menuSheet.isPresented = true
    }

    func menuSheetContent() -> some View {
        NavigationStack(path: $menuSheet.path) {
            menuSheetRoot
                .navigationDestination(for: SettingsRoute.self) { _ in
                    SettingsView(
                        onMapLabelScaleClicked: {
                            closeMenuSheet { viewModel.onEvent(event: MapScaleUiEventsMapLabelScaleClicked.shared) }
                        },
                        onHikingLayerSettingsClicked: {
                            closeMenuSheet {
                                viewModel.onEvent(event: MapScaleUiEventsHikingLayerSettingsClicked.shared)
                            }
                        }
                    )
                }
                .navigationDestination(for: QuickGuideRoute.self) { _ in
                    QuickGuideView()
                }
                .navigationDestination(for: GpxGuideRoute.self) { _ in
                    GpxGuideView()
                }
                .navigationDestination(for: TrailSymbolsGuideRoute.self) { _ in
                    TrailSymbolsGuideView()
                }
                .navigationDestination(for: LicencesRoute.self) { _ in
                    LicencesView(onLocationIqClicked: { menuSheet.path.append(LocationIqRoute.locationIq) })
                }
                .navigationDestination(for: LocationIqRoute.self) { _ in
                    LocationIqView()
                }
                .navigationDestination(for: SupportRoute.self) { _ in
                    SupportView()
                }
                .navigationDestination(for: OfflineAreasRoute.self) { _ in
                    menuSheetOfflineAreas
                }
                .navigationDestination(for: OfflineGuideRoute.self) { route in
                    OfflineGuideView(
                        onGpxCollectionClicked: { closeMenuSheet { openList(.gpxCollection) } },
                        onOfflineAreasClicked: { openOfflineAreas(from: route, path: &menuSheet.path) }
                    )
                }
        }
        .frame(idealWidth: Dimens.menuSheetSize.width, idealHeight: Dimens.menuSheetSize.height)
        .presentationSizing(.form.fitted(horizontal: true, vertical: true))
    }

    private var menuSheetOfflineAreas: some View {
        OfflineAreasView(
            onOpenArea: { uri in
                closeMenuSheet { viewModel.onEvent(event: GpxUiEventsGpxOfflineAreaOpened(uri: uri)) }
            },
            onOpenManualArea: { name, sourceReference in
                closeMenuSheet {
                    viewModel.onEvent(event: OfflineAreaUiEventsManualOfflineAreaOpened(
                        name: name,
                        sourceReference: sourceReference
                    ))
                }
            },
            onDrawArea: {
                closeMenuSheet {
                    viewModel.onEvent(event: OfflineAreaUiEventsOfflineAreaDrawClicked.shared)
                }
            },
            onOpenGuide: { menuSheet.path.append(OfflineGuideRoute.offlineGuideFromOfflineAreas) }
        )
    }

    func onMenuSheetDismissed() {
        let action = menuSheet.afterDismiss
        menuSheet.afterDismiss = nil
        action?()
    }

    private var menuSheetRoot: some View {
        MenuView(
            onSettingsClicked: { menuSheet.path.append(SettingsRoute.settings) },
            onRoutePlannerClicked: {
                closeMenuSheet { viewModel.onEvent(event: MainUiEventsRoutePlannerClicked.shared) }
            },
            onRoundTripWizardClicked: {
                closeMenuSheet { viewModel.onEvent(event: MainUiEventsRoundTripWizardClicked.shared) }
            },
            onAiRoutePlannerClicked: {
                closeMenuSheet { viewModel.onEvent(event: AiRoutePlannerUiEventsAiRoutePlannerClicked.shared) }
            },
            onDiscoverClicked: { closeMenuSheet { viewModel.onEvent(event: MainUiEventsDiscoverClicked.shared) } },
            onGpxCollectionClicked: { closeMenuSheet { openList(.gpxCollection) } },
            onOfflineAreasClicked: { menuSheet.path.append(OfflineAreasRoute.offlineAreas) },
            onGpxGuideClicked: { menuSheet.path.append(GpxGuideRoute.gpxGuide) },
            onOfflineGuideClicked: { menuSheet.path.append(OfflineGuideRoute.offlineGuide) },
            onTrailSymbolsGuideClicked: { menuSheet.path.append(TrailSymbolsGuideRoute.trailSymbolsGuide) },
            onQuickGuideClicked: { menuSheet.path.append(QuickGuideRoute.quickGuide) },
            onPlaceHistoryClicked: { closeMenuSheet { openList(.placeHistory) } },
            onLicencesClicked: { menuSheet.path.append(LicencesRoute.licences) },
            onSupportClicked: { menuSheet.path.append(SupportRoute.support) },
            onClose: { closeMenuSheet() }
        )
    }

    private func closeMenuSheet(then action: (() -> Void)? = nil) {
        menuSheet.afterDismiss = action
        menuSheet.isPresented = false
    }
}
