import Shared
import SwiftUI

struct GpxFileMenuActions: View {
    let strings: Strings
    let isReplanVisible: Bool
    let isRenameVisible: Bool
    let onOpen: () -> Void
    let onReplan: () -> Void
    let onRename: () -> Void
    let onShare: () -> Void
    let onDelete: () -> Void

    var body: some View {
        Button(action: onOpen) {
            Label(strings.get(id: SharedRes.strings().gpx_collection_action_open), systemImage: "map")
        }
        .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_ITEM_OPEN_BUTTON)
        if isReplanVisible {
            Button(action: onReplan) {
                Label(
                    strings.get(id: SharedRes.strings().gpx_collection_action_replan),
                    systemImage: "arrow.triangle.turn.up.right.diamond"
                )
            }
            .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_ITEM_REPLAN_BUTTON)
        }
        if isRenameVisible {
            Button(action: onRename) {
                Label(strings.get(id: SharedRes.strings().gpx_collection_action_rename), systemImage: "pencil")
            }
            .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_ITEM_RENAME_BUTTON)
        }
        Button(action: onShare) {
            Label(
                strings.get(id: SharedRes.strings().gpx_collection_action_share),
                systemImage: "square.and.arrow.up"
            )
        }
        Button(role: .destructive, action: onDelete) {
            Label(strings.get(id: SharedRes.strings().gpx_collection_action_delete), systemImage: "trash")
        }
        .accessibilityIdentifier(TestTags.shared.GPX_COLLECTION_ITEM_DELETE_BUTTON)
    }
}
