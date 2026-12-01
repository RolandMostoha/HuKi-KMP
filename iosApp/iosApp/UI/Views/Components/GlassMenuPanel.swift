import Shared
import SwiftUI

struct GlassMenuPanel<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            content()
        }
        .padding(.vertical, 12)
        .padding(.horizontal, 8)
        .frame(width: 320)
    }
}

struct GlassMenuRow: View {
    let icon: String
    let title: String
    let description: String
    var isDestructive: Bool = false
    var titleFont: Font = .headline
    var lineLimit: Int?
    let action: () -> Void

    private let destructiveColor = Color(SharedRes.colors().errorOnMap.getUIColor())

    var body: some View {
        Button {
            action()
        } label: {
            HStack(spacing: 16) {
                Image(systemName: icon)
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(isDestructive ? destructiveColor : .black)
                    .frame(width: 46, height: 46)
                    .background(Circle().fill(.white))
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(titleFont)
                        .foregroundStyle(isDestructive ? destructiveColor : .primary)
                        .lineLimit(lineLimit)
                    Text(description)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .lineLimit(lineLimit)
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 10)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

extension View {
    /// The glass background of a `GlassMenuPanel`, with a material fallback before iOS 26.
    @ViewBuilder
    func glassMenuPanelBackground() -> some View {
        if #available(iOS 26.0, *) {
            glassEffect(in: RoundedRectangle(cornerRadius: 28, style: .continuous))
        } else {
            background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
        }
    }
}

#Preview {
    GlassMenuPanel {
        GlassMenuRow(icon: "ruler", title: "Show distances", description: "Station distances") {}
        GlassMenuRow(icon: "trash", title: "Close GPX", description: "Close the route", isDestructive: true) {}
    }
    .glassMenuPanelBackground()
    .padding()
    .background(Color.green.opacity(0.3))
}
