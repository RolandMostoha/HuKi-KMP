package hu.mostoha.mobile.kmp.huki.ui.features.offlineareas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreaItem
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaAge
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiDropdownMenu
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiDropdownMenuItem
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.FileSizeFormatter
import hu.mostoha.mobile.kmp.huki.util.formatter.LocalizedDateFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId
import kotlinx.datetime.LocalDate
import java.text.NumberFormat

@Composable
fun OfflineAreaRow(
    area: OfflineAreaItem,
    onOpenClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.DropdownList) { expanded = true }
                .padding(horizontal = Dimens.Large, vertical = Dimens.Medium + Dimens.ExtraSmall)
                .testTag(TestTags.OFFLINE_AREAS_ITEM),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Medium + Dimens.ExtraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KindBadge(kind = area.kind)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = area.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = detailsText(area),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                StatusText(area = area)
            }
        }
        HuKiDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (area.canOpen) {
                HuKiDropdownMenuItem(
                    iconRes = R.drawable.ic_maps,
                    title = mokoString(SharedRes.strings.offline_areas_action_open),
                    onClick = {
                        expanded = false
                        onOpenClick()
                    },
                    modifier = Modifier.testTagAsResourceId(TestTags.OFFLINE_AREAS_ITEM_OPEN_BUTTON),
                )
            }
            if (area.canRefresh) {
                HuKiDropdownMenuItem(
                    iconRes = R.drawable.ic_refresh,
                    title = mokoString(SharedRes.strings.offline_areas_action_refresh),
                    onClick = {
                        expanded = false
                        onRefreshClick()
                    },
                    modifier = Modifier.testTagAsResourceId(TestTags.OFFLINE_AREAS_ITEM_REFRESH_BUTTON),
                )
            }
            HuKiDropdownMenuItem(
                iconRes = SharedRes.images.ic_edit.drawableResId,
                title = mokoString(SharedRes.strings.offline_areas_action_rename),
                onClick = {
                    expanded = false
                    onRenameClick()
                },
                modifier = Modifier.testTagAsResourceId(TestTags.OFFLINE_AREAS_ITEM_RENAME_BUTTON),
            )
            HuKiDropdownMenuItem(
                iconRes = SharedRes.images.ic_delete.drawableResId,
                title = mokoString(SharedRes.strings.offline_areas_action_delete),
                color = mokoColor(SharedRes.colors.error),
                onClick = {
                    expanded = false
                    onDeleteClick()
                },
                modifier = Modifier.testTagAsResourceId(TestTags.OFFLINE_AREAS_ITEM_DELETE_BUTTON),
            )
        }
    }
}

@Composable
private fun KindBadge(kind: OfflineAreaKind) {
    val (iconRes, label) = when (kind) {
        OfflineAreaKind.GPX -> SharedRes.images.ic_gpx.drawableResId to SharedRes.strings.offline_areas_kind_gpx
        OfflineAreaKind.MANUAL -> R.drawable.ic_select to SharedRes.strings.offline_areas_kind_drawn
    }
    Column(
        modifier = Modifier.width(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.ExtraSmall),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(Dimens.Medium)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = mokoString(label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun StatusText(area: OfflineAreaItem) {
    val (text, color) = when (area.status) {
        OfflineAreaStatus.DOWNLOADING -> mokoString(SharedRes.strings.offline_areas_status_downloading) to
            MaterialTheme.colorScheme.primary
        OfflineAreaStatus.INCOMPLETE -> mokoString(SharedRes.strings.offline_areas_status_incomplete) to
            MaterialTheme.colorScheme.error
        OfflineAreaStatus.COMPLETE -> {
            val date = LocalizedDateFormatter().formatNumericDate(area.downloadedAt)
            when (area.age) {
                OfflineAreaAge.FRESH -> mokoString(SharedRes.strings.offline_areas_downloaded_at, date) to
                    MaterialTheme.colorScheme.onSurfaceVariant
                OfflineAreaAge.AGING -> mokoString(SharedRes.strings.offline_areas_downloaded_at_aging, date) to
                    mokoColor(SharedRes.colors.warning)
                OfflineAreaAge.OLD -> mokoString(SharedRes.strings.offline_areas_downloaded_at_old, date) to
                    MaterialTheme.colorScheme.error
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun detailsText(area: OfflineAreaItem): String {
    val locale = LocalConfiguration.current.locales[0]
    val numberFormat = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    return buildList {
        add(FileSizeFormatter.formatSize(area.sizeBytes))
        if (area.rasterTiles > 0) {
            add(mokoString(SharedRes.strings.offline_download_tile_count, numberFormat.format(area.rasterTiles)))
        }
        if (area.mapboxTilePacks > 0) {
            add(
                mokoString(
                    SharedRes.strings.offline_areas_vector_pack_count,
                    numberFormat.format(area.mapboxTilePacks),
                ),
            )
        }
    }.joinToString(separator = " · ")
}

private val previewArea = OfflineAreaItem(
    id = "okt15",
    name = "OKT-15 - Rozália téglagyár - Dobogókő",
    kind = OfflineAreaKind.GPX,
    status = OfflineAreaStatus.COMPLETE,
    sizeBytes = 67_300_000,
    rasterTiles = 2_129,
    mapboxTilePacks = 34,
    downloadedAt = LocalDate.parse("2026-12-18"),
    age = OfflineAreaAge.FRESH,
    gpxFileUri = "external/okt15.gpx",
    sourceReference = "external/okt15.gpx",
)

@Preview
@Composable
private fun OfflineAreaRowPreview() {
    HuKiTheme {
        OfflineAreaRow(area = previewArea, onOpenClick = {
        }, onRefreshClick = {}, onRenameClick = {}, onDeleteClick = {})
    }
}

@Preview
@Composable
private fun OfflineAreaRowIncompletePreview() {
    HuKiTheme {
        OfflineAreaRow(
            area = previewArea.copy(status = OfflineAreaStatus.INCOMPLETE, mapboxTilePacks = 0),
            onOpenClick = {},
            onRefreshClick = {},
            onRenameClick = {},
            onDeleteClick = {},
        )
    }
}

@Preview
@Composable
private fun OfflineAreaRowAgingPreview() {
    HuKiTheme {
        OfflineAreaRow(
            area = previewArea.copy(downloadedAt = LocalDate.parse("2026-08-14"), age = OfflineAreaAge.AGING),
            onOpenClick = {},
            onRefreshClick = {},
            onRenameClick = {},
            onDeleteClick = {},
        )
    }
}

@Preview
@Composable
private fun OfflineAreaRowOldPreview() {
    HuKiTheme {
        OfflineAreaRow(
            area = previewArea.copy(downloadedAt = LocalDate.parse("2026-04-02"), age = OfflineAreaAge.OLD),
            onOpenClick = {},
            onRefreshClick = {},
            onRenameClick = {},
            onDeleteClick = {},
        )
    }
}

@Preview
@Composable
private fun OfflineAreaRowMenuPreview() {
    HuKiTheme {
        OfflineAreaRow(
            area = previewArea,
            onOpenClick = {},
            onRefreshClick = {},
            onRenameClick = {},
            onDeleteClick = {},
            initiallyExpanded = true,
        )
    }
}
