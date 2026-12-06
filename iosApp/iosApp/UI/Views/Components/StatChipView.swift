import Shared
import SwiftUI

struct StatChipView: View {
    let systemImage: String
    let value: String
    var label: String?
    var style: StatChipStyle = .compact
    var backgroundColor = Color(.tertiarySystemFill)

    private let primary = Color(SharedRes.colors().primary.getUIColor())
    @ScaledMetric(relativeTo: .body) private var standardFontSize = 18.0
    @ScaledMetric(relativeTo: .body) private var compactIconSize = 14.0
    @ScaledMetric(relativeTo: .body) private var compactFontSize = 14.0
    @ScaledMetric(relativeTo: .body) private var smallFontSize = 11.0

    var body: some View {
        let isStandard = style == .standard
        let isInline = style == .inline
        let isCompact = style == .compact
        let layout: AnyLayout = isStandard
            ? AnyLayout(VStackLayout(spacing: 10))
            : AnyLayout(HStackLayout(spacing: isInline ? 6 : 3))
        let iconSize = isCompact ? compactIconSize : (isStandard ? standardFontSize : 15)
        let valueFontSize = isCompact ? compactFontSize : (isStandard ? standardFontSize : 16)
        layout {
            Image(systemName: systemImage)
                .font(.system(size: iconSize, weight: .semibold))
                .foregroundStyle(primary)
            let smallFont = Font.system(size: isCompact ? CGFloat(smallFontSize) : 12, weight: .medium)
            Text(UiFormatter.formatStatValue(value, smallFont: smallFont))
                .font(.system(size: valueFontSize, weight: isCompact ? .heavy : .bold))
                .foregroundStyle(.primary)
                .multilineTextAlignment(.center)
                .lineLimit(isCompact ? 2 : 1)
                .minimumScaleFactor(isInline ? 0.6 : 1)
        }
        .frame(maxWidth: isInline ? nil : .infinity)
        .padding(.horizontal, isStandard ? 8 : (isInline ? 0 : 4))
        .padding(.vertical, isStandard ? 16 : (isInline ? 2 : 12))
        .background(
            RoundedRectangle(cornerRadius: isStandard ? 18 : 38, style: .continuous)
                .fill(isInline ? Color.clear : backgroundColor)
        )
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label.map { "\($0), \(value)" } ?? value)
    }
}

enum StatChipStyle {
    /// Compact horizontal pill (icon next to value), used in dense lists.
    case compact
    /// Standard stacked tile (icon above value), used in detail layouts.
    case standard
    /// Compact layout without the pill, for rows inside a card.
    case inline
}

#Preview {
    VStack(spacing: 16) {
        HStack(spacing: 12) {
            StatChipView(systemImage: "clock.fill", value: "7h 28m", label: "Travel time", style: .standard)
            StatChipView(systemImage: "location.fill", value: "24.6 km", label: "Distance", style: .standard)
        }
        HStack(spacing: 8) {
            StatChipView(systemImage: "clock.fill", value: "7h 28m", label: "Travel time")
            StatChipView(systemImage: "location.fill", value: "24.6 km", label: "Distance")
        }
    }
    .padding()
}
