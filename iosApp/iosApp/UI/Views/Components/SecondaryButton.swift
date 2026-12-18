import Shared
import SwiftUI

struct SecondaryButton: View {
    var icon: Shared.ImageResource?
    let title: String
    var size: ButtonSize = .regular
    var iconPlacement: ButtonIconPlacement = .leading
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            ButtonLabel(icon: icon, title: title, size: size, iconPlacement: iconPlacement)
                .padding(.horizontal, 8)
                .padding(.vertical, size.verticalPadding)
                .foregroundStyle(SwiftUI.Color(SharedRes.colors().primary.getUIColor()))
        }
        .glassButtonStyle()
    }
}

#Preview {
    SecondaryButton(
        icon: .system("map.fill"),
        title: "Show on map",
        action: {}
    )
    .padding()
}

#Preview("Small") {
    SecondaryButton(
        icon: .system("map.fill"),
        title: "Show on map",
        size: .small,
        action: {}
    )
    .padding()
}

#Preview("Inline icon") {
    HStack(spacing: 12) {
        SecondaryButton(icon: .system("arrow.clockwise"), title: "Regenerate", iconPlacement: .inline, action: {})
        SecondaryButton(icon: .system("square.and.arrow.down.fill"), title: "Save", iconPlacement: .inline, action: {})
    }
    .padding()
}
