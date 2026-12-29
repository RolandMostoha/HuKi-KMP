import Shared
import SwiftUI

struct HikingLayerSettingsSheetView: View {
    let strings: Strings
    let settings: HikingLayerSettings
    let onEvent: (MapScaleUiEvents) -> Void
    let onBack: () -> Void
    let onDismissRequest: () -> Void
    /// A floating sheet has no home indicator area below its content to lend it room.
    var isFloating = false

    @State private var contentHeight = Dimens.mapLabelScaleDetentHeight

    private static let headerIconSize: CGFloat = 24

    var body: some View {
        ScrollView {
            content
                .padding(.horizontal, 20)
                .padding(.top, 20)
                .padding(.bottom, isFloating ? 20 : 8)
                .onGeometryChange(for: CGFloat.self, of: { $0.size.height }, action: { contentHeight = $0 })
        }
        .scrollBounceBehavior(.basedOnSize)
        .accessibilityIdentifier(TestTags.shared.HIKING_LAYER_SETTINGS_SHEET)
        .presentationDetents([.height(contentHeight)])
        .presentationBackgroundInteraction(.enabled(upThrough: .height(contentHeight)))
    }

    private var content: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack(spacing: 8) {
                GlassIconButton(
                    systemName: "chevron.backward",
                    accessibilityLabel: strings.get(id: SharedRes.strings().map_hiking_layer_a11y_back),
                    accessibilityIdentifier: TestTags.shared.MAP_HIKING_LAYER_BACK_BUTTON,
                    iconSize: Self.headerIconSize,
                    action: onBack
                )
                Text(strings.get(id: SharedRes.strings().map_hiking_layer_title))
                    .font(.title2)
                    .fontWeight(.bold)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
                    .frame(maxWidth: .infinity)
                    .accessibilityAddTraits(.isHeader)
                CloseButton(
                    action: onDismissRequest,
                    accessibilityIdentifier: TestTags.shared.MAP_LABEL_SCALE_CLOSE_BUTTON,
                    iconSize: Self.headerIconSize
                )
            }
            HikingFactorSlider(
                strings: strings,
                title: strings.get(id: SharedRes.strings().map_hiking_line_width_title),
                factor: settings.lineWidthFactor,
                onChanged: { onEvent(MapScaleUiEventsHikingLineWidthChanged(factor: $0)) },
                onCommitted: { onEvent(MapScaleUiEventsHikingLineWidthCommitted(factor: $0)) },
                accessibilityIdentifier: TestTags.shared.MAP_HIKING_LINE_WIDTH_SLIDER
            )
            HikingFactorSlider(
                strings: strings,
                title: strings.get(id: SharedRes.strings().map_hiking_sign_size_title),
                factor: settings.signScaleFactor,
                onChanged: { onEvent(MapScaleUiEventsHikingSignScaleChanged(factor: $0)) },
                onCommitted: { onEvent(MapScaleUiEventsHikingSignScaleCommitted(factor: $0)) },
                accessibilityIdentifier: TestTags.shared.MAP_HIKING_SIGN_SIZE_SLIDER
            )
            HikingToggle(
                title: strings.get(id: SharedRes.strings().map_hiking_color_by_jel_title),
                info: strings.get(id: SharedRes.strings().map_hiking_color_by_jel_info),
                isOn: settings.colorByJel,
                onChanged: { onEvent(MapScaleUiEventsHikingColorByJelChanged(enabled: $0)) },
                accessibilityIdentifier: TestTags.shared.MAP_HIKING_COLOR_BY_JEL_SWITCH
            )
            HikingToggle(
                title: strings.get(id: SharedRes.strings().map_hiking_mtb_routes_title),
                info: strings.get(id: SharedRes.strings().map_hiking_mtb_routes_info),
                isOn: settings.showMtbRoutes,
                onChanged: { onEvent(MapScaleUiEventsHikingMtbRoutesChanged(visible: $0)) },
                accessibilityIdentifier: TestTags.shared.MAP_HIKING_MTB_ROUTES_SWITCH
            )
        }
    }
}

private struct HikingToggle: View {
    let title: String
    let info: String
    let isOn: Bool
    let onChanged: (Bool) -> Void
    let accessibilityIdentifier: String

    var body: some View {
        Toggle(isOn: Binding(get: { isOn }, set: { onChanged($0) })) {
            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.headline)
                Text(info)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 2)
        .accessibilityIdentifier(accessibilityIdentifier)
    }
}

private struct HikingFactorSlider: View {
    let strings: Strings
    let title: String
    let factor: Float
    let onChanged: (Float) -> Void
    let onCommitted: (Float) -> Void
    let accessibilityIdentifier: String

    @State private var draggedFactor: Double?
    @State private var isEditing = false

    private var displayedFactor: Double { draggedFactor ?? Double(factor) }

    private var percentText: String {
        let percent = HikingLayerSettings.companion.toPercent(factor: Float(displayedFactor))
        return strings.get(id: SharedRes.strings().map_label_scale_percent, args: [percent])
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(title)
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                Spacer()
                Text(percentText)
                    .font(.body.monospacedDigit())
                    .accessibilityHidden(true)
            }
            Slider(
                value: Binding(get: { displayedFactor }, set: { update($0) }),
                in: Double(HikingLayerSettings.companion.MIN_FACTOR)...Double(HikingLayerSettings.companion.MAX_FACTOR),
                step: Double(HikingLayerSettings.companion.FACTOR_STEP),
                onEditingChanged: { editing in
                    isEditing = editing
                    if !editing { commit() }
                }
            )
            .accessibilityLabel(title)
            .accessibilityValue(percentText)
            .accessibilityIdentifier(accessibilityIdentifier)
        }
    }

    private func update(_ value: Double) {
        draggedFactor = value
        onChanged(Float(value))
        // VoiceOver adjustments change the value without an editing session
        if !isEditing { commit() }
    }

    private func commit() {
        guard let value = draggedFactor else { return }
        onCommitted(Float(value))
        draggedFactor = nil
    }
}

#Preview {
    HikingLayerSettingsSheetView(
        strings: Strings(),
        settings: HikingLayerSettings(
            lineWidthFactor: 1.5,
            signScaleFactor: 1.25,
            colorByJel: true,
            showMtbRoutes: false
        ),
        onEvent: { _ in },
        onBack: {},
        onDismissRequest: {}
    )
}
