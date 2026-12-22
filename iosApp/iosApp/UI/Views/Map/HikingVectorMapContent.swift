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

    private typealias Style = HikingVectorStyle

    var body: some MapContent {
        trailLine(id: Style.shared.CASING_LAYER_ID, color: casingColor, stops: Style.shared.CASING_WIDTH_STOPS)
        trailLine(id: Style.shared.LINE_LAYER_ID, color: Style.shared.TRAIL_COLOR,
                  stops: Style.shared.TRAIL_WIDTH_STOPS)
        LineLayer(id: Style.shared.MTB_DASH_LAYER_ID + idSuffix, source: Style.shared.SOURCE_ID)
            .sourceLayer(Style.shared.TRAILS_SOURCE_LAYER)
            .filter(Exp(.eq) { Exp(.get) { "mtb" }; true })
            .lineColor(UIColor(argb: Style.shared.MTB_DASH_COLOR))
            .lineColorUseTheme(.none)
            .lineWidth(Self.width(Style.shared.TRAIL_WIDTH_STOPS))
            .lineDashArray([Style.shared.MTB_DASH_LENGTH, Style.shared.MTB_DASH_LENGTH])
            .lineEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
            .lineCap(.butt)
            .lineJoin(.round)
            .slot(slot)
        ForEvery(Array(Style.shared.ICON_FIRST_ZOOM...Style.shared.ICON_LAST_ZOOM), id: \.self) { zoom in
            SymbolLayer(id: Style.shared.ICONS_LAYER_ID_PREFIX + "\(zoom)" + idSuffix, source: Style.shared.SOURCE_ID)
                .sourceLayer(Style.shared.ICONS_SOURCE_LAYER)
                .filter(Exp(.eq) { Exp(.get) { "z" }; Double(zoom) })
                .minZoom(zoom == Style.shared.ICON_FIRST_ZOOM ? 0 : Double(zoom))
                .maxZoom(Double(zoom == Style.shared.ICON_LAST_ZOOM ? Style.shared.ICON_LAST_ZOOM_MAX : zoom + 1))
                .iconImage(iconImage)
                .symbolSortKey(Exp(.get) { "rank" })
                .iconRotationAlignment(.viewport)
                .iconPitchAlignment(.viewport)
                .iconAllowOverlap(false)
                .iconPadding(1)
                .iconColorUseTheme(.none)
                .iconEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
                .slot(slot)
        }
    }

    private var casingColor: Int64 {
        isDarkMap ? Style.shared.DARK_CASING_COLOR : Style.shared.CASING_COLOR
    }

    private var iconImage: Exp {
        isDarkOutdoors
            ? Exp(.concat) { Style.shared.PRE_GRADED_JEL_STACK_IMAGE_PREFIX; Exp(.get) { "jel" } }
            : Exp(.get) { "stack" }
    }

    // Hiking and MTB ways, horse-only ways show only their signs
    private func trailLine(id: String, color: Int64, stops: [KotlinPair<KotlinDouble, KotlinDouble>]) -> LineLayer {
        LineLayer(id: id + idSuffix, source: Style.shared.SOURCE_ID)
            .sourceLayer(Style.shared.TRAILS_SOURCE_LAYER)
            .filter(Exp(.eq) { Exp(.get) { "line" }; true })
            .lineColor(UIColor(argb: color))
            .lineColorUseTheme(.none)
            .lineWidth(Self.width(stops))
            .lineEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
            .lineCap(.round)
            .lineJoin(.round)
            .slot(slot)
    }

    private static func width(_ stops: [KotlinPair<KotlinDouble, KotlinDouble>]) -> Exp {
        let values = stops.flatMap { stop -> [Exp.Argument] in
            [.number(stop.first?.doubleValue ?? 0), .number(stop.second?.doubleValue ?? 0)]
        }
        return Exp(operator: .interpolate, arguments: [.expression(Exp(.linear)), .expression(Exp(.zoom))] + values)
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
