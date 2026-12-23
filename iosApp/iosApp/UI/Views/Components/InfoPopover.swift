import Shared
import SwiftUI

extension View {
    /// A popover with a title, an explanation and an optional link or button, kept a popover on iPhone too.
    func infoPopover<Action: View>(
        isPresented: Binding<Bool>,
        title: String,
        text: String,
        icon: UIImage? = nil,
        accessibilityIdentifier: String? = nil,
        @ViewBuilder action: () -> Action = { EmptyView() }
    ) -> some View {
        let action = action()
        return popover(isPresented: isPresented) {
            InfoPopoverContent(
                title: title,
                text: text,
                icon: icon,
                accessibilityIdentifier: accessibilityIdentifier,
                action: action
            )
            .presentationCompactAdaptation(.popover)
        }
    }
}

private struct InfoPopoverContent<Action: View>: View {
    let title: String
    let text: String
    let icon: UIImage?
    let accessibilityIdentifier: String?
    let action: Action

    var body: some View {
        let content = VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 10) {
                if let icon {
                    Image(uiImage: icon)
                        .resizable()
                        .scaledToFit()
                        .frame(width: 36, height: 30)
                        .accessibilityHidden(true)
                }
                Text(title)
                    .font(.headline)
            }
            Text(text)
                .font(.subheadline)
                .foregroundStyle(.secondary)
            action
                .font(.subheadline.weight(.semibold))
                .tint(Color(SharedRes.colors().primary.getUIColor()))
        }
        // Beside a leading anchor the arrow takes width, so the content narrows instead of running into the edge
        .frame(idealWidth: 300, maxWidth: 300, alignment: .leading)
        .padding(.horizontal, 20)
        .padding(.vertical, 20)
        .fixedSize(horizontal: false, vertical: true)
        if let accessibilityIdentifier {
            content
                .accessibilityElement(children: .contain)
                .accessibilityIdentifier(accessibilityIdentifier)
        } else {
            content
        }
    }
}

#Preview {
    Text("Anchor")
        .infoPopover(
            isPresented: .constant(true),
            title: "Triangle",
            text: "High point, hilltop, peak, natural viewpoint."
        ) {
            Button("Trail Symbols") {}
        }
}
