import Shared
import SwiftUI

struct PrimaryButton: View {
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
        }
        .glassProminentButtonStyle()
        .tint(SwiftUI.Color(SharedRes.colors().primary.getUIColor()))
    }
}

#Preview {
    PrimaryButton(
        icon: .system("location.north.fill"),
        title: "Show on map",
        action: {}
    )
    .padding()
}

#Preview("Small") {
    PrimaryButton(
        icon: .system("map.fill"),
        title: "Show on map",
        size: .small,
        action: {}
    )
    .padding()
}

#Preview("Inline icon") {
    HStack(spacing: 12) {
        PrimaryButton(icon: .system("arrow.clockwise"), title: "Regenerate", iconPlacement: .inline, action: {})
        PrimaryButton(icon: .system("square.and.arrow.down.fill"), title: "Save", iconPlacement: .inline, action: {})
    }
    .padding()
}

#Preview("No icon, disabled") {
    PrimaryButton(title: "Download", action: {})
        .disabled(true)
        .padding()
}
