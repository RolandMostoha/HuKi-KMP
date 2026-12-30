import Shared
import SwiftUI

private let res = SharedRes.strings()
private let primary = Color(SharedRes.colors().primary.getUIColor())
private let secondary = Color(SharedRes.colors().secondary.getUIColor())
private let warning = Color(SharedRes.colors().warning.getUIColor())

private let cacheSymbol = "cylinder.split.1x2"
private let downloadSymbol = "arrow.down.circle"
private let checklistDividerInset: CGFloat = 14

/// What offline mode is, and which kind of it a hike needs.
struct OfflineGuideOverviewSections: View {
    let strings: Strings

    var body: some View {
        introCard
        howSection
        whichSection
        checkSection
    }

    private var introCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 10) {
                RoundedRectangle(cornerRadius: 11, style: .continuous)
                    .fill(Color(SharedRes.colors().primaryContainer.getUIColor()))
                    .frame(width: 38, height: 38)
                    .overlay { GuideSharedIcon(image: SharedRes.images().ic_no_internet, size: 20) }
                Text(strings.get(id: res.offline_guide_what_title))
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(.primary)
            }
            Text(strings.get(id: res.offline_guide_what_message))
                .font(.footnote)
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(14)
        .background(
            Color(.secondarySystemGroupedBackground),
            in: RoundedRectangle(cornerRadius: 16, style: .continuous)
        )
        .padding(.horizontal, 16)
    }

    private var howSection: some View {
        GuideSectionView(title: strings.get(id: res.offline_guide_how_section)) {
            GuideStepView(
                title: strings.get(id: res.offline_guide_how_online_title),
                message: strings.get(id: res.offline_guide_how_online_message),
                leading: { GuideStepSymbol(systemImage: "wifi") }
            )
            GuideStepDividerView()
            GuideStepView(
                title: strings.get(id: res.offline_guide_how_cached_title),
                message: strings.get(id: res.offline_guide_how_cached_message),
                leading: { GuideStepSymbol(systemImage: cacheSymbol) }
            )
            GuideStepDividerView()
            GuideStepView(
                title: strings.get(id: res.offline_guide_how_downloaded_title),
                message: strings.get(id: res.offline_guide_how_downloaded_message),
                leading: { GuideStepSymbol(systemImage: downloadSymbol) }
            )
        }
    }

    private var whichSection: some View {
        GuideSectionView(title: strings.get(id: res.offline_guide_which_section)) {
            GuideChecklistView(
                title: strings.get(id: res.offline_guide_which_cache_title),
                systemImage: cacheSymbol,
                tint: primary,
                items: [
                    strings.get(id: res.offline_guide_which_cache_1),
                    strings.get(id: res.offline_guide_which_cache_2),
                    strings.get(id: res.offline_guide_which_cache_3)
                ]
            )
            GuideStepDividerView(leadingInset: checklistDividerInset)
            GuideChecklistView(
                title: strings.get(id: res.offline_guide_which_download_title),
                systemImage: downloadSymbol,
                tint: secondary,
                items: [
                    strings.get(id: res.offline_guide_which_download_1),
                    strings.get(id: res.offline_guide_which_download_2),
                    strings.get(id: res.offline_guide_which_download_3)
                ]
            )
        }
    }

    private var checkSection: some View {
        GuideSectionView(title: strings.get(id: res.offline_guide_check_section)) {
            GuideStepView(
                title: strings.get(id: res.offline_guide_check_title),
                message: strings.get(id: res.offline_guide_check_message),
                leading: { GuideStepSymbol(systemImage: "airplane") }
            )
        }
    }
}

/// How to download an area, with links to where it starts.
struct OfflineGuideDownloadSection: View {
    let strings: Strings
    let onGpxCollectionClicked: () -> Void
    let onOfflineAreasClicked: () -> Void

    var body: some View {
        let downloadButton = strings.get(id: res.offline_download_button)
        GuideSectionView(title: strings.get(id: res.offline_guide_download_section)) {
            GuideStepView(
                title: strings.get(id: res.offline_guide_download_gpx_title),
                message: strings.get(id: res.offline_guide_download_gpx_message, args: [downloadButton]),
                leading: { GuideSharedIcon(image: SharedRes.images().ic_gpx, size: 24) },
                content: {
                    GuideLinkButton(
                        title: strings.get(id: res.menu_item_gpx_collection),
                        icon: { GuideSharedIcon(image: SharedRes.images().ic_gpx, size: 20) },
                        action: onGpxCollectionClicked
                    )
                    .accessibilityIdentifier(TestTags.shared.OFFLINE_GUIDE_GPX_COLLECTION_BUTTON)
                }
            )
            GuideStepDividerView()
            GuideStepView(
                title: strings.get(id: res.offline_guide_download_drawn_title),
                message: strings.get(id: res.offline_guide_download_drawn_message, args: [downloadButton]),
                leading: { GuideStepSymbol(systemImage: "plus.viewfinder") },
                content: {
                    GuideLinkButton(
                        title: strings.get(id: res.offline_areas_title),
                        icon: { Image(systemName: downloadSymbol) },
                        action: onOfflineAreasClicked
                    )
                    .accessibilityIdentifier(TestTags.shared.OFFLINE_GUIDE_OFFLINE_AREAS_BUTTON)
                }
            )
        }
    }
}

/// What works without internet, and the size limits of the layers.
struct OfflineGuideReferenceSections: View {
    let strings: Strings

    var body: some View {
        withoutInternetSection
        limitsSection
    }

    private var withoutInternetSection: some View {
        GuideSectionView(title: strings.get(id: res.offline_guide_without_section)) {
            GuideChecklistView(
                title: strings.get(id: res.offline_guide_works_title),
                systemImage: "checkmark",
                tint: primary,
                items: [
                    strings.get(id: res.offline_guide_works_location),
                    strings.get(id: res.offline_guide_works_areas),
                    strings.get(id: res.offline_guide_works_gpx),
                    strings.get(id: res.offline_guide_works_plans),
                    strings.get(id: res.offline_guide_works_places),
                    strings.get(id: res.offline_guide_works_okt),
                    strings.get(id: res.offline_guide_works_history)
                ]
            )
            GuideStepDividerView(leadingInset: checklistDividerInset)
            GuideChecklistView(
                title: strings.get(id: res.offline_guide_online_title),
                systemImage: "cloud",
                tint: warning,
                items: [
                    strings.get(id: res.offline_guide_online_search),
                    strings.get(id: res.offline_guide_online_planning),
                    strings.get(id: res.offline_guide_online_download)
                ]
            )
        }
    }

    private var limitsSection: some View {
        let limits = OfflineLimits.shared
        let vectorLimit = DistanceFormatter.shared.formatArea(squareKilometers: limits.MAX_AREA_SQUARE_KILOMETERS)
        let rasterLimit = DistanceFormatter.shared.formatArea(
            squareKilometers: limits.MAX_RASTER_AREA_SQUARE_KILOMETERS
        )
        return GuideSectionView(title: strings.get(id: res.offline_guide_limits_section)) {
            Text(strings.get(id: res.offline_guide_limits_message, args: [rasterLimit]))
                .font(.footnote)
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(14)
            GuideStepDividerView(leadingInset: checklistDividerInset)
            GuideChecklistView(
                title: strings.get(id: res.offline_guide_limits_vector_title, args: [vectorLimit]),
                systemImage: "square.2.layers.3d",
                tint: primary,
                items: [
                    strings.get(id: res.layers_base_outdoors_title),
                    strings.get(id: res.layers_base_city_title),
                    strings.get(id: res.layers_base_satellite_title),
                    strings.get(id: res.layers_overlay_hiking_title)
                ]
            )
            GuideStepDividerView(leadingInset: checklistDividerInset)
            GuideChecklistView(
                title: strings.get(id: res.offline_guide_limits_raster_title, args: [rasterLimit]),
                systemImage: "square.split.2x2",
                tint: secondary,
                items: [
                    strings.get(id: res.layers_base_tuhu_title),
                    strings.get(id: res.layers_base_open_topo_title),
                    strings.get(id: res.layers_overlay_freemap_title),
                    strings.get(id: res.layers_overlay_bike_title)
                ]
            )
            GuideStepDividerView(leadingInset: checklistDividerInset)
            GuideChecklistView(
                title: strings.get(id: res.offline_guide_limits_cache_title),
                systemImage: cacheSymbol,
                tint: warning,
                items: [
                    strings.get(
                        id: res.offline_guide_limits_cache_only,
                        args: [strings.get(id: res.layers_base_mapnik_title)]
                    )
                ]
            )
        }
    }
}

private struct GuideStepSymbol: View {
    let systemImage: String

    var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: 19, weight: .medium))
            .foregroundStyle(primary)
            .frame(width: 24, height: 24)
            .accessibilityHidden(true)
    }
}

private struct GuideSharedIcon: View {
    let image: Shared.ImageResource
    let size: CGFloat

    var body: some View {
        image.swiftUIImage
            .renderingMode(.template)
            .resizable()
            .scaledToFit()
            .frame(width: size, height: size)
            .foregroundStyle(primary)
            .accessibilityHidden(true)
    }
}

private struct GuideLinkButton<Icon: View>: View {
    let title: String
    @ViewBuilder let icon: () -> Icon
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Label(title: { Text(title) }, icon: icon)
                .font(.subheadline.weight(.semibold))
                .frame(maxWidth: .infinity, minHeight: 30)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.capsule)
        .tint(primary)
        .padding(.top, 8)
    }
}

#Preview {
    ScrollView {
        OfflineGuideOverviewSections(strings: Strings())
        OfflineGuideDownloadSection(strings: Strings(), onGpxCollectionClicked: {}, onOfflineAreasClicked: {})
        OfflineGuideReferenceSections(strings: Strings())
    }
    .background(Color(.systemGroupedBackground))
}
