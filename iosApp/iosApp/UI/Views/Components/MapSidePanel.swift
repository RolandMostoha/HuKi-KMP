import SwiftUI

extension EnvironmentValues {
    /// True for content hosted in the map's side panel rather than a sheet.
    @Entry var isInSidePanel = false
}

extension View {
    /// Hosts a sheet's toolbar in a NavigationStack; in the side panel the panel's own stack hosts it.
    func sheetNavigationStack() -> some View {
        modifier(SheetNavigationStackModifier())
    }
}

private struct SheetNavigationStackModifier: ViewModifier {
    @Environment(\.isInSidePanel) private var isInSidePanel

    func body(content: Content) -> some View {
        if isInSidePanel {
            content
        } else {
            NavigationStack {
                content
            }
        }
    }
}

/// How tall a `MapSidePanel` is: a measured height, or the whole available height.
enum MapSidePanelHeight: Equatable {
    case fixed(CGFloat)
    case full
}

struct MapSidePanel<Content: View>: View {
    let height: MapSidePanelHeight
    @ViewBuilder let content: () -> Content

    private let shape = RoundedRectangle(cornerRadius: Dimens.sidePanelCornerRadius, style: .continuous)

    var body: some View {
        panelContent
            .environment(\.isInSidePanel, true)
            .frame(width: Dimens.sidePanelWidth)
            .clipShape(shape)
            .glassBackground(.regular, in: shape)
            .shadow(color: .black.opacity(0.12), radius: 16, x: 0, y: 6)
            .animation(.stateChange, value: height)
    }

    @ViewBuilder
    private var panelContent: some View {
        switch height {
        case .fixed(let height):
            // A max height, so a panel taller than the window shrinks and scrolls instead of overflowing
            content()
                .frame(maxHeight: height, alignment: .top)
        case .full:
            content()
                .frame(maxHeight: .infinity, alignment: .top)
        }
    }
}

#Preview("Fixed") {
    ZStack(alignment: .bottomLeading) {
        Color.green.opacity(0.3)
        MapSidePanel(height: .fixed(120)) {
            Text("Place details").font(.title2.bold()).padding(24)
        }
        .padding(20)
    }
}

#Preview("Full") {
    ZStack(alignment: .bottomLeading) {
        Color.green.opacity(0.3)
        MapSidePanel(height: .full) {
            List(0..<30) { Text("Row \($0)") }
        }
        .padding(20)
    }
}
