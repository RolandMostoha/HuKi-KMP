import Shared
import SwiftUI

struct GpxLayerMenuView: View {
    let strings: Strings
    let files: [GpxFileItem]
    let onFileClick: (GpxFileItem) -> Void
    let onShowAllClick: () -> Void
    let onImportClick: () -> Void

    private let titleFont: Font = .callout.weight(.semibold)

    var body: some View {
        GlassMenuPanel {
            ForEach(files, id: \.fileUri) { file in
                GlassMenuRow(
                    icon: "point.topleft.down.to.point.bottomright.curvepath",
                    title: file.fileName,
                    description: description(of: file),
                    titleFont: titleFont,
                    lineLimit: 1,
                    action: { onFileClick(file) }
                )
                .accessibilityIdentifier(TestTags.shared.GPX_LAYER_MENU_FILE_ITEM)
            }
            GlassMenuRow(
                icon: "list.bullet",
                title: strings.get(id: SharedRes.strings().layers_gpx_menu_show_all_title),
                description: strings.get(id: SharedRes.strings().layers_gpx_menu_show_all_desc),
                titleFont: titleFont,
                lineLimit: 1,
                action: onShowAllClick
            )
            .accessibilityIdentifier(TestTags.shared.GPX_LAYER_MENU_SHOW_ALL)
            GlassMenuRow(
                icon: "square.and.arrow.down",
                title: strings.get(id: SharedRes.strings().layers_gpx_menu_import_title),
                description: strings.get(id: SharedRes.strings().layers_gpx_menu_import_desc),
                titleFont: titleFont,
                lineLimit: 1,
                action: onImportClick
            )
            .accessibilityIdentifier(TestTags.shared.GPX_LAYER_MENU_IMPORT)
        }
        .glassMenuPanelBackground()
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier(TestTags.shared.GPX_LAYER_MENU)
    }

    private func description(of file: GpxFileItem) -> String {
        let distance = DistanceFormatter.shared.formatDistance(distance: file.totalDistance)
        let travelTime = strings.get(desc: TravelTimeFormatter.shared.formatTravelTime(duration: file.travelTime))
        return "\(distance) · \(travelTime)"
    }
}

#Preview {
    GpxLayerMenuView(
        strings: Strings(),
        files: [],
        onFileClick: { _ in },
        onShowAllClick: {},
        onImportClick: {}
    )
    .padding()
    .background(Color.green.opacity(0.3))
}
