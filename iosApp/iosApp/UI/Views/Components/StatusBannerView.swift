import Shared
import SwiftUI

/// A banner at the top of the map that never blocks it: it closes with its button or an upward swipe.
struct StatusBannerView: View {
    struct Action {
        let title: String
        let accessibilityIdentifier: String
        let onTap: () -> Void
    }

    let strings: Strings
    let systemImage: String
    let title: String
    let subtitle: String
    let closeAccessibilityIdentifier: String
    let onClose: () -> Void
    var onTap: (() -> Void)?
    var tapAccessibilityHint: String?
    var action: Action?
    var type: StatusBannerType = .neutral

    @GestureState private var dragOffset: CGFloat = 0

    private let cornerRadius: CGFloat = 26
    private let dismissDistance: CGFloat = 32

    var body: some View {
        VStack(alignment: .trailing, spacing: 8) {
            HStack(spacing: 12) {
                Button {
                    onTap?()
                } label: {
                    header
                }
                .buttonStyle(.plain)
                .disabled(onTap == nil)
                .accessibilityHint(tapAccessibilityHint ?? "")
                closeButton
            }
            if let action {
                actionButton(action)
            }
        }
        .foregroundStyle(.white)
        .padding(.leading, 12)
        .padding(.trailing, 10)
        .padding(.vertical, 12)
        .darkGlassBackground(cornerRadius: cornerRadius)
        .offset(y: min(dragOffset, 0))
        .animation(.interactiveSpring, value: dragOffset)
        .gesture(
            DragGesture(minimumDistance: 8)
                .updating($dragOffset) { value, state, _ in state = value.translation.height }
                .onEnded { value in
                    if value.translation.height < -dismissDistance { onClose() }
                }
        )
        .accessibilityElement(children: .contain)
    }

    private var header: some View {
        HStack(spacing: 12) {
            Image(systemName: systemImage)
                .font(.system(size: 16, weight: .semibold))
                .foregroundStyle(type.iconColor)
                .frame(width: 36, height: 36)
                .background(type.iconBackground, in: Circle())
                .overlay(Circle().strokeBorder(type.iconBorder, lineWidth: 1))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.subheadline.weight(.semibold))
                if !subtitle.isEmpty {
                    Text(subtitle)
                        .font(.footnote)
                        .opacity(0.85)
                        .lineLimit(2)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .contentShape(Rectangle())
    }

    private var closeButton: some View {
        Button(action: onClose) {
            Image(systemName: "xmark")
                .font(.system(size: 13, weight: .bold))
                .frame(width: 30, height: 30)
                .background(.white.opacity(0.18), in: Circle())
        }
        .buttonStyle(PressFeedbackButtonStyle())
        .accessibilityLabel(strings.get(id: SharedRes.strings().a11y_close))
        .accessibilityIdentifier(closeAccessibilityIdentifier)
    }

    private func actionButton(_ action: Action) -> some View {
        Button(action: action.onTap) {
            Text(action.title)
                .font(.subheadline.weight(.semibold))
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(.white.opacity(0.2), in: Capsule())
        }
        .buttonStyle(PressFeedbackButtonStyle())
        .accessibilityIdentifier(action.accessibilityIdentifier)
    }
}

private extension StatusBannerType {
    var iconColor: SwiftUI.Color {
        switch self {
        case .neutral: return .white
        case .warning: return Self.dark(SharedRes.colors().warning)
        case .success: return Self.dark(SharedRes.colors().success)
        case .info: return Self.dark(SharedRes.colors().info)
        case .error: return Self.dark(SharedRes.colors().error)
        }
    }

    var iconBackground: SwiftUI.Color {
        self == .neutral ? .white.opacity(0.18) : iconColor.opacity(0.25)
    }

    var iconBorder: SwiftUI.Color {
        self == .neutral ? .clear : iconColor.opacity(0.35)
    }

    // The banner is dark in both themes, so it always takes the dark variant.
    private static func dark(_ color: Shared.ColorResource) -> SwiftUI.Color {
        SwiftUI.Color(color.getUIColor().resolvedColor(with: UITraitCollection(userInterfaceStyle: .dark)))
    }
}

private extension View {
    @ViewBuilder
    func darkGlassBackground(cornerRadius: CGFloat) -> some View {
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        if #available(iOS 26, *) {
            glassEffect(.regular.tint(.black.opacity(0.7)).interactive(), in: shape)
        } else {
            background(.ultraThinMaterial, in: shape)
                .background(.black.opacity(0.6), in: shape)
                .environment(\.colorScheme, .dark)
                .shadow(color: .black.opacity(0.15), radius: 12, x: 0, y: 6)
        }
    }
}

#Preview("Types") {
    VStack(spacing: 8) {
        ForEach([StatusBannerType.neutral, .warning, .success, .info, .error], id: \.self) { type in
            StatusBannerView(
                strings: Strings(),
                systemImage: "arrow.down.circle",
                title: String(describing: type),
                subtitle: "Click to continue the download",
                closeAccessibilityIdentifier: "",
                onClose: {},
                type: type
            )
        }
    }
    .padding()
    .background(SwiftUI.Color.green.opacity(0.3))
}

#Preview {
    ZStack(alignment: .top) {
        LinearGradient(colors: [.green.opacity(0.35), .mint.opacity(0.15)], startPoint: .top, endPoint: .bottom)
            .ignoresSafeArea()
        StatusBannerView(
            strings: Strings(),
            systemImage: "arrow.down.circle",
            title: "Befejezetlen offline terület",
            subtitle: "Pilis kör",
            closeAccessibilityIdentifier: "",
            onClose: {},
            onTap: {},
            action: .init(title: "Folytatás", accessibilityIdentifier: "", onTap: {})
        )
        .padding()
    }
}
