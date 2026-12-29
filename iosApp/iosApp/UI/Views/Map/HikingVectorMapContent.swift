@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

struct HikingVectorMapContent: MapContent {
    /// Layer ids carry the overlay order and base layer, so switching re-adds them at the right place.
    let idSuffix: String
    let slot: Slot?
    /// The dark Outdoors colour theme grades images, so the signs switch to stacks painted for it.
    let isDarkOutdoors: Bool
    let isDarkMap: Bool
    let settings: HikingLayerSettings
    var highlightedRouteIds: [Int64] = []
    var onTrailClicked: (String) -> Void = { _ in }

    private typealias Style = HikingVectorStyle

    var body: some MapContent {
        LineLayer(id: Style.shared.HIGHLIGHT_LAYER_ID + idSuffix, source: Style.shared.SOURCE_ID)
            .sourceLayer(Style.shared.TRAILS_SOURCE_LAYER)
            .filter(highlightFilter)
            .lineColor(UIColor(argb: Style.shared.HIGHLIGHT_COLOR))
            .lineColorUseTheme(.none)
            .lineWidth(width(Style.shared.HIGHLIGHT_WIDTH_STOPS))
            .lineEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
            .lineCap(.round)
            .lineJoin(.round)
            .slot(slot)
        trailLine(id: Style.shared.CASING_LAYER_ID, color: Self.color(casingColor),
                  stops: Style.shared.CASING_WIDTH_STOPS)
        trailLine(id: Style.shared.LINE_LAYER_ID, color: lineColor, stops: Style.shared.TRAIL_WIDTH_STOPS)
        if settings.showMtbRoutes {
            LineLayer(id: Style.shared.MTB_DASH_LAYER_ID + idSuffix, source: Style.shared.SOURCE_ID)
                .sourceLayer(Style.shared.TRAILS_SOURCE_LAYER)
                .filter(Self.isMtb)
                .lineColor(UIColor(argb: Style.shared.MTB_DASH_COLOR))
                .lineColorUseTheme(.none)
                .lineWidth(width(Style.shared.TRAIL_WIDTH_STOPS))
                .lineDashArray([Style.shared.MTB_DASH_LENGTH, Style.shared.MTB_DASH_LENGTH])
                .lineEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
                .lineCap(.butt)
                .lineJoin(.round)
                .slot(slot)
        }
        ForEvery(Array(Style.shared.ICON_FIRST_ZOOM...Style.shared.ICON_LAST_ZOOM), id: \.self) { zoom in
            SymbolLayer(id: Style.shared.ICONS_LAYER_ID_PREFIX + "\(zoom)" + idSuffix, source: Style.shared.SOURCE_ID)
                .sourceLayer(Style.shared.ICONS_SOURCE_LAYER)
                .filter(iconFilter(zoom: zoom))
                .minZoom(zoom == Style.shared.ICON_FIRST_ZOOM ? 0 : Double(zoom))
                .maxZoom(Double(zoom == Style.shared.ICON_LAST_ZOOM ? Style.shared.ICON_LAST_ZOOM_MAX : zoom + 1))
                .iconImage(iconImage)
                .iconSize(Double(settings.signScaleFactor))
                .symbolSortKey(Exp(.get) { "rank" })
                .iconRotationAlignment(.viewport)
                .iconPitchAlignment(.viewport)
                .iconAllowOverlap(false)
                .iconPadding(1)
                .iconColorUseTheme(.none)
                .iconEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
                .slot(slot)
        }
        // Nearly transparent: hit-testing skips fully transparent layers
        LineLayer(id: Style.shared.HIT_LAYER_ID + idSuffix, source: Style.shared.SOURCE_ID)
            .sourceLayer(Style.shared.TRAILS_SOURCE_LAYER)
            .filter(hitFilter)
            .lineColor(.black)
            .lineWidth(Style.shared.HIT_WIDTH)
            .lineOpacity(Style.shared.HIT_OPACITY)
            .slot(slot)
        TapInteraction(.layer(Style.shared.HIT_LAYER_ID + idSuffix)) { feature, _ in
            guard case let .string(routes)? = feature.properties[Style.shared.ROUTES_PROPERTY] ?? nil else {
                return false
            }
            onTrailClicked(routes)
            return true
        }
    }

    // An empty `any` matches nothing, so no route is highlighted
    private var highlightFilter: Exp {
        let tokens = highlightedRouteIds.map { id -> Exp.Argument in
            .expression(Exp(.inExpression) {
                Style.shared.routeIdToken(routeId: id)
                Exp(.get) { Style.shared.ROUTE_IDS_PROPERTY }
            })
        }
        let hasRouteIds = Exp(.has) { Style.shared.ROUTE_IDS_PROPERTY }
        let isHighlighted = Exp(operator: .any, arguments: tokens)
        guard !settings.showMtbRoutes else { return Exp(.all) { hasRouteIds; isHighlighted } }
        return Exp(.all) { hasRouteIds; Exp(.not) { Self.isMtbOnly }; isHighlighted }
    }

    private var casingColor: Int64 {
        isDarkMap ? Style.shared.DARK_CASING_COLOR : Style.shared.CASING_COLOR
    }

    private var lineColor: Exp {
        guard settings.colorByJel else { return Self.color(Style.shared.TRAIL_COLOR) }
        let cases = Style.shared.JEL_LINE_COLORS.flatMap { name, color -> [Exp.Argument] in
            [.string(name), .expression(Self.color(color.int64Value))]
        }
        return Exp(
            operator: .match,
            arguments: [.expression(Exp(.get) { Style.shared.COLOR_PROPERTY })] + cases +
                [.expression(Self.color(Style.shared.TRAIL_COLOR))]
        )
    }

    private var iconImage: Exp {
        isDarkOutdoors
            ? Exp(.concat) { Style.shared.PRE_GRADED_JEL_STACK_IMAGE_PREFIX; Exp(.get) { "jel" } }
            : Exp(.get) { "stack" }
    }

    private var hitFilter: Exp {
        let hasRoutes = Exp(.has) { Style.shared.ROUTES_PROPERTY }
        guard !settings.showMtbRoutes else { return hasRoutes }
        return Exp(.all) { hasRoutes; Exp(.not) { Self.isMtbOnly } }
    }

    private func iconFilter(zoom: Int64) -> Exp {
        let isZoom = Exp(.eq) { Exp(.get) { "z" }; Double(zoom) }
        guard !settings.showMtbRoutes else { return isZoom }
        return Exp(.all) { isZoom; Exp(.not) { Self.hasOnlyMtbJels } }
    }

    // Hiking and MTB ways, horse-only ways show only their signs
    private static let hasLine = Exp(.eq) { Exp(.get) { "line" }; true }
    private static let isHiking = Exp(.eq) { Exp(.get) { "hiking" }; true }
    private static let isMtb = Exp(.eq) { Exp(.get) { "mtb" }; true }
    private static let isMtbOnly = Exp(.all) { isMtb; Exp(.not) { isHiking } }

    // A `k;kmtb` list holds only MTB jels when their lengths, each with a separator, add up to the whole list
    private static let hasOnlyMtbJels: Exp = {
        let lengths = Style.shared.MTB_JELS.map { jel -> Exp.Argument in
            .expression(Exp(.switchCase) {
                Exp(.inExpression) { jel; Exp(.get) { "jel" } }
                Double(jel.count + 1)
                0.0
            })
        }
        return Exp(.eq) {
            Exp(operator: .sum, arguments: lengths)
            Exp(.sum) { Exp(.length) { Exp(.get) { "jel" } }; 1.0 }
        }
    }()

    private func trailLine(id: String, color: Exp, stops: [KotlinPair<KotlinDouble, KotlinDouble>]) -> LineLayer {
        LineLayer(id: id + idSuffix, source: Style.shared.SOURCE_ID)
            .sourceLayer(Style.shared.TRAILS_SOURCE_LAYER)
            .filter(settings.showMtbRoutes ? Self.hasLine : Self.isHiking)
            .lineColor(color)
            .lineColorUseTheme(.none)
            .lineWidth(width(stops))
            .lineEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
            .lineCap(.round)
            .lineJoin(.round)
            .slot(slot)
    }

    private func width(_ stops: [KotlinPair<KotlinDouble, KotlinDouble>]) -> Exp {
        let scaled = Style.shared.scaledStops(stops: stops, factor: settings.lineWidthFactor)
        let values = scaled.flatMap { stop -> [Exp.Argument] in
            [.number(stop.first?.doubleValue ?? 0), .number(stop.second?.doubleValue ?? 0)]
        }
        return Exp(operator: .interpolate, arguments: [.expression(Exp(.linear)), .expression(Exp(.zoom))] + values)
    }

    private static func color(_ argb: Int64) -> Exp {
        Exp(.rgba) {
            Double((argb >> 16) & 0xFF)
            Double((argb >> 8) & 0xFF)
            Double(argb & 0xFF)
            Double((argb >> 24) & 0xFF) / 255
        }
    }

    static func source() -> VectorSource {
        VectorSource(id: Style.shared.SOURCE_ID)
            .url(Style.shared.TILESET_URL)
            .minzoom(Double(Style.shared.MIN_ZOOM))
            .maxzoom(Double(Style.shared.MAX_ZOOM))
    }
}

extension UIColor {
    /// From a Kotlin `0xAARRGGBB` colour constant.
    convenience init(argb: Int64) {
        self.init(
            red: CGFloat((argb >> 16) & 0xFF) / 255,
            green: CGFloat((argb >> 8) & 0xFF) / 255,
            blue: CGFloat(argb & 0xFF) / 255,
            alpha: CGFloat((argb >> 24) & 0xFF) / 255
        )
    }
}
