import Shared
import SwiftUI

struct GpxRenameView: View {
    let strings: Strings
    let onDone: (_ name: String) -> Void
    let onCancel: () -> Void

    @State private var name: String
    @FocusState private var isNameFocused: Bool
    @State private var contentHeight: CGFloat = 200

    private let baseName: String
    private let primaryColor = Color(SharedRes.colors().primary.getUIColor())

    init(
        strings: Strings,
        fileName: String,
        onDone: @escaping (_ name: String) -> Void,
        onCancel: @escaping () -> Void
    ) {
        self.strings = strings
        self.onDone = onDone
        self.onCancel = onCancel
        let baseName = GpxFileNameMapperKt.toGpxBaseName(fileName)
        self.baseName = baseName
        _name = State(initialValue: baseName)
    }

    private var isSaveEnabled: Bool {
        GpxFileNameMapperKt.toGpxFileName(name) != nil
    }

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 0) {
                FormSheetSectionHeader(text: strings.get(id: SharedRes.strings().gpx_collection_rename_name))
                nameField
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 24)
            .fixedSize(horizontal: false, vertical: true)
            // The navigation bar is the content's top safe area, so the sheet fits both
            .onGeometryChange(for: CGFloat.self) { $0.size.height + $0.safeAreaInsets.top } action: { height in
                contentHeight = height
            }
            .frame(maxHeight: .infinity, alignment: .top)
            .navigationTitle(strings.get(id: SharedRes.strings().gpx_collection_rename_title))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { cancelButton }
                ToolbarItem(placement: .confirmationAction) { doneButton }
            }
        }
        .presentationDetents([.height(contentHeight)])
        .presentationDragIndicator(.hidden)
        .onAppear { isNameFocused = true }
        .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_RENAME_SHEET)
    }

    private var nameField: some View {
        TextField(baseName, text: $name)
            .focused($isNameFocused)
            .submitLabel(.done)
            .onSubmit(save)
            .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_RENAME_NAME)
            .padding(.trailing, name.isEmpty ? 0 : FormSheetField.clearButtonInset)
            .formSheetFieldStyle()
            .overlay(alignment: .trailing) {
                if !name.isEmpty {
                    FormSheetClearButton(strings: strings) { name = "" }
                }
            }
    }

    private func save() {
        guard isSaveEnabled else { return }
        onDone(name)
    }

    @ViewBuilder
    private var cancelButton: some View {
        if #available(iOS 26, *) {
            Button(role: .close, action: onCancel)
                .accessibilityLabel(strings.get(id: SharedRes.strings().gpx_collection_rename_cancel))
        } else {
            Button(strings.get(id: SharedRes.strings().gpx_collection_rename_cancel), action: onCancel)
        }
    }

    @ViewBuilder
    private var doneButton: some View {
        if #available(iOS 26, *) {
            Button(role: .confirm, action: save)
                .tint(primaryColor)
                .disabled(!isSaveEnabled)
                .accessibilityLabel(strings.get(id: SharedRes.strings().gpx_collection_rename_save))
                .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_RENAME_DONE)
        } else {
            Button(strings.get(id: SharedRes.strings().gpx_collection_rename_save), action: save)
                .fontWeight(.semibold)
                .tint(primaryColor)
                .disabled(!isSaveEnabled)
                .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_RENAME_DONE)
        }
    }
}

#Preview {
    Color.green.opacity(0.3)
        .ignoresSafeArea()
        .sheet(isPresented: .constant(true)) {
            GpxRenameView(
                strings: Strings(),
                fileName: "OKT-15 Rozália téglagyár – Dobogókő.gpx",
                onDone: { _ in },
                onCancel: {}
            )
        }
}
