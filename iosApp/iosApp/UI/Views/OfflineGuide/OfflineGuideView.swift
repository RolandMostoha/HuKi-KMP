import Shared
import SwiftUI

enum OfflineGuideRoute: Hashable {
    case offlineGuide
    /// Opened from Offline areas, where the guide's own link to them goes back instead of opening them again.
    case offlineGuideFromOfflineAreas
}

struct OfflineGuideView: View {
    let onGpxCollectionClicked: () -> Void
    let onOfflineAreasClicked: () -> Void

    @Environment(\.dismiss) private var dismiss
    @StateObject private var holder = ViewModelHolder(KoinViewModelProvider.shared.getOfflineGuideViewModel)
    private var viewModel: OfflineGuideViewModel { holder.viewModel }

    private let strings = Strings()

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                OfflineGuideOverviewSections(strings: strings)
                OfflineGuideReferenceSections(strings: strings)
                OfflineGuideDownloadSection(
                    strings: strings,
                    onGpxCollectionClicked: onGpxCollectionClicked,
                    onOfflineAreasClicked: onOfflineAreasClicked
                )
            }
            .padding(.top, 8)
            .padding(.bottom, 24)
            .readableWidth()
        }
        .background(Color(.systemGroupedBackground))
        .task {
            viewModel.onEvent(event: OfflineGuideUiEventsScreenViewed.shared)
        }
        .accessibilityIdentifier(TestTags.shared.OFFLINE_GUIDE_SCREEN_ROOT)
        .navigationTitle(strings.get(id: SharedRes.strings().offline_guide_title))
        .navigationBarTitleDisplayMode(.large)
        .navigationBarBackButtonHidden(true)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) { backButton }
        }
    }

    private var backButton: some View {
        Button(
            action: { dismiss() },
            label: {
                Label(
                    strings.get(id: SharedRes.strings().offline_guide_a11y_back),
                    systemImage: "chevron.backward"
                )
                .fontWeight(.semibold)
                .foregroundStyle(.primary)
            }
        )
        .labelStyle(.iconOnly)
        .accessibilityIdentifier(TestTags.shared.OFFLINE_GUIDE_BACK_BUTTON)
    }
}

#Preview {
    NavigationStack {
        OfflineGuideView(onGpxCollectionClicked: {}, onOfflineAreasClicked: {})
    }
}

#Preview("Dark") {
    NavigationStack {
        OfflineGuideView(onGpxCollectionClicked: {}, onOfflineAreasClicked: {})
    }
    .preferredColorScheme(.dark)
}
