import Shared
import SwiftUI

struct SettingsActionRow: View {
    let title: String
    let description: String
    let systemImage: String
    var role: ButtonRole?
    let testTag: String
    let onClick: () -> Void

    private let primary = Color(SharedRes.colors().primary.getUIColor())

    var body: some View {
        Button(
            action: onClick,
            label: {
                HStack(spacing: 12) {
                    Image(systemName: systemImage)
                        .font(.body.weight(.semibold))
                        .foregroundStyle(.white)
                        .frame(width: 30, height: 30)
                        .background(
                            role == .destructive ? .red : primary,
                            in: RoundedRectangle(cornerRadius: 7, style: .continuous)
                        )
                        .accessibilityHidden(true)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(title)
                            .fontWeight(.medium)
                        Text(description)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                }
                .contentShape(Rectangle())
            }
        )
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .accessibilityIdentifier(testTag)
    }
}

#Preview {
    Form {
        Section("Storage") {
            SettingsActionRow(
                title: "Clear map cache",
                description: "Deletes the automatically saved map tiles",
                systemImage: "eraser",
                role: .destructive,
                testTag: "",
                onClick: {}
            )
        }
    }
}
