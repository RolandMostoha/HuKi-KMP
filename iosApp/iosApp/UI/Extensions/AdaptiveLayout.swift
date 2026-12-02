import SwiftUI

enum AdaptiveLayout {
    // Max content width for full-screen scrollable screens on wide devices (iPad / landscape).
    static let readableContentWidth: CGFloat = 640
    // Max width for the floating search bar on wide layouts (landscape / regular width).
    static let searchBarMaxWidth: CGFloat = 350
}

struct LayoutMode {
    let horizontalSizeClass: UserInterfaceSizeClass?
    let verticalSizeClass: UserInterfaceSizeClass?

    var isLandscape: Bool {
        verticalSizeClass == .compact
    }

    var isPad: Bool {
        horizontalSizeClass == .regular && verticalSizeClass == .regular
    }

    var isWide: Bool {
        isLandscape || isPad
    }

    /// Map-bound sheets open as a leading side panel next to the map instead of a bottom sheet.
    var usesSidePanel: Bool {
        isWide
    }
}

/// The latest layout, for a callback created in an earlier layout pass: such a closure sees the layout of the pass
/// it was created in, e.g. a sheet binding that iOS dismisses while the iPhone Duo unfolds.
final class CurrentLayout {
    var usesSidePanel = false
}

extension EnvironmentValues {
    var layoutMode: LayoutMode {
        LayoutMode(horizontalSizeClass: horizontalSizeClass, verticalSizeClass: verticalSizeClass)
    }
}

extension AdaptiveLayout {
    // True when the map viewport is wider than tall (any device in landscape, iPad included) —
    static func isLandscapeViewport(mapSize: CGSize) -> Bool {
        mapSize.width > mapSize.height
    }
}

extension View {
    // Caps content width and centers it on wide screens; unchanged on portrait phones.
    func readableWidth(_ max: CGFloat = AdaptiveLayout.readableContentWidth) -> some View {
        frame(maxWidth: max)
            .frame(maxWidth: .infinity, alignment: .center)
    }
}

// A side status bar (iPhone Duo cover screen) makes the whole trailing edge unsafe, though it only sits at the top.
// Content whose top is below it takes the full width; taller content keeps clear of it.
private struct SideStatusBarInsetModifier: ViewModifier {
    let isEnabled: Bool

    @State private var isBelowStatusBar = false

    func body(content: Content) -> some View {
        content
            .ignoresSafeArea(.container, edges: isEnabled && isBelowStatusBar ? .trailing : [])
            .onGeometryChange(for: CGFloat.self) { $0.frame(in: .global).minY } action: { minY in
                isBelowStatusBar = minY >= Self.statusBarMaxY
            }
    }

    private static var statusBarMaxY: CGFloat {
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        return scene?.statusBarManager?.statusBarFrame.maxY ?? 0
    }
}

extension View {
    /// Lets content below a side status bar use the trailing inset it does not cover. Off in landscape, where a
    /// trailing inset can be the notch.
    func ignoresSideStatusBarInset(_ isEnabled: Bool) -> some View {
        modifier(SideStatusBarInsetModifier(isEnabled: isEnabled))
    }
}

/// A camera in one corner that the system guards with a safe area inset down the whole side (iPhone Duo cover screen
/// in landscape), leaving the side's other end free.
enum CornerCutout: Equatable {
    case topLeading
    case bottomTrailing

    init?(insets: EdgeInsets, isLandscape: Bool) {
        guard isLandscape else { return nil }
        // A camera atop the portrait trailing edge turns to one of these; a centered notch insets both sides
        if insets.leading > 0, insets.trailing == 0 {
            self = .topLeading
        } else if insets.trailing > 0, insets.leading == 0 {
            self = .bottomTrailing
        } else {
            return nil
        }
    }
}

extension View {
    /// Keeps the map's floating controls clear of the screen's insets, except where an inset guards nothing.
    @ViewBuilder
    func floatingControlsInsets(isLandscape: Bool, cornerCutout: CornerCutout?) -> some View {
        if cornerCutout != nil {
            padding(.horizontal, 16)
                .ignoresSafeArea(.container, edges: [.bottom, .horizontal])
        } else if isLandscape {
            safeAreaPadding(.leading)
                .ignoresSafeArea(.container, edges: .bottom)
        } else {
            // A trailing inset in portrait is a side status bar (iPhone Duo cover screen) that only sits at the top
            safeAreaPadding(.horizontal)
                .ignoresSafeArea(.container, edges: .trailing)
        }
    }

    /// Keeps a floating control in the bottom leading corner clear of the screen's insets; a corner camera never
    /// takes that corner.
    @ViewBuilder
    func bottomLeadingControlInsets(isLandscape: Bool, cornerCutout: CornerCutout?) -> some View {
        if cornerCutout != nil {
            padding(.horizontal, 16)
                .ignoresSafeArea(.container, edges: [.bottom, .horizontal])
        } else {
            safeAreaPadding(.horizontal)
                .ignoresSafeArea(.container, edges: isLandscape ? .bottom : [])
        }
    }
}
