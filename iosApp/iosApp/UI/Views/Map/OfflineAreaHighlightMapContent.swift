@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

struct OfflineAreaHighlightMapContent: MapContent {
    let highlight: OfflineAreaHighlight
    let colorScheme: ColorScheme

    private static let maskSourceId = "offline_area_mask_source"
    private static let maskLayerId = "offline_area_mask_layer"
    private static let outlineSourceId = "offline_area_outline_source"
    private static let outlineLayerId = "offline_area_outline_layer"
    private static let maskOpacity = 0.3
    private static let maskDarkOpacity = 0.45
    private static let outlineWidth = 2.5

    var body: some MapContent {
        GeoJSONSource(id: Self.maskSourceId)
            .data(.string(highlight.maskGeoJson))
        FillLayer(id: Self.maskLayerId, source: Self.maskSourceId)
            .fillColor(.black)
            .fillOpacity(colorScheme == .dark ? Self.maskDarkOpacity : Self.maskOpacity)
            .fillColorUseTheme(.none)
            .fillEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
        GeoJSONSource(id: Self.outlineSourceId)
            .data(.string(highlight.outlineGeoJson))
        LineLayer(id: Self.outlineLayerId, source: Self.outlineSourceId)
            .lineWidth(Self.outlineWidth)
            .lineColor(SharedRes.colors().offlineAreaOutline.getUIColor().resolved(for: colorScheme))
            .lineCap(.round)
            .lineJoin(.round)
            .lineColorUseTheme(.none)
            .lineEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
        MapViewAnnotation(coordinate: highlight.labelLocation.coordinate) {
            OfflineAreaSizePill(areaSquareKilometers: highlight.areaSquareKilometers)
                .padding(EdgeInsets(top: 10, leading: 6, bottom: 6, trailing: 6))
        }
        .variableAnchors([ViewAnnotationAnchorConfig(anchor: .top)])
        .allowOverlap(true)
        .allowOverlapWithPuck(true)
        .ignoreCameraPadding(true)
    }
}

struct OfflineAreaSizePill: View {
    let areaSquareKilometers: Double
    var isError = false
    var testTag = TestTags.shared.OFFLINE_DOWNLOAD_AREA

    private let strings = Strings()

    var body: some View {
        let area = DistanceFormatter.shared.formatArea(squareKilometers: areaSquareKilometers)
        HStack(spacing: 6) {
            Image(systemName: "square.dashed")
                .font(.footnote.weight(.semibold))
            Text(area)
                .font(.subheadline.weight(.bold))
        }
        .foregroundStyle(isError ? Color.white : Color(SharedRes.colors().onOfflineAreaOutline.getUIColor()))
        .padding(.horizontal, 12)
        .padding(.vertical, 6)
        .background(isError ? Color.red : Color(SharedRes.colors().offlineAreaOutline.getUIColor()), in: Capsule())
        .shadow(color: .black.opacity(0.2), radius: 3, y: 1)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(strings.get(id: SharedRes.strings().offline_download_area_a11y, args: [area]))
        .accessibilityIdentifier(testTag)
    }
}

#Preview {
    OfflineAreaSizePill(areaSquareKilometers: 12.3)
        .padding()
        .background(Color.green.opacity(0.4))
}
