import Shared
import SwiftUI

struct LayersSheetView: View {
    let strings: Strings
    let selectedBaseLayer: BaseLayer
    let isHikingLayerSelected: Bool
    let isBikeLayerSelected: Bool
    let isFreemapLayerSelected: Bool
    let isGpxLayerSelected: Bool
    let onBaseLayerSelected: (BaseLayer) -> Void
    let onHikingLayerSelected: () -> Void
    let onBikeLayerSelected: () -> Void
    let onFreemapLayerSelected: () -> Void
    let onGpxLayerSelected: () -> Void
    let onSettingsClick: () -> Void
    let onDismissRequest: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 14) {
                    GlassIconButton(
                        systemName: "gearshape",
                        accessibilityLabel: strings.get(id: SharedRes.strings().map_label_scale_title),
                        accessibilityIdentifier: TestTags.shared.LAYERS_SETTINGS_BUTTON,
                        action: onSettingsClick
                    )
                    Text(strings.get(id: SharedRes.strings().layers_title))
                        .font(.title2)
                        .fontWeight(.bold)
                        .lineLimit(1)
                        .accessibilityAddTraits(.isHeader)
                        .frame(maxWidth: .infinity, alignment: .center)
                    CloseButton(action: onDismissRequest)
                }
                .padding(.top, 20)
                sectionTitle(strings.get(id: SharedRes.strings().layers_base_layers_title))
                ScrollView(.horizontal, showsIndicators: false) {
                    // Narrower than the overlays, so the last item peeks in on common widths to show it scrolls
                    HStack(alignment: .top, spacing: 12) {
                        ForEach(BaseLayer.allCases, id: \.self) { baseLayer in
                            LayersItemView(
                                title: strings.get(id: baseLayer.title),
                                provider: baseLayer.provider,
                                image: baseLayer.image.toUIImage()!,
                                selected: selectedBaseLayer == baseLayer,
                                onClick: { onBaseLayerSelected(baseLayer) }
                            )
                            .accessibilityIdentifier(TestTags.shared.layersBaseLayerItem(baseLayer: baseLayer.name))
                        }
                    }
                }
                .contentMargins(.horizontal, 20, for: .scrollContent)
                .scrollClipDisabled()
                .padding(.horizontal, -20)
                Divider()
                    .padding(.top, 16)
                sectionTitle(strings.get(id: SharedRes.strings().layers_overlay_layers_title))
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(alignment: .top, spacing: 16) {
                        LayersItemView(
                            title: strings.get(id: SharedRes.strings().layers_overlay_hiking_title),
                            provider: OverlayLayer.turistautak.provider,
                            image: SharedRes.images().ic_layers_hiking.toUIImage()!,
                            selected: isHikingLayerSelected,
                            showsCheckmark: true,
                            onClick: { onHikingLayerSelected() }
                        )
                        .accessibilityIdentifier(TestTags.shared.LAYERS_ITEM_HIKING)
                        LayersItemView(
                            title: strings.get(id: SharedRes.strings().layers_overlay_freemap_title),
                            provider: OverlayLayer.freemapHiking.provider,
                            image: SharedRes.images().ic_layers_freemap.toUIImage()!,
                            selected: isFreemapLayerSelected,
                            showsCheckmark: true,
                            onClick: { onFreemapLayerSelected() }
                        )
                        .accessibilityIdentifier(TestTags.shared.LAYERS_ITEM_FREEMAP)
                        LayersItemView(
                            title: strings.get(id: SharedRes.strings().layers_overlay_gpx_title),
                            provider: strings.get(id: SharedRes.strings().layers_provider_own_file),
                            image: SharedRes.images().ic_layers_gpx.toUIImage()!,
                            selected: isGpxLayerSelected,
                            showsCheckmark: true,
                            onClick: { onGpxLayerSelected() }
                        )
                        .accessibilityIdentifier(TestTags.shared.LAYERS_ITEM_GPX)
                        LayersItemView(
                            title: strings.get(id: SharedRes.strings().layers_overlay_bike_title),
                            provider: OverlayLayer.waymarkedCycling.provider,
                            image: SharedRes.images().ic_layers_bike.toUIImage()!,
                            selected: isBikeLayerSelected,
                            showsCheckmark: true,
                            onClick: { onBikeLayerSelected() }
                        )
                        .accessibilityIdentifier(TestTags.shared.LAYERS_ITEM_BIKE)
                    }
                }
                .contentMargins(.horizontal, 20, for: .scrollContent)
                .scrollClipDisabled()
                .padding(.horizontal, -20)
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 18)
        }
    }

    private func sectionTitle(_ text: String) -> some View {
        Text(text)
            .font(.headline)
            .accessibilityAddTraits(.isHeader)
            .padding(.top, 16)
            .padding(.bottom, 12)
    }
}

#Preview {
    LayersSheetView(
        strings: Strings(),
        selectedBaseLayer: .tuhu,
        isHikingLayerSelected: true,
        isBikeLayerSelected: true,
        isFreemapLayerSelected: false,
        isGpxLayerSelected: false,
        onBaseLayerSelected: { _ in },
        onHikingLayerSelected: {},
        onBikeLayerSelected: {},
        onFreemapLayerSelected: {},
        onGpxLayerSelected: {},
        onSettingsClick: {},
        onDismissRequest: {}
    )
}
