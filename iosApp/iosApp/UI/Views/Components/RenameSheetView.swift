import Shared
import SwiftUI

struct RenameSheetTexts {
    let title: StringResource
    let label: StringResource
    let cancel: StringResource
    let save: StringResource
}

struct RenameSheetIdentifiers {
    let sheet: String
    let name: String
    let done: String
}

struct RenameSheetView: View {
    let strings: Strings
    let texts: RenameSheetTexts
    let identifiers: RenameSheetIdentifiers
    let isNameValid: (String) -> Bool
    let onDone: (_ name: String) -> Void
    let onCancel: () -> Void

    @State private var name: String
    @FocusState private var isNameFocused: Bool
    @State private var contentHeight: CGFloat = 200

    private let initialName: String
    private let primaryColor = Color(SharedRes.colors().primary.getUIColor())

    init(
        strings: Strings,
        texts: RenameSheetTexts,
        identifiers: RenameSheetIdentifiers,
        initialName: String,
        isNameValid: @escaping (String) -> Bool,
        onDone: @escaping (_ name: String) -> Void,
        onCancel: @escaping () -> Void
    ) {
        self.strings = strings
        self.texts = texts
        self.identifiers = identifiers
        self.isNameValid = isNameValid
        self.onDone = onDone
        self.onCancel = onCancel
        self.initialName = initialName
        _name = State(initialValue: initialName)
    }

    private var isSaveEnabled: Bool {
        isNameValid(name)
    }

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 0) {
                FormSheetSectionHeader(text: strings.get(id: texts.label))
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
            .navigationTitle(strings.get(id: texts.title))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { cancelButton }
                ToolbarItem(placement: .confirmationAction) { doneButton }
            }
        }
        .presentationDetents([.height(contentHeight)])
        .presentationDragIndicator(.hidden)
        .onAppear { isNameFocused = true }
        .accessibilityIdentifier(identifiers.sheet)
    }

    private var nameField: some View {
        TextField(initialName, text: $name)
            .focused($isNameFocused)
            .submitLabel(.done)
            .onSubmit(save)
            .accessibilityIdentifier(identifiers.name)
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
                .accessibilityLabel(strings.get(id: texts.cancel))
        } else {
            Button(strings.get(id: texts.cancel), action: onCancel)
        }
    }

    @ViewBuilder
    private var doneButton: some View {
        if #available(iOS 26, *) {
            Button(role: .confirm, action: save)
                .tint(primaryColor)
                .disabled(!isSaveEnabled)
                .accessibilityLabel(strings.get(id: texts.save))
                .accessibilityIdentifier(identifiers.done)
        } else {
            Button(strings.get(id: texts.save), action: save)
                .fontWeight(.semibold)
                .tint(primaryColor)
                .disabled(!isSaveEnabled)
                .accessibilityIdentifier(identifiers.done)
        }
    }
}

#Preview {
    Color.green.opacity(0.3)
        .ignoresSafeArea()
        .sheet(isPresented: .constant(true)) {
            RenameSheetView(
                strings: Strings(),
                texts: RenameSheetTexts(
                    title: SharedRes.strings().offline_areas_rename_title,
                    label: SharedRes.strings().offline_areas_rename_name,
                    cancel: SharedRes.strings().offline_areas_rename_cancel,
                    save: SharedRes.strings().offline_areas_rename_save
                ),
                identifiers: RenameSheetIdentifiers(sheet: "", name: "", done: ""),
                initialName: "Pilisszentkereszt",
                isNameValid: { !$0.trimmingCharacters(in: .whitespaces).isEmpty },
                onDone: { _ in },
                onCancel: {}
            )
        }
}
