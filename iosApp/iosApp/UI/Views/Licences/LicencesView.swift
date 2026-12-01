import Shared
import SwiftUI

enum LicencesRoute: Hashable {
    case licences
}

struct LicencesView: View {
    let onLocationIqClicked: () -> Void

    @Environment(\.dismiss) private var dismiss
    @StateObject private var holder = ViewModelHolder(KoinViewModelProvider.shared.getLicencesViewModel)
    private var viewModel: LicencesViewModel { holder.viewModel }

    private let strings = Strings()
    private let primary = Color(SharedRes.colors().primary.getUIColor())

    var body: some View {
        List {
            Section {
                ForEach(Licence.allCases, id: \.self) { licence in
                    row(licence)
                }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle(strings.get(id: SharedRes.strings().licences_title))
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(
                    action: { dismiss() },
                    label: {
                        Label(strings.get(id: SharedRes.strings().licences_a11y_back), systemImage: "chevron.backward")
                            .fontWeight(.semibold)
                            .foregroundStyle(.primary)
                    }
                )
                .labelStyle(.iconOnly)
                .accessibilityIdentifier(TestTags.shared.LICENCES_BACK_BUTTON)
            }
        }
        .accessibilityIdentifier(TestTags.shared.LICENCES_SCREEN_ROOT)
        .task {
            viewModel.onEvent(event: LicencesUiEventsScreenViewed.shared)
        }
        .task {
            for await effect in viewModel.licencesUiEffects {
                handleEffect(effect)
            }
        }
    }

    private func row(_ licence: Licence) -> some View {
        Button(
            action: { viewModel.onEvent(event: LicencesUiEventsLicenceClicked(licence: licence)) },
            label: {
                HStack(spacing: 16) {
                    icon
                    VStack(alignment: .leading, spacing: 2) {
                        Text(licence.title)
                            .font(.body)
                            .foregroundStyle(.primary)
                        Text(strings.get(id: licence.usage))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Text(licence.displayUrl)
                            .font(.caption)
                            .foregroundStyle(primary)
                    }
                    Spacer(minLength: 0)
                }
                .contentShape(Rectangle())
            }
        )
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isLink)
        .accessibilityIdentifier(TestTags.shared.licenceRow(licence: licence.name))
    }

    private var icon: some View {
        Image(systemName: "link")
            .font(.body.weight(.semibold))
            .foregroundStyle(.primary)
            .frame(width: 40, height: 40)
            .background(Color(.systemGray5), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }

    private func handleEffect(_ effect: LicencesUiEffects) {
        switch onEnum(of: effect) {
        case .openUrl(let openUrl):
            if let url = URL(string: openUrl.url) {
                UIApplication.shared.open(url)
            }
        case .navigateToLocationIq:
            onLocationIqClicked()
        }
    }
}

#Preview {
    NavigationStack {
        LicencesView(onLocationIqClicked: {})
    }
}
