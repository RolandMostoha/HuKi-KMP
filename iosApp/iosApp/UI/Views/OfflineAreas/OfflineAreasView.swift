import Shared
import SwiftUI

enum OfflineAreasRoute: Hashable {
    case offlineAreas
}

struct OfflineAreasView: View {
    let onOpenArea: (String) -> Void
    let onOpenManualArea: (_ name: String, _ sourceReference: String) -> Void
    let onDrawArea: () -> Void
    let onOpenGuide: () -> Void

    @StateObject private var holder = ViewModelHolder(KoinViewModelProvider.shared.getOfflineAreasViewModel)
    private var viewModel: OfflineAreasViewModel { holder.viewModel }
    @State private var showDeleteConfirm = false
    @State private var showDeleteAllConfirm = false
    @State private var showRefreshConfirm = false
    @State private var renameItem: RenameItem?
    @Environment(\.dismiss) private var dismiss

    private let strings = Strings()

    var body: some View {
        Observing(viewModel.uiState) { uiState in
            OfflineAreasContentView(
                strings: strings,
                uiState: uiState,
                onEvent: { viewModel.onEvent(event: $0) }
            )
            .animation(.easeInOut, value: uiState.isLoading)
            .animation(.easeInOut, value: uiState.areas.map(\.id))
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_SCREEN_ROOT)
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) { backButton }
                ToolbarItem(placement: .topBarTrailing) { newAreaButton }
                if #available(iOS 26, *) {
                    ToolbarSpacer(.fixed, placement: .topBarTrailing)
                }
                ToolbarItem(placement: .topBarTrailing) { optionsMenu(canDeleteAll: uiState.canDeleteAll) }
            }
            .task {
                viewModel.onEvent(event: OfflineAreasUiEventsScreenViewed.shared)
            }
            .task {
                for await effect in viewModel.uiEffects {
                    handleEffect(effect)
                }
            }
            .alert(
                strings.get(id: SharedRes.strings().offline_areas_delete_dialog_title),
                isPresented: $showDeleteConfirm,
                presenting: uiState.pendingDelete
            ) { _ in
                Button(strings.get(id: SharedRes.strings().offline_areas_action_delete), role: .destructive) {
                    viewModel.onEvent(event: OfflineAreasUiEventsDeleteConfirmed.shared)
                }
                .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_DELETE_DIALOG_CONFIRM_BUTTON)
                Button(strings.get(id: SharedRes.strings().gpx_collection_delete_dialog_cancel), role: .cancel) {
                    viewModel.onEvent(event: OfflineAreasUiEventsDeleteDismissed.shared)
                }
            } message: { area in
                Text(strings.get(id: SharedRes.strings().offline_areas_delete_dialog_message, args: [area.name]))
            }
            .onChange(of: uiState.pendingDelete != nil) { _, newValue in
                showDeleteConfirm = newValue
            }
            .alert(
                strings.get(id: SharedRes.strings().offline_areas_refresh_dialog_title),
                isPresented: $showRefreshConfirm,
                presenting: uiState.pendingRefresh
            ) { _ in
                Button(strings.get(id: SharedRes.strings().offline_areas_refresh_dialog_confirm)) {
                    viewModel.onEvent(event: OfflineAreasUiEventsRefreshConfirmed.shared)
                }
                .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_REFRESH_DIALOG_CONFIRM_BUTTON)
                Button(strings.get(id: SharedRes.strings().gpx_collection_delete_dialog_cancel), role: .cancel) {
                    viewModel.onEvent(event: OfflineAreasUiEventsRefreshDismissed.shared)
                }
            } message: { area in
                Text(strings.get(id: SharedRes.strings().offline_areas_refresh_dialog_message, args: [area.name]))
            }
            .onChange(of: uiState.pendingRefresh != nil) { _, newValue in
                showRefreshConfirm = newValue
            }
            .alert(
                strings.get(id: SharedRes.strings().offline_areas_delete_all_dialog_title),
                isPresented: $showDeleteAllConfirm
            ) {
                Button(strings.get(id: SharedRes.strings().offline_areas_action_delete), role: .destructive) {
                    viewModel.onEvent(event: OfflineAreasUiEventsDeleteAllConfirmed.shared)
                }
                .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_DELETE_ALL_DIALOG_CONFIRM_BUTTON)
                Button(strings.get(id: SharedRes.strings().gpx_collection_delete_dialog_cancel), role: .cancel) {
                    viewModel.onEvent(event: OfflineAreasUiEventsDeleteAllDismissed.shared)
                }
            } message: {
                Text(strings.get(id: SharedRes.strings().offline_areas_delete_all_dialog_message))
            }
            .onChange(of: uiState.isDeleteAllPending) { _, newValue in
                showDeleteAllConfirm = newValue
            }
            .onChange(of: uiState.pendingRename?.id) { _, _ in
                renameItem = uiState.pendingRename.map(RenameItem.init)
            }
            .sheet(item: $renameItem, onDismiss: dismissRename) { item in
                RenameSheetView(
                    strings: strings,
                    texts: RenameSheetTexts(
                        title: SharedRes.strings().offline_areas_rename_title,
                        label: SharedRes.strings().offline_areas_rename_name,
                        cancel: SharedRes.strings().offline_areas_rename_cancel,
                        save: SharedRes.strings().offline_areas_rename_save
                    ),
                    identifiers: RenameSheetIdentifiers(
                        sheet: TestTags.shared.OFFLINE_AREAS_RENAME_SHEET,
                        name: TestTags.shared.OFFLINE_AREAS_RENAME_NAME,
                        done: TestTags.shared.OFFLINE_AREAS_RENAME_DONE
                    ),
                    initialName: item.area.name,
                    isNameValid: { OfflineAreaItem.companion.isValidName(name: $0) },
                    onDone: { viewModel.onEvent(event: OfflineAreasUiEventsRenameConfirmed(name: $0)) },
                    onCancel: dismissRename
                )
            }
        }
    }

    private func dismissRename() {
        viewModel.onEvent(event: OfflineAreasUiEventsRenameDismissed.shared)
    }

    private var backButton: some View {
        Button(
            action: { viewModel.onEvent(event: OfflineAreasUiEventsBackClicked.shared) },
            label: {
                Label(strings.get(id: SharedRes.strings().gpx_collection_a11y_back), systemImage: "chevron.backward")
                    .fontWeight(.semibold)
                    .foregroundStyle(.primary)
            }
        )
        .labelStyle(.iconOnly)
        .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_BACK_BUTTON)
    }

    private var newAreaButton: some View {
        Button {
            viewModel.onEvent(event: OfflineAreasUiEventsAddClicked.shared)
        } label: {
            Label(strings.get(id: SharedRes.strings().offline_areas_option_new_area), systemImage: "plus")
                .fontWeight(.semibold)
                .foregroundStyle(.primary)
        }
        .labelStyle(.iconOnly)
        .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_OPTION_NEW_AREA)
    }

    private func optionsMenu(canDeleteAll: Bool) -> some View {
        Menu {
            Button {
                viewModel.onEvent(event: OfflineAreasUiEventsGuideClicked.shared)
            } label: {
                Label(
                    strings.get(id: SharedRes.strings().offline_areas_option_guide),
                    systemImage: "questionmark.circle"
                )
            }
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_OPTION_GUIDE)
            if canDeleteAll {
                Button(role: .destructive) {
                    viewModel.onEvent(event: OfflineAreasUiEventsDeleteAllClicked.shared)
                } label: {
                    Label(strings.get(id: SharedRes.strings().offline_areas_option_delete_all), systemImage: "trash")
                }
                .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_OPTION_DELETE_ALL)
            }
        } label: {
            Label(strings.get(id: SharedRes.strings().offline_areas_a11y_options), systemImage: "ellipsis")
                .fontWeight(.semibold)
                .foregroundStyle(.primary)
        }
        .labelStyle(.iconOnly)
        .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_OPTIONS_BUTTON)
    }

    private func handleEffect(_ effect: OfflineAreasUiEffects) {
        switch onEnum(of: effect) {
        case .navigateBack:
            dismiss()
        case .openArea(let effect):
            onOpenArea(effect.gpxFileUri)
        case .openManualArea(let effect):
            onOpenManualArea(effect.name, effect.sourceReference)
        case .drawArea:
            onDrawArea()
        case .navigateToOfflineGuide:
            onOpenGuide()
        }
    }
}

struct OfflineAreasContentView: View {
    let strings: Strings
    let uiState: OfflineAreasUiState
    let onEvent: (OfflineAreasUiEvents) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                Text(strings.get(id: SharedRes.strings().offline_areas_title))
                    .font(.largeTitle.weight(.bold))
                    .padding(.horizontal, 16)
                    .padding(.top, 4)
                    .padding(.bottom, 12)
                if let storage = uiState.storage {
                    OfflineStorageCard(strings: strings, storage: storage)
                        .padding(.horizontal, 16)
                }
                if uiState.isLoading {
                    ProgressView()
                        .controlSize(.large)
                        .frame(maxWidth: .infinity, minHeight: 320)
                        .transition(.opacity)
                } else if uiState.areas.isEmpty {
                    emptyView
                        .transition(.opacity)
                } else {
                    areaList
                        .transition(.opacity)
                }
            }
            .padding(.bottom, 24)
            .readableWidth()
        }
        .background(Color(.systemGroupedBackground))
    }

    private var areaList: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(areaCount)
                .font(.footnote)
                .foregroundStyle(.secondary)
                .textCase(.uppercase)
                .padding(.horizontal, 16)
            VStack(spacing: 0) {
                ForEach(Array(uiState.areas.enumerated()), id: \.element.id) { index, area in
                    OfflineAreaRow(
                        strings: strings,
                        area: area,
                        onOpen: { onEvent(OfflineAreasUiEventsOpenClicked(area: area)) },
                        onRefresh: { onEvent(OfflineAreasUiEventsRefreshClicked(area: area)) },
                        onRename: { onEvent(OfflineAreasUiEventsRenameClicked(area: area)) },
                        onDelete: { onEvent(OfflineAreasUiEventsDeleteClicked(area: area)) }
                    )
                    if index != uiState.areas.count - 1 {
                        Divider().padding(.leading, 72)
                    }
                }
            }
            .background(
                Color(.secondarySystemGroupedBackground),
                in: RoundedRectangle(cornerRadius: 20, style: .continuous)
            )
        }
        .padding(.horizontal, 16)
        .padding(.top, 24)
    }

    private var emptyView: some View {
        VStack(spacing: 16) {
            InfoView(
                strings: strings,
                infoViewData: InfoViewData(
                    infoViewType: .success,
                    icon: SharedRes.images().ic_no_internet,
                    title: SharedRes.strings().offline_areas_empty_title,
                    message: SharedRes.strings().offline_areas_empty_message
                )
            )
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_EMPTY_VIEW)
            Button(strings.get(id: SharedRes.strings().offline_areas_empty_guide)) {
                onEvent(OfflineAreasUiEventsGuideClicked.shared)
            }
            .font(.body.weight(.semibold))
            .tint(Color(SharedRes.colors().primary.getUIColor()))
            .frame(minHeight: 44)
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_EMPTY_GUIDE_BUTTON)
        }
        .padding(.horizontal, 16)
        .padding(.top, 48)
    }

    private var areaCount: String {
        let count = uiState.areas.count
        return count == 1
            ? strings.get(id: SharedRes.strings().offline_areas_count_single)
            : strings.get(id: SharedRes.strings().offline_areas_count, args: [count])
    }
}

private struct RenameItem: Identifiable {
    let area: OfflineAreaItem
    var id: String { area.id }
}
