import Shared
import SwiftUI

enum MenuRoute: Hashable {
    case menu
}

struct MenuView: View {
    let onSettingsClicked: () -> Void
    let onRoutePlannerClicked: () -> Void
    let onRoundTripWizardClicked: () -> Void
    let onAiRoutePlannerClicked: () -> Void
    let onDiscoverClicked: () -> Void
    let onGpxCollectionClicked: () -> Void
    let onOfflineAreasClicked: () -> Void
    let onGpxGuideClicked: () -> Void
    let onOfflineGuideClicked: () -> Void
    let onTrailSymbolsGuideClicked: () -> Void
    let onQuickGuideClicked: () -> Void
    let onPlaceHistoryClicked: () -> Void
    let onLicencesClicked: () -> Void
    let onSupportClicked: () -> Void
    /// Set when the Menu is a sheet's root, which has no page to go back to.
    var onClose: (() -> Void)?

    @StateObject private var holder = ViewModelHolder(KoinViewModelProvider.shared.getMenuViewModel)
    var viewModel: MenuViewModel { holder.viewModel }
    @Environment(\.dismiss) private var dismiss

    let strings = Strings()
    private static let res = SharedRes.strings()

    let primary = Color(SharedRes.colors().primary.getUIColor())
    let onPrimary = Color(SharedRes.colors().onPrimary.getUIColor())
    let secondary = Color(SharedRes.colors().secondary.getUIColor())
    let onSecondary = Color(SharedRes.colors().onSecondary.getUIColor())

    var body: some View {
        Observing(viewModel.uiState) { uiState in
            ScrollView {
                VStack(spacing: 0) {
                    hero(versionName: uiState.versionName)
                    Spacer().frame(height: 10)
                    if let supporterAnimal = uiState.supporterAnimal {
                        supporterSection(animal: supporterAnimal)
                    } else {
                        supportSection
                    }
                    mainFeaturesSection
                    guidesSection
                    contactSection
                    legalSection
                }
                .padding(.bottom, 24)
                .readableWidth()
            }
            .background(Color(.systemGray6))
            .accessibilityIdentifier(TestTags.shared.MENU_SCREEN_ROOT)
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(
                        action: { viewModel.onEvent(event: MenuUiEventsBackClicked.shared) },
                        label: {
                            Label(
                                strings.get(id: onClose == nil ? Self.res.menu_a11y_back : Self.res.a11y_close),
                                systemImage: onClose == nil ? "chevron.backward" : "xmark"
                            )
                            .fontWeight(.semibold)
                            .foregroundStyle(.primary)
                        }
                    )
                    .labelStyle(.iconOnly)
                    .accessibilityIdentifier(TestTags.shared.MENU_BACK_BUTTON)
                }
            }
            .task {
                viewModel.onEvent(event: MenuUiEventsScreenViewed.shared)
            }
            .task {
                for await effect in viewModel.menuUiEffects {
                    handleEffect(effect)
                }
            }
        }
    }

    private func hero(versionName: String) -> some View {
        VStack(spacing: 0) {
            Image(uiImage: SharedRes.images().ic_app_icon_ios.toUIImage()!)
                .resizable()
                .scaledToFit()
                .frame(width: 96, height: 96)
                .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                .shadow(color: .black.opacity(0.15), radius: 6, x: 0, y: 3)
                .accessibilityIdentifier(TestTags.shared.MENU_APP_ICON)
            Text(strings.get(id: SharedRes.strings().menu_app_name))
                .font(.title.weight(.semibold))
                .padding(.top, 16)
            Text(strings.get(id: SharedRes.strings().menu_app_description))
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .padding(.top, 2)
            versionPill(versionName: versionName)
                .padding(.top, 10)
        }
        .frame(maxWidth: .infinity)
        .padding(.top, 8)
        .padding(.bottom, 16)
    }

    private func versionPill(versionName: String) -> some View {
        HStack(spacing: 6) {
            Circle()
                .fill(primary)
                .frame(width: 6, height: 6)
            Text(strings.get(id: SharedRes.strings().menu_version_pattern_ios, args: [versionName]))
                .font(.caption.weight(.semibold))
                .foregroundStyle(primary)
        }
        .padding(.horizontal, 13)
        .padding(.vertical, 6)
        .background(primary.opacity(0.15), in: .capsule)
        .accessibilityIdentifier(TestTags.shared.MENU_VERSION)
    }
}

private extension MenuView {
    func handleEffect(_ effect: MenuUiEffects) {
        switch onEnum(of: effect) {
        case .openUrl(let openUrl):
            openExternalUrl(strings.get(id: openUrl.urlRes))
        case .sendEmail(let sendEmail):
            EmailNavigator.composeEmail(
                to: strings.get(id: sendEmail.emailRes),
                subject: strings.get(id: SharedRes.strings().menu_email_subject_ios)
            )
        default:
            navigationAction(for: effect)?()
        }
    }

    func navigationAction(for effect: MenuUiEffects) -> (() -> Void)? {
        switch onEnum(of: effect) {
        case .navigateBack: return onClose ?? { dismiss() }
        case .navigateToSettings: return onSettingsClicked
        case .navigateToGpxGuide: return onGpxGuideClicked
        case .navigateToTrailSymbolsGuide: return onTrailSymbolsGuideClicked
        case .navigateToQuickGuide: return onQuickGuideClicked
        case .navigateToLicences: return onLicencesClicked
        case .navigateToSupport: return onSupportClicked
        case .openUrl, .sendEmail: return nil
        default: return featureNavigationAction(for: effect)
        }
    }

    func featureNavigationAction(for effect: MenuUiEffects) -> (() -> Void)? {
        switch onEnum(of: effect) {
        case .navigateToRoutePlanner: return onRoutePlannerClicked
        case .navigateToRoundTripWizard: return onRoundTripWizardClicked
        case .navigateToAiRoutePlanner: return onAiRoutePlannerClicked
        case .navigateToDiscover: return onDiscoverClicked
        case .navigateToPlaceHistory: return onPlaceHistoryClicked
        case .navigateToGpxCollection: return onGpxCollectionClicked
        case .navigateToOfflineAreas: return onOfflineAreasClicked
        case .navigateToOfflineGuide: return onOfflineGuideClicked
        default: return nil
        }
    }

    func openExternalUrl(_ urlString: String) {
        if let url = URL(string: urlString) {
            UIApplication.shared.open(url)
        }
    }
}
