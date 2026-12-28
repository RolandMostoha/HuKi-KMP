import Shared
import SwiftUI

enum SettingsRoute: Hashable {
    case settings
}

struct SettingsView: View {
    let onMapLabelScaleClicked: () -> Void
    let onHikingLayerSettingsClicked: () -> Void

    @StateObject private var holder = ViewModelHolder(KoinViewModelProvider.shared.getSettingsViewModel)
    private var viewModel: SettingsViewModel { holder.viewModel }
    @State private var showClearMapCacheConfirm = false
    @Environment(\.dismiss) private var dismiss

    private let strings = Strings()

    var body: some View {
        Observing(viewModel.uiState) { uiState in
            Form {
                Section(strings.get(id: SharedRes.strings().settings_section_appearance)) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text(strings.get(id: SharedRes.strings().settings_theme_title))
                        SettingsThemePickerView(
                            strings: strings,
                            selectedThemeMode: uiState.themeMode,
                            onThemeModeSelected: { themeMode in
                                let event = SettingsUiEventsThemeModeSelected(themeMode: themeMode)
                                viewModel.onEvent(event: event)
                            }
                        )
                    }
                }
                Section(strings.get(id: SharedRes.strings().settings_section_map_labels)) {
                    SettingsNavigationRow(
                        title: strings.get(id: SharedRes.strings().map_label_scale_title),
                        description: strings.get(id: SharedRes.strings().settings_map_label_scale_description),
                        icon: .system("textformat.size"),
                        testTag: TestTags.shared.SETTINGS_MAP_LABEL_SCALE_ROW,
                        onClick: { viewModel.onEvent(event: SettingsUiEventsMapLabelScaleClicked.shared) }
                    )
                    SettingsNavigationRow(
                        title: strings.get(id: SharedRes.strings().map_hiking_layer_title),
                        description: strings.get(id: SharedRes.strings().map_hiking_layer_summary),
                        icon: .template(SharedRes.images().ic_trail_sign.toUIImage()!),
                        testTag: TestTags.shared.SETTINGS_HIKING_LAYER_SETTINGS_ROW,
                        onClick: { viewModel.onEvent(event: SettingsUiEventsHikingLayerSettingsClicked.shared) }
                    )
                }
                Section(strings.get(id: SharedRes.strings().settings_section_map_controls)) {
                    SettingsToggleRow(
                        title: strings.get(id: SharedRes.strings().settings_zoom_controls_title),
                        description: strings.get(id: SharedRes.strings().settings_zoom_controls_description),
                        isOn: uiState.mapZoomControlsVisible,
                        testTag: TestTags.shared.SETTINGS_ZOOM_CONTROLS_TOGGLE,
                        onToggle: { viewModel.onEvent(event: SettingsUiEventsMapZoomControlsToggled(visible: $0)) }
                    )
                    SettingsToggleRow(
                        title: strings.get(id: SharedRes.strings().settings_map_rotation_title),
                        description: strings.get(id: SharedRes.strings().settings_map_rotation_description),
                        isOn: uiState.mapRotationEnabled,
                        testTag: TestTags.shared.SETTINGS_MAP_ROTATION_TOGGLE,
                        onToggle: { viewModel.onEvent(event: SettingsUiEventsMapRotationToggled(enabled: $0)) }
                    )
                }
                Section(strings.get(id: SharedRes.strings().settings_section_gpx)) {
                    SettingsToggleRow(
                        title: strings.get(id: SharedRes.strings().settings_gpx_distances_title),
                        description: strings.get(id: SharedRes.strings().settings_gpx_distances_description),
                        isOn: uiState.gpxDistancesVisible,
                        testTag: TestTags.shared.SETTINGS_GPX_DISTANCES_TOGGLE,
                        onToggle: { viewModel.onEvent(event: SettingsUiEventsGpxDistancesToggled(visible: $0)) }
                    )
                    SettingsToggleRow(
                        title: strings.get(id: SharedRes.strings().settings_gpx_slope_colors_title),
                        description: strings.get(id: SharedRes.strings().settings_gpx_slope_colors_description),
                        isOn: uiState.gpxSlopeColorsVisible,
                        testTag: TestTags.shared.SETTINGS_GPX_SLOPE_COLORS_TOGGLE,
                        onToggle: { viewModel.onEvent(event: SettingsUiEventsGpxSlopeColorsToggled(visible: $0)) }
                    )
                }
                Section(strings.get(id: SharedRes.strings().settings_section_storage)) {
                    SettingsActionRow(
                        title: strings.get(id: SharedRes.strings().settings_clear_map_cache_title),
                        description: strings.get(id: SharedRes.strings().settings_clear_map_cache_description),
                        systemImage: "eraser",
                        role: .destructive,
                        testTag: TestTags.shared.SETTINGS_CLEAR_MAP_CACHE_ROW,
                        onClick: { viewModel.onEvent(event: SettingsUiEventsClearMapCacheClicked.shared) }
                    )
                }
            }
            .alert(
                strings.get(id: SharedRes.strings().settings_clear_map_cache_dialog_title),
                isPresented: $showClearMapCacheConfirm
            ) {
                Button(strings.get(id: SharedRes.strings().settings_clear_map_cache_confirm), role: .destructive) {
                    viewModel.onEvent(event: SettingsUiEventsClearMapCacheConfirmed.shared)
                }
                .accessibilityIdentifier(TestTags.shared.SETTINGS_CLEAR_MAP_CACHE_CONFIRM_BUTTON)
                Button(strings.get(id: SharedRes.strings().gpx_collection_delete_dialog_cancel), role: .cancel) {
                    viewModel.onEvent(event: SettingsUiEventsClearMapCacheDismissed.shared)
                }
            } message: {
                Text(strings.get(id: SharedRes.strings().settings_clear_map_cache_dialog_message))
            }
            .onChange(of: uiState.isClearMapCachePending) { _, newValue in
                showClearMapCacheConfirm = newValue
            }
            .accessibilityIdentifier(TestTags.shared.SETTINGS_SCREEN_ROOT)
            .navigationTitle(strings.get(id: SharedRes.strings().settings_title))
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(
                        action: { viewModel.onEvent(event: SettingsUiEventsBackClicked.shared) },
                        label: {
                            Label(
                                strings.get(id: SharedRes.strings().settings_a11y_back),
                                systemImage: "chevron.backward"
                            )
                            .fontWeight(.semibold)
                            .foregroundStyle(.primary)
                        }
                    )
                    .labelStyle(.iconOnly)
                    .accessibilityIdentifier(TestTags.shared.SETTINGS_BACK_BUTTON)
                }
            }
            .task {
                viewModel.onEvent(event: SettingsUiEventsScreenViewed.shared)
            }
            .task {
                for await effect in viewModel.uiEffects {
                    handleEffect(effect)
                }
            }
        }
    }

    private func handleEffect(_ effect: SettingsUiEffects) {
        switch onEnum(of: effect) {
        case .navigateBack:
            dismiss()
        case .navigateToMapLabelScale:
            onMapLabelScaleClicked()
        case .navigateToHikingLayerSettings:
            onHikingLayerSettingsClicked()
        }
    }
}
