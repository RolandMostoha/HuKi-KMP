import Shared
import SwiftUI

struct OfflineAreaRow: View {
    let strings: Strings
    let area: OfflineAreaItem
    let onOpen: () -> Void
    let onRefresh: () -> Void
    let onRename: () -> Void
    let onDelete: () -> Void

    private let primary = Color(SharedRes.colors().primary.getUIColor())
    private let primaryContainer = Color(SharedRes.colors().primaryContainer.getUIColor())

    var body: some View {
        Menu {
            menuActions
        } label: {
            HStack(alignment: .center, spacing: 12) {
                kindBadge
                VStack(alignment: .leading, spacing: 2) {
                    Text(area.name)
                        .font(.callout.weight(.medium))
                        .foregroundStyle(.primary)
                        .lineLimit(1)
                    Text(details)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                        .minimumScaleFactor(0.85)
                    statusText
                        .font(.footnote)
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .padding(12)
            .contentShape(Rectangle())
        }
        .menuStyle(.button)
        .buttonStyle(PressFeedbackButtonStyle())
        .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_ITEM)
    }

    private var kindBadge: some View {
        VStack(spacing: 4) {
            Image(systemName: area.kind == .gpx
                ? "point.bottomleft.forward.to.point.topright.scurvepath.fill"
                : "square.dashed")
                .font(.system(size: 18, weight: .semibold))
                .foregroundStyle(primary)
                .frame(width: 44, height: 44)
                .background(primaryContainer, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            Text(strings.get(id: area.kind == .gpx
                ? SharedRes.strings().offline_areas_kind_gpx
                : SharedRes.strings().offline_areas_kind_drawn))
                .font(.caption2.weight(.semibold))
                .foregroundStyle(primary)
        }
        .frame(width: 48)
        .accessibilityHidden(true)
    }

    private var details: String {
        var parts = [FileSizeFormatter.shared.formatSize(bytes: area.sizeBytes)]
        if area.rasterTiles > 0 {
            parts.append(OfflineCountText.count(unit: .tiles, text: area.rasterTiles.formatted(), strings: strings))
        }
        if area.mapboxTilePacks > 0 {
            parts.append(strings.get(
                id: SharedRes.strings().offline_areas_vector_pack_count,
                args: [area.mapboxTilePacks.formatted()]
            ))
        }
        return parts.joined(separator: " · ")
    }

    @ViewBuilder
    private var statusText: some View {
        switch area.status {
        case .downloading:
            Text(strings.get(id: SharedRes.strings().offline_areas_status_downloading))
                .foregroundStyle(primary)
        case .incomplete:
            Text(strings.get(id: SharedRes.strings().offline_areas_status_incomplete))
                .foregroundStyle(Color(SharedRes.colors().error.getUIColor()))
        default:
            Text(strings.get(
                id: downloadedAtString,
                args: [LocalizedDateFormatter().formatNumericDate(date: area.downloadedAt)]
            ))
            .foregroundStyle(downloadedAtColor)
        }
    }

    private var downloadedAtString: StringResource {
        switch area.age {
        case .aging: SharedRes.strings().offline_areas_downloaded_at_aging
        case .old: SharedRes.strings().offline_areas_downloaded_at_old
        default: SharedRes.strings().offline_areas_downloaded_at
        }
    }

    private var downloadedAtColor: SwiftUI.Color {
        switch area.age {
        case .aging: Color(SharedRes.colors().warning.getUIColor())
        case .old: Color(SharedRes.colors().error.getUIColor())
        default: .secondary
        }
    }

    @ViewBuilder
    private var menuActions: some View {
        if area.canOpen {
            Button(action: onOpen) {
                Label(strings.get(id: SharedRes.strings().offline_areas_action_open), systemImage: "map")
            }
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_ITEM_OPEN_BUTTON)
        }
        if area.canRefresh {
            Button(action: onRefresh) {
                Label(
                    strings.get(id: SharedRes.strings().offline_areas_action_refresh),
                    systemImage: "arrow.clockwise"
                )
            }
            .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_ITEM_REFRESH_BUTTON)
        }
        Button(action: onRename) {
            Label(strings.get(id: SharedRes.strings().offline_areas_action_rename), systemImage: "pencil")
        }
        .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_ITEM_RENAME_BUTTON)
        Button(role: .destructive, action: onDelete) {
            Label(strings.get(id: SharedRes.strings().offline_areas_action_delete), systemImage: "trash")
        }
        .accessibilityIdentifier(TestTags.shared.OFFLINE_AREAS_ITEM_DELETE_BUTTON)
    }
}
