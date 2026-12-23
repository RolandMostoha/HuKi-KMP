import Shared
import SwiftUI

struct MapLabelScaleSheetView: View {
    let strings: Strings
    let labelScale: MapLabelScale
    let tileScale: MapTileScale
    let onFactorChanged: (Float) -> Void
    let onFactorCommitted: (Float) -> Void
    let onTileScaleSelected: (MapTileScale) -> Void
    let onHikingLayerClick: () -> Void
    let onDismissRequest: () -> Void
    /// A floating sheet has no home indicator area below its content to lend it room.
    var isFloating = false

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var draggedFactor: Double?
    @State private var isEditing = false
    @State private var contentHeight = Dimens.mapLabelScaleDetentHeight

    private var displayedFactor: Double {
        draggedFactor ?? Double(labelScale.effectiveFactor(systemScale: dynamicTypeSize.mapboxSymbolScale))
    }

    private var percentText: String {
        let percent = MapLabelScale.companion.toPercent(factor: Float(displayedFactor))
        return strings.get(id: SharedRes.strings().map_label_scale_percent, args: [percent])
    }

    var body: some View {
        ScrollView {
            mainPage
            .padding(.horizontal, 20)
            .padding(.top, 20)
            .padding(.bottom, isFloating ? 20 : 8)
            .onGeometryChange(for: CGFloat.self, of: { $0.size.height }, action: { contentHeight = $0 })
        }
        .scrollBounceBehavior(.basedOnSize)
        .accessibilityIdentifier(TestTags.shared.MAP_LABEL_SCALE_SHEET)
        .presentationDetents([.height(contentHeight)])
        .presentationBackgroundInteraction(.enabled(upThrough: .height(contentHeight)))
    }

    private var mainPage: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack {
                Text(strings.get(id: SharedRes.strings().map_label_scale_title))
                    .font(.title2)
                    .fontWeight(.bold)
                Spacer()
                CloseButton(
                    action: onDismissRequest,
                    accessibilityIdentifier: TestTags.shared.MAP_LABEL_SCALE_CLOSE_BUTTON
                )
            }
            sectionHeader(
                title: strings.get(id: SharedRes.strings().map_text_size_title),
                info: strings.get(id: SharedRes.strings().map_text_size_info)
            )
            HStack(spacing: 12) {
                Image(systemName: "textformat.size.smaller")
                    .accessibilityHidden(true)
                Slider(
                    value: Binding(
                        get: { displayedFactor },
                        set: { updateFactor($0) }
                    ),
                    in: Double(MapLabelScale.companion.MIN_FACTOR)...Double(MapLabelScale.companion.MAX_FACTOR),
                    step: 1 / Double(MapLabelScale.companion.FACTOR_STEPS),
                    onEditingChanged: onEditingChanged
                )
                .accessibilityLabel(strings.get(id: SharedRes.strings().map_text_size_title))
                .accessibilityValue(percentText)
                .accessibilityIdentifier(TestTags.shared.MAP_LABEL_SCALE_SLIDER)
                Image(systemName: "textformat.size.larger")
                    .font(.title2)
                    .accessibilityHidden(true)
                Text(percentText)
                    .font(.body.monospacedDigit())
                    .frame(minWidth: SharedDimens.shared.MAP_LABEL_SCALE_PERCENT_MIN_WIDTH, alignment: .trailing)
                    .accessibilityHidden(true)
            }
            sectionHeader(
                title: strings.get(id: SharedRes.strings().map_tile_scale_title),
                info: strings.get(id: SharedRes.strings().map_tile_scale_info)
            )
            .padding(.top, 8)
            tileScalePicker
            hikingLayerRow
                .padding(.top, 8)
        }
    }

    private var hikingLayerRow: some View {
        Button(action: onHikingLayerClick) {
            HStack(spacing: 12) {
                Image(uiImage: SharedRes.images().ic_layers_hiking.toUIImage()!)
                    .resizable()
                    .scaledToFill()
                    .frame(width: Dimens.hikingLayerSettingsImageSize, height: Dimens.hikingLayerSettingsImageSize)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(strings.get(id: SharedRes.strings().map_hiking_layer_title))
                        .font(.headline)
                    Text(strings.get(id: SharedRes.strings().map_hiking_layer_summary))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                Spacer()
                Image(systemName: "chevron.forward")
                    .foregroundStyle(.secondary)
                    .accessibilityHidden(true)
            }
            .padding(12)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .glassBackground(.regular, in: RoundedRectangle(cornerRadius: 16, style: .continuous), interactive: true)
        .accessibilityIdentifier(TestTags.shared.MAP_HIKING_LAYER_SETTINGS_ROW)
    }

    private var tileScalePicker: some View {
        Picker(
            strings.get(id: SharedRes.strings().map_tile_scale_title),
            selection: Binding(get: { tileScale }, set: { onTileScaleSelected($0) })
        ) {
            ForEach([MapTileScale.normal, MapTileScale.large], id: \.self) { option in
                Text(title(option))
                    .tag(option)
                    .accessibilityIdentifier(testTag(option))
            }
        }
        .pickerStyle(.segmented)
    }

    private func sectionHeader(title: String, info: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Text(info)
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private func title(_ tileScale: MapTileScale) -> String {
        switch tileScale {
        case .normal: strings.get(id: SharedRes.strings().map_tile_scale_normal)
        case .large: strings.get(id: SharedRes.strings().map_tile_scale_large)
        }
    }

    private func testTag(_ tileScale: MapTileScale) -> String {
        switch tileScale {
        case .normal: TestTags.shared.MAP_TILE_SCALE_NORMAL
        case .large: TestTags.shared.MAP_TILE_SCALE_LARGE
        }
    }

    private func updateFactor(_ factor: Double) {
        draggedFactor = factor
        onFactorChanged(Float(factor))
        // VoiceOver adjustments change the value without an editing session
        if !isEditing {
            commit()
        }
    }

    private func onEditingChanged(_ editing: Bool) {
        isEditing = editing
        if !editing {
            commit()
        }
    }

    private func commit() {
        guard let factor = draggedFactor else { return }
        onFactorCommitted(Float(factor))
        draggedFactor = nil
    }
}

#Preview("Phone text size") {
    MapLabelScaleSheetView(
        strings: Strings(),
        labelScale: MapLabelScale.companion.DEFAULT,
        tileScale: .normal,
        onFactorChanged: { _ in },
        onFactorCommitted: { _ in },
        onTileScaleSelected: { _ in },
        onHikingLayerClick: {},
        onDismissRequest: {}
    )
}

#Preview("Custom") {
    MapLabelScaleSheetView(
        strings: Strings(),
        labelScale: MapLabelScale(followSystem: false, factor: 1.5),
        tileScale: .large,
        onFactorChanged: { _ in },
        onFactorCommitted: { _ in },
        onTileScaleSelected: { _ in },
        onHikingLayerClick: {},
        onDismissRequest: {}
    )
    .preferredColorScheme(.dark)
}
