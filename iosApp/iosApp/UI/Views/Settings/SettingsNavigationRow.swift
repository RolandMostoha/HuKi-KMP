import Shared
import SwiftUI

struct SettingsNavigationRow: View {
    let title: String
    let description: String
    let icon: SettingsRowIcon
    let testTag: String
    let onClick: () -> Void

    private let primary = Color(SharedRes.colors().primary.getUIColor())

    var body: some View {
        Button(
            action: onClick,
            label: {
                HStack(spacing: 12) {
                    iconView
                        .frame(width: 30, height: 30)
                        .accessibilityHidden(true)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(title)
                            .fontWeight(.medium)
                        Text(description)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                    Image(systemName: "chevron.forward")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
        )
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier(testTag)
    }

    @ViewBuilder
    private var iconView: some View {
        Group {
            switch icon {
            case .system(let name):
                Image(systemName: name)
                    .font(.body.weight(.semibold))
            case .template(let image):
                Image(uiImage: image.withRenderingMode(.alwaysTemplate))
                    .resizable()
                    .scaledToFit()
                    .padding(5)
            }
        }
        .foregroundStyle(.white)
        .frame(width: 30, height: 30)
        .background(primary, in: RoundedRectangle(cornerRadius: 7, style: .continuous))
    }
}

enum SettingsRowIcon {
    case system(String)
    case template(UIImage)
}

#Preview {
    Form {
        Section("Map display") {
            SettingsNavigationRow(
                title: "Layer settings",
                description: "Size of labels, trails and maps",
                icon: .system("textformat.size"),
                testTag: "",
                onClick: {}
            )
        }
    }
}
