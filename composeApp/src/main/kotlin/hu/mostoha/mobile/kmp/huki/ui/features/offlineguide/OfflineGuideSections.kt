package hu.mostoha.mobile.kmp.huki.ui.features.offlineguide

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.GuideChecklist
import hu.mostoha.mobile.kmp.huki.ui.components.GuideSection
import hu.mostoha.mobile.kmp.huki.ui.components.GuideStep
import hu.mostoha.mobile.kmp.huki.ui.components.GuideStepDivider
import hu.mostoha.mobile.kmp.huki.ui.components.GuideStepIcon
import hu.mostoha.mobile.kmp.huki.ui.components.SecondaryButton
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString

@Composable
fun OfflineGuideHowSection(modifier: Modifier = Modifier) {
    GuideSection(title = mokoString(SharedRes.strings.offline_guide_how_section), modifier = modifier) {
        GuideStep(
            title = mokoString(SharedRes.strings.offline_guide_how_online_title),
            message = mokoString(SharedRes.strings.offline_guide_how_online_message),
            leading = { GuideStepIcon(iconResId = R.drawable.ic_wifi) },
        )
        GuideStepDivider()
        GuideStep(
            title = mokoString(SharedRes.strings.offline_guide_how_cached_title),
            message = mokoString(SharedRes.strings.offline_guide_how_cached_message),
            leading = { GuideStepIcon(iconResId = R.drawable.ic_database) },
        )
        GuideStepDivider()
        GuideStep(
            title = mokoString(SharedRes.strings.offline_guide_how_downloaded_title),
            message = mokoString(SharedRes.strings.offline_guide_how_downloaded_message),
            leading = { GuideStepIcon(iconResId = R.drawable.ic_download_for_offline) },
        )
    }
}

@Composable
fun OfflineGuideWhichSection(modifier: Modifier = Modifier) {
    GuideSection(title = mokoString(SharedRes.strings.offline_guide_which_section), modifier = modifier) {
        GuideChecklist(
            title = mokoString(SharedRes.strings.offline_guide_which_cache_title),
            iconResId = R.drawable.ic_database,
            tint = mokoColor(SharedRes.colors.primary),
            items = listOf(
                mokoString(SharedRes.strings.offline_guide_which_cache_1),
                mokoString(SharedRes.strings.offline_guide_which_cache_2),
                mokoString(SharedRes.strings.offline_guide_which_cache_3),
            ),
        )
        GuideStepDivider(startIndent = CHECKLIST_DIVIDER_INDENT)
        GuideChecklist(
            title = mokoString(SharedRes.strings.offline_guide_which_download_title),
            iconResId = R.drawable.ic_download_for_offline,
            tint = mokoColor(SharedRes.colors.secondary),
            items = listOf(
                mokoString(SharedRes.strings.offline_guide_which_download_1),
                mokoString(SharedRes.strings.offline_guide_which_download_2),
                mokoString(SharedRes.strings.offline_guide_which_download_3),
            ),
        )
    }
}

@Composable
fun OfflineGuideCheckSection(modifier: Modifier = Modifier) {
    GuideSection(title = mokoString(SharedRes.strings.offline_guide_check_section), modifier = modifier) {
        GuideStep(
            title = mokoString(SharedRes.strings.offline_guide_check_title),
            message = mokoString(SharedRes.strings.offline_guide_check_message),
            leading = { GuideStepIcon(iconResId = R.drawable.ic_airplanemode_active) },
        )
    }
}

@Composable
fun OfflineGuideWithoutInternetSection(modifier: Modifier = Modifier) {
    GuideSection(title = mokoString(SharedRes.strings.offline_guide_without_section), modifier = modifier) {
        GuideChecklist(
            title = mokoString(SharedRes.strings.offline_guide_works_title),
            iconResId = R.drawable.ic_check,
            tint = mokoColor(SharedRes.colors.primary),
            items = listOf(
                mokoString(SharedRes.strings.offline_guide_works_location),
                mokoString(SharedRes.strings.offline_guide_works_areas),
                mokoString(SharedRes.strings.offline_guide_works_gpx),
                mokoString(SharedRes.strings.offline_guide_works_plans),
                mokoString(SharedRes.strings.offline_guide_works_places),
                mokoString(SharedRes.strings.offline_guide_works_okt),
                mokoString(SharedRes.strings.offline_guide_works_history),
            ),
        )
        GuideStepDivider(startIndent = CHECKLIST_DIVIDER_INDENT)
        GuideChecklist(
            title = mokoString(SharedRes.strings.offline_guide_online_title),
            iconResId = R.drawable.ic_cloud,
            tint = mokoColor(SharedRes.colors.warning),
            items = listOf(
                mokoString(SharedRes.strings.offline_guide_online_search),
                mokoString(SharedRes.strings.offline_guide_online_planning),
                mokoString(SharedRes.strings.offline_guide_online_download),
            ),
        )
    }
}

@Composable
fun OfflineGuideLimitsSection(modifier: Modifier = Modifier) {
    val vectorLimit = DistanceFormatter.formatArea(OfflineLimits.MAX_AREA_SQUARE_KILOMETERS)
    val rasterLimit = DistanceFormatter.formatArea(OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS)
    GuideSection(title = mokoString(SharedRes.strings.offline_guide_limits_section), modifier = modifier) {
        Text(
            text = mokoString(SharedRes.strings.offline_guide_limits_message, rasterLimit),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(Dimens.MediumLarge),
        )
        GuideStepDivider(startIndent = CHECKLIST_DIVIDER_INDENT)
        GuideChecklist(
            title = mokoString(SharedRes.strings.offline_guide_limits_vector_title, vectorLimit),
            iconResId = R.drawable.ic_layers,
            tint = mokoColor(SharedRes.colors.primary),
            items = listOf(
                mokoString(SharedRes.strings.layers_base_outdoors_title),
                mokoString(SharedRes.strings.layers_base_city_title),
                mokoString(SharedRes.strings.layers_base_satellite_title),
                mokoString(SharedRes.strings.layers_overlay_hiking_title),
            ),
        )
        GuideStepDivider(startIndent = CHECKLIST_DIVIDER_INDENT)
        GuideChecklist(
            title = mokoString(SharedRes.strings.offline_guide_limits_raster_title, rasterLimit),
            iconResId = R.drawable.ic_grid_on,
            tint = mokoColor(SharedRes.colors.secondary),
            items = listOf(
                mokoString(SharedRes.strings.layers_base_tuhu_title),
                mokoString(SharedRes.strings.layers_base_open_topo_title),
                mokoString(SharedRes.strings.layers_overlay_freemap_title),
                mokoString(SharedRes.strings.layers_overlay_bike_title),
            ),
        )
        GuideStepDivider(startIndent = CHECKLIST_DIVIDER_INDENT)
        GuideChecklist(
            title = mokoString(SharedRes.strings.offline_guide_limits_cache_title),
            iconResId = R.drawable.ic_database,
            tint = mokoColor(SharedRes.colors.warning),
            items = listOf(
                mokoString(
                    SharedRes.strings.offline_guide_limits_cache_only,
                    mokoString(SharedRes.strings.layers_base_mapnik_title),
                ),
            ),
        )
    }
}

@Composable
fun OfflineGuideDownloadSection(
    onGpxCollectionClicked: () -> Unit,
    onOfflineAreasClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val downloadButton = mokoString(SharedRes.strings.offline_download_button)
    GuideSection(title = mokoString(SharedRes.strings.offline_guide_download_section), modifier = modifier) {
        GuideStep(
            title = mokoString(SharedRes.strings.offline_guide_download_gpx_title),
            message = mokoString(SharedRes.strings.offline_guide_download_gpx_message, downloadButton),
            leading = { GuideStepIcon(iconResId = SharedRes.images.ic_gpx.drawableResId) },
        ) {
            SecondaryButton(
                iconResId = SharedRes.images.ic_gpx.drawableResId,
                text = mokoString(SharedRes.strings.menu_item_gpx_collection),
                onClick = onGpxCollectionClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.Small)
                    .testTag(TestTags.OFFLINE_GUIDE_GPX_COLLECTION_BUTTON),
            )
        }
        GuideStepDivider()
        GuideStep(
            title = mokoString(SharedRes.strings.offline_guide_download_drawn_title),
            message = mokoString(SharedRes.strings.offline_guide_download_drawn_message, downloadButton),
            leading = { GuideStepIcon(iconResId = R.drawable.ic_select) },
        ) {
            SecondaryButton(
                iconResId = R.drawable.ic_download_for_offline,
                text = mokoString(SharedRes.strings.offline_areas_title),
                onClick = onOfflineAreasClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.Small)
                    .testTag(TestTags.OFFLINE_GUIDE_OFFLINE_AREAS_BUTTON),
            )
        }
    }
}

private const val CHECKLIST_DIVIDER_INDENT = 14

@Preview
@Composable
private fun OfflineGuideDownloadSectionPreview() {
    HuKiTheme {
        OfflineGuideDownloadSection(onGpxCollectionClicked = {}, onOfflineAreasClicked = {})
    }
}

@Preview
@Composable
private fun OfflineGuideLimitsSectionPreview() {
    HuKiTheme {
        OfflineGuideLimitsSection()
    }
}
