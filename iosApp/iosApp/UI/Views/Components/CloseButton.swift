import Shared
import SwiftUI

struct CloseButton: View {
    let action: () -> Void
    var accessibilityIdentifier: String?
    var iconSize: CGFloat?

    private let strings = Strings()

    var body: some View {
        GlassIconButton(
            systemName: "xmark",
            accessibilityLabel: strings.get(id: SharedRes.strings().a11y_close),
            accessibilityIdentifier: accessibilityIdentifier,
            iconSize: iconSize,
            action: action
        )
    }
}

/// The close button of a sheet's toolbar.
struct ToolbarCloseButton: View {
    let accessibilityLabel: String
    let accessibilityIdentifier: String
    let action: () -> Void

    var body: some View {
        if #available(iOS 26, *) {
            Button(role: .close, action: action)
                .accessibilityIdentifier(accessibilityIdentifier)
        } else {
            Button(action: action) {
                Image(systemName: "xmark")
            }
            .accessibilityLabel(accessibilityLabel)
            .accessibilityIdentifier(accessibilityIdentifier)
        }
    }
}

#Preview {
    ZStack {
        LinearGradient(colors: [.green.opacity(0.35), .mint.opacity(0.15)], startPoint: .top, endPoint: .bottom)
        CloseButton(action: {})
    }
    .ignoresSafeArea()
}
