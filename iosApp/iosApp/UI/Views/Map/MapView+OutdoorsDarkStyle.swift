@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

extension View {
    func outdoorsDarkStyle(baseLayer: Shared.BaseLayer, map: MapboxMap?) -> some View {
        modifier(OutdoorsDarkStyleModifier(baseLayer: baseLayer, map: map))
    }
}

private struct RecoloredLayerProperty: Hashable {
    let layerId: String
    let property: String
}

private struct OutdoorsDarkStyleModifier: ViewModifier {
    let baseLayer: Shared.BaseLayer
    let map: MapboxMap?

    @Environment(\.colorScheme) private var colorScheme
    // The original values it replaced, so leaving dark mode without a style reload restores them
    @State private var originals: [RecoloredLayerProperty: String]?

    private var isActive: Bool { colorScheme == .dark && baseLayer == .outdoors }

    func body(content: Content) -> some View {
        content.task(id: [isActive, map != nil]) {
            await sync(isActive: isActive)
        }
    }

    private func sync(isActive: Bool) async {
        guard let map else { return }
        // A theme change keeps the Outdoors style loaded (only its colour theme changes), so it recolors right away
        if map.isStyleLoaded {
            syncLayers(isActive: isActive, map: map)
        }
        // The style's layers exist from its style data, recoloring there avoids a frame of the LUT-only colours
        let styleEvents = AsyncStream<Bool> { continuation in
            let styleDataLoaded = map.onStyleDataLoaded.observe { event in
                if event.type == .style {
                    continuation.yield(true)
                }
            }
            let styleLoaded = map.onStyleLoaded.observe { _ in
                continuation.yield(false)
            }
            continuation.onTermination = { _ in
                styleDataLoaded.cancel()
                styleLoaded.cancel()
            }
        }
        for await isNewStyle in styleEvents {
            if isNewStyle {
                originals = nil
            }
            syncLayers(isActive: isActive, map: map)
        }
    }

    private func syncLayers(isActive: Bool, map: MapboxMap) {
        switch (isActive, originals) {
        case (true, nil):
            // An empty pass ran on another style, so the next style load retries it
            let replaced = Self.recolor(map: map)
            originals = replaced.isEmpty ? nil : replaced
        case (false, let replaced?):
            for (key, json) in replaced {
                Self.setLayerProperty(key, json: json, map: map)
            }
            originals = nil
        default:
            break
        }
    }

    private static func recolor(map: MapboxMap) -> [RecoloredLayerProperty: String] {
        let style = OutdoorsDarkStyle.shared
        var replaced: [RecoloredLayerProperty: String] = [:]
        for layer in map.allLayerIdentifiers where style.isRecolored(layerId: layer.id) {
            for property in style.colorProperties(layerType: layer.type.rawValue) {
                let key = RecoloredLayerProperty(layerId: layer.id, property: property)
                guard let original = json(map.layerProperty(for: layer.id, property: property).value),
                      let recolored = style.recolor(layerId: layer.id, valueJson: original),
                      setLayerProperty(key, json: recolored, map: map) else { continue }
                replaced[key] = original
            }
        }
        return replaced
    }

    @discardableResult
    private static func setLayerProperty(_ key: RecoloredLayerProperty, json: String, map: MapboxMap) -> Bool {
        guard let data = json.data(using: .utf8),
              let value = try? JSONSerialization.jsonObject(with: data, options: .fragmentsAllowed) else {
            return false
        }
        return (try? map.setLayerProperty(for: key.layerId, property: key.property, value: value)) != nil
    }

    private static func json(_ value: Any) -> String? {
        // JSONSerialization raises an uncatchable Objective-C exception for NaN or non-JSON values
        guard JSONSerialization.isValidJSONObject([value]),
              let data = try? JSONSerialization.data(withJSONObject: value, options: .fragmentsAllowed) else {
            return nil
        }
        return String(data: data, encoding: .utf8)
    }
}
