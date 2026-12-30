import Shared
import SwiftUI

struct GpxRenameView: View {
    let strings: Strings
    let fileName: String
    let onDone: (_ name: String) -> Void
    let onCancel: () -> Void

    var body: some View {
        RenameSheetView(
            strings: strings,
            texts: RenameSheetTexts(
                title: SharedRes.strings().gpx_collection_rename_title,
                label: SharedRes.strings().gpx_collection_rename_name,
                cancel: SharedRes.strings().gpx_collection_rename_cancel,
                save: SharedRes.strings().gpx_collection_rename_save
            ),
            identifiers: RenameSheetIdentifiers(
                sheet: TestTags.shared.GPX_COLLECTION_RENAME_SHEET,
                name: TestTags.shared.GPX_COLLECTION_RENAME_NAME,
                done: TestTags.shared.GPX_COLLECTION_RENAME_DONE
            ),
            initialName: GpxFileNameMapperKt.toGpxBaseName(fileName),
            isNameValid: { GpxFileNameMapperKt.toGpxFileName($0) != nil },
            onDone: onDone,
            onCancel: onCancel
        )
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
