@_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

extension Shared.Location {
    var coordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(
            latitude: latitude,
            longitude: longitude
        )
    }
}

extension CLLocationCoordinate2D {
    var location: Shared.Location {
        Shared.Location(latitude: latitude, longitude: longitude, altitude: nil)
    }
}

extension CameraState {
    var cameraPosition: Shared.CameraPosition {
        Shared.CameraPosition(
            location: center.location,
            zoom: zoom,
            bearing: bearing,
            pitch: pitch
        )
    }
}

extension Shared.Location {
    var id: String {
        String(format: "%.6f,%.6f,%.2f", latitude, longitude, (altitude?.doubleValue ?? 0.0))
    }
}

extension Array where Element == Shared.Location {
    var coordinates: [CLLocationCoordinate2D] {
        map(\.coordinate)
    }
}

extension Array where Element == Shared.Location {
    var lineString: LineString {
        LineString(self.coordinates)
    }
}

extension Shared.ContentPadding {
    func edgeInsets(
        isLandscape: Bool,
        routePlannerSheetHeight: CGFloat,
        listSheetHeight: CGFloat,
        sidePanelInset: CGFloat = 0
    ) -> SwiftUI.EdgeInsets {
        // A started OKT section closes its sheet, so the map has no panel to leave room for
        if sidePanelInset > 0, self != .mapOktStarted, self != .mapOfflineAreaDraw {
            return Dimens.sidePanelContentPadding(panelInset: sidePanelInset)
        }
        switch self {
        case .mapGpx:
            return isLandscape ? Dimens.gpxContentPaddingLandscape : Dimens.gpxContentPaddingPortrait
        case .mapPlaceDetails:
            return isLandscape
                ? Dimens.placeDetailsContentPaddingLandscape
                : Dimens.placeDetailsContentPaddingPortrait
        case .mapRoutePlanner:
            return isLandscape
                ? Dimens.routePlannerContentPaddingLandscape
                : Dimens.routePlannerContentPaddingPortrait(sheetHeight: routePlannerSheetHeight)
        case .mapOkt:
            return isLandscape
                ? Dimens.oktContentPaddingLandscape
                : Dimens.oktContentPaddingPortrait(sheetHeight: listSheetHeight)
        case .mapOktStarted:
            return isLandscape ? Dimens.oktContentPaddingLandscape : Dimens.oktStartedContentPaddingPortrait
        case .mapLandscapes:
            return isLandscape
                ? Dimens.landscapesContentPaddingLandscape
                : Dimens.landscapesContentPaddingPortrait(sheetHeight: listSheetHeight)
        case .mapLandscapesDestination:
            return isLandscape
                ? Dimens.landscapesContentPaddingLandscape
                : Dimens.landscapesDestinationContentPaddingPortrait(sheetHeight: listSheetHeight)
        case .mapOfflineDownload:
            return isLandscape
                ? Dimens.offlineDownloadContentPaddingLandscape
                : Dimens.offlineDownloadContentPaddingPortrait
        case .mapOfflineAreaDraw:
            return Dimens.offlineAreaDrawFramePadding(sidePanelInset: sidePanelInset, panelHeight: listSheetHeight)
        }
    }
}

extension Shared.BaseLayer {

    func mapStyle(isDarkMode: Bool) -> MapStyle {
        let lightPreset: StandardLightPreset = isDarkMode ? .night : .day

        switch self {
        case .outdoors:
            return .outdoors
        case .city:
            return .standard(lightPreset: lightPreset)
        case .satellite:
            return .standardSatellite(lightPreset: lightPreset)
        case .tuhu, .mapnik, .openTopo:
            return MapStyle(json: RasterBaseMap.companion.STYLE_JSON)
        }
    }
}

extension Shared.ImageResource {

    func appearanceImage(for colorScheme: ColorScheme) -> UIImage {
        let traits = UITraitCollection(userInterfaceStyle: colorScheme == .dark ? .dark : .light)
        let image = self.toUIImage()!
        return image.imageAsset?.image(with: traits) ?? image
    }

    func annotationImage(for colorScheme: ColorScheme) -> PointAnnotation.Image {
        let isDark = colorScheme == .dark
        return PointAnnotation.Image(
            image: self.appearanceImage(for: colorScheme),
            name: "\(self.assetImageName)-\(isDark ? "dark" : "light")"
        )
    }
}

// Drawing the composite marker is costly and map content re-evaluates on every state change.
private let jelMarkerImageCache = NSCache<NSString, UIImage>()

extension JelSymbol {

    func markerImage(background: Shared.ImageResource, for colorScheme: ColorScheme) -> PointAnnotation.Image {
        let appearance = colorScheme == .dark ? "dark" : "light"
        let name = "\(background.assetImageName)-\(icon.assetImageName)-\(appearance)"
        if let cached = jelMarkerImageCache.object(forKey: name as NSString) {
            return PointAnnotation.Image(image: cached, name: name)
        }
        let backgroundImage = background.appearanceImage(for: colorScheme)
        let symbolImage = icon.toUIImage()!
        let size = backgroundImage.size
        let symbolHeight = min(size.width, size.height) * SharedDimens.shared.GPX_JEL_SYMBOL_MARKER_RATIO
        let symbolWidth = symbolHeight * symbolImage.size.width / symbolImage.size.height
        let format = UIGraphicsImageRendererFormat()
        format.scale = backgroundImage.scale
        let image = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            backgroundImage.draw(in: CGRect(origin: .zero, size: size))
            symbolImage.draw(
                in: CGRect(
                    x: (size.width - symbolWidth) / 2,
                    y: (size.height - symbolHeight) / 2,
                    width: symbolWidth,
                    height: symbolHeight
                )
            )
        }
        jelMarkerImageCache.setObject(image, forKey: name as NSString)
        return PointAnnotation.Image(image: image, name: name)
    }
}

extension MapLabelScale {
    func toSymbolScaleBehavior() -> SymbolScaleBehavior {
        if followSystem {
            return .system { Double(MapLabelScale.companion.coerceFactor(scale: Float($0))) }
        }
        return .fixed(scaleFactor: Double(factor))
    }
}

extension MapPoi {
    /// Nil for a label without a name or a point geometry.
    static func from(properties: JSONObject, geometry: Geometry) -> MapPoi? {
        guard let name = properties.string(MapConstants.shared.POI_NAME_PROPERTY),
              case let .point(point) = geometry else { return nil }
        return MapPoi(
            name: name,
            location: point.coordinates.location,
            maki: properties.string(MapConstants.shared.POI_MAKI_PROPERTY),
            poiClass: properties.string(MapConstants.shared.POI_CLASS_PROPERTY),
            elevation: properties.int(MapConstants.shared.POI_ELEVATION_PROPERTY)
        )
    }
}

private extension JSONObject {
    func string(_ key: String) -> String? {
        guard case let .string(value)? = self[key] ?? nil, !value.isEmpty else { return nil }
        return value
    }

    func int(_ key: String) -> KotlinInt? {
        guard case let .number(value)? = self[key] ?? nil else { return nil }
        return KotlinInt(int: Int32(value.rounded()))
    }
}
