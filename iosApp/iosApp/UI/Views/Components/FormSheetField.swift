import Shared
import SwiftUI

/// Text field styling of the small edit sheets, e.g. renaming a planner stop or a GPX file.
enum FormSheetField {
    static let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)
    static let sectionInset: CGFloat = 16
    static let clearButtonInset: CGFloat = 24
}

struct FormSheetSectionHeader: View {
    let text: String

    var body: some View {
        Text(text)
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(.secondary)
            .padding(.horizontal, FormSheetField.sectionInset)
            .padding(.bottom, 8)
    }
}

struct FormSheetClearButton: View {
    let strings: Strings
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: "xmark.circle.fill")
                .font(.system(size: 18))
                .foregroundStyle(.tertiary)
                .padding(.trailing, 14)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(strings.get(id: SharedRes.strings().a11y_clear_text))
    }
}

extension View {
    /// Solid like grouped list rows, since the glass sheet behind would wash the fields out.
    func formSheetFieldStyle() -> some View {
        padding(.horizontal, 16)
            .padding(.vertical, 14)
            .background(Color(.secondarySystemGroupedBackground), in: FormSheetField.shape)
    }
}

#Preview {
    VStack(alignment: .leading, spacing: 0) {
        FormSheetSectionHeader(text: "Name")
        Text("Háromkő-hegy")
            .frame(maxWidth: .infinity, alignment: .leading)
            .formSheetFieldStyle()
            .overlay(alignment: .trailing) {
                FormSheetClearButton(strings: Strings()) {}
            }
    }
    .padding()
}
