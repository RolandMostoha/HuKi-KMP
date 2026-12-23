import Shared
import SwiftUI

struct HikingTrailsSheetView: View {
    let strings: Strings
    let routes: [TrailRoute]
    let selectedRouteId: Int64?
    let onRouteClicked: (TrailRoute) -> Void
    var onSymbolClicked: () -> Void = {}
    let onDismissRequest: () -> Void
    var onHeightChange: (CGFloat) -> Void = { _ in }

    /// The map above stays tappable, so a long list scrolls instead of covering it.
    private static let maxListHeightRatio: CGFloat = 0.45

    @State private var listHeight: CGFloat = 0

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            header
            ScrollView {
                routeList
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
                        listHeight = height
                    }
            }
            .frame(height: min(listHeight, UIScreen.main.bounds.height * Self.maxListHeightRatio))
            .scrollBounceBehavior(.basedOnSize)
            .padding(.horizontal, 16)
        }
        .padding(.top, 24)
        .padding(.bottom, 8)
        .fixedSize(horizontal: false, vertical: true)
        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
            onHeightChange(height)
        }
        .frame(maxHeight: .infinity, alignment: .top)
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier(TestTags.shared.HIKING_TRAILS_SHEET)
    }

    private var header: some View {
        HStack(spacing: 14) {
            VStack(alignment: .leading, spacing: 3) {
                Text(strings.get(id: SharedRes.strings().hiking_trails_title))
                    .font(.system(size: 20, weight: .bold))
                    .accessibilityAddTraits(.isHeader)
                if routes.count > 1 {
                    Text(strings.get(id: SharedRes.strings().hiking_trails_subtitle, args: [routes.count]))
                        .font(.system(size: 14))
                        .foregroundStyle(Color(.secondaryLabel))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            CloseButton(
                action: onDismissRequest,
                accessibilityIdentifier: TestTags.shared.HIKING_TRAILS_CLOSE_BUTTON
            )
        }
        .padding(.leading, 24)
        .padding(.trailing, 16)
    }

    private var routeList: some View {
        VStack(spacing: 0) {
            ForEach(Array(routes.enumerated()), id: \.element.id) { index, route in
                if index > 0 {
                    Divider()
                        .padding(.leading, 60)
                        .padding(.trailing, 12)
                }
                TrailRouteRow(
                    strings: strings,
                    route: route,
                    isSelected: route.id == selectedRouteId,
                    action: { onRouteClicked(route) },
                    onSymbolClicked: onSymbolClicked
                )
            }
        }
    }
}

private struct TrailRouteRow: View {
    let strings: Strings
    let route: TrailRoute
    let isSelected: Bool
    let action: () -> Void
    let onSymbolClicked: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            if let trailSymbol = route.jelSymbol?.toTrailSymbol() {
                TrailSymbolButton(
                    strings: strings,
                    trailSymbol: trailSymbol,
                    icon: route.jelSymbol?.icon.toUIImage(),
                    onClick: onSymbolClicked
                ) {
                    TrailRouteSign(route: route)
                }
            } else {
                TrailRouteSign(route: route)
            }
            Button(action: action) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(route.name)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(.primary)
                        .lineLimit(2)
                        .minimumScaleFactor(11.0 / 15.0)
                        .multilineTextAlignment(.leading)
                    if let details {
                        Text(details)
                            .font(.system(size: 13))
                            .foregroundStyle(Color(.secondaryLabel))
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, 10)
                .contentShape(.rect)
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(isSelected ? .isSelected : [])
            .accessibilityIdentifier(TestTags.shared.HIKING_TRAILS_ROUTE_ROW)
        }
        .padding(.horizontal, 12)
        .background(
            RoundedRectangle(cornerRadius: 22, style: .continuous)
                .fill(isSelected ? Color.primary.opacity(0.08) : .clear)
        )
    }

    private var details: AttributedString? {
        if route.continuesAbroad {
            return AttributedString(strings.get(id: SharedRes.strings().hiking_trails_continues_abroad))
        }
        guard let length = route.toLengthText() else { return nil }
        var value = AttributedString(length)
        value.font = .system(size: 13, weight: .bold)
        return AttributedString(strings.get(id: SharedRes.strings().hiking_trails_length) + " ") + value
    }
}

private struct TrailSymbolButton<Sign: View>: View {
    let strings: Strings
    let trailSymbol: TrailSymbol
    let icon: UIImage?
    let onClick: () -> Void
    @ViewBuilder let sign: Sign

    @State private var isPresented = false

    var body: some View {
        Button {
            onClick()
            isPresented = true
        } label: {
            sign
                .frame(minHeight: 44)
                .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(strings.get(id: SharedRes.strings().hiking_trails_a11y_symbol_info))
        .accessibilityIdentifier(TestTags.shared.HIKING_TRAILS_SYMBOL_BUTTON)
        .infoPopover(
            isPresented: $isPresented,
            title: strings.get(id: trailSymbol.title),
            text: strings.get(id: trailSymbol.descriptionRes),
            icon: icon,
            accessibilityIdentifier: TestTags.shared.HIKING_TRAILS_SYMBOL_TOOLTIP
        )
    }
}

private struct TrailRouteSign: View {
    let route: TrailRoute

    var body: some View {
        if let image = route.jelSymbol?.icon.toUIImage() {
            Image(uiImage: image)
                .resizable()
                .scaledToFit()
                .frame(width: 36, height: 30)
        } else {
            ZStack {
                Rectangle()
                    .fill(.white)
                    .border(.black, width: 1.5)
                Circle()
                    .fill(Color(UIColor(argb: HikingVectorStyle.shared.unknownJelColor(jel: route.jel ?? ""))))
                    .frame(width: 9, height: 9)
            }
            .frame(width: 32, height: 27)
            .padding(.horizontal, 2)
        }
    }
}

#Preview {
    HikingTrailsSheetView(
        strings: Strings(),
        routes: [
            TrailRoute(id: 1, jel: "k", jelSymbol: .k, name: "Országos Kéktúra 11. Dobogókő – Piliscsaba",
                       length: nil, continuesAbroad: false),
            TrailRoute(id: 2, jel: "stm", jelSymbol: .stm, name: "Via Sancti Martini", length: nil,
                       continuesAbroad: true),
            TrailRoute(id: 3, jel: "+", jelSymbol: nil, name: "+", length: nil, continuesAbroad: false)
        ],
        selectedRouteId: 2,
        onRouteClicked: { _ in },
        onDismissRequest: {}
    )
}
