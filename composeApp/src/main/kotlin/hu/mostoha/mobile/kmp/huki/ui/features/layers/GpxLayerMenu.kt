package hu.mostoha.mobile.kmp.huki.ui.features.layers

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.formatter.TravelTimeFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GpxLayerMenu(
    expanded: Boolean,
    files: List<GpxFileItem>,
    onFileClick: (GpxFileItem) -> Unit,
    onShowAllClick: () -> Unit,
    onImportClick: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .widthIn(max = 320.dp)
            .testTagAsResourceId(TestTags.GPX_LAYER_MENU),
    ) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 2)) {
            files.forEachIndexed { index, file ->
                GpxLayerMenuItem(
                    iconRes = R.drawable.ic_route,
                    title = file.fileName,
                    description = "${DistanceFormatter.formatDistance(file.totalDistance)} · " +
                        mokoString(TravelTimeFormatter.formatTravelTime(file.travelTime)),
                    index = index,
                    count = files.size,
                    onClick = { onFileClick(file) },
                    modifier = Modifier.testTagAsResourceId(TestTags.GPX_LAYER_MENU_FILE_ITEM),
                )
            }
        }
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 1, count = 2)) {
            GpxLayerMenuItem(
                iconRes = R.drawable.ic_list,
                title = mokoString(SharedRes.strings.layers_gpx_menu_show_all_title),
                description = mokoString(SharedRes.strings.layers_gpx_menu_show_all_desc),
                index = 0,
                count = 2,
                onClick = onShowAllClick,
                modifier = Modifier.testTagAsResourceId(TestTags.GPX_LAYER_MENU_SHOW_ALL),
            )
            GpxLayerMenuItem(
                iconRes = R.drawable.ic_upload_file,
                title = mokoString(SharedRes.strings.layers_gpx_menu_import_title),
                description = mokoString(SharedRes.strings.layers_gpx_menu_import_desc),
                index = 1,
                count = 2,
                onClick = onImportClick,
                modifier = Modifier.testTagAsResourceId(TestTags.GPX_LAYER_MENU_IMPORT),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GpxLayerMenuItem(
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuItem(
        onClick = onClick,
        text = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        shape = MenuDefaults.itemShape(index = index, count = count).shape,
        modifier = modifier,
        leadingIcon = {
            Icon(
                imageVector = ImageVector.vectorResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
            )
        },
        supportingText = {
            Text(
                text = description,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        contentPadding = PaddingValues(
            horizontal = 12.dp,
            vertical = GpxLayerMenuItemVerticalPadding,
        ),
    )
}

/**
 * Half of the expressive menu's 12 dp, two-line rows read too loose with it.
 */
private val GpxLayerMenuItemVerticalPadding = 6.dp

@Preview(heightDp = 420)
@Composable
private fun GpxLayerMenuPreview() {
    HuKiTheme {
        Box {
            GpxLayerMenu(
                expanded = true,
                files = listOf("Dobogókő kör.gpx", "Pilis-tető.gpx", "Rám-szakadék.gpx").map { fileName ->
                    GpxFileItem(
                        fileName = fileName,
                        fileUri = fileName,
                        trackId = fileName,
                        title = null,
                        totalDistance = 12.4.kilometers,
                        travelTime = 210.minutes,
                        incline = 540,
                        decline = 540,
                        lastModified = Clock.System.now(),
                        lastOpened = null,
                        origin = GpxOrigin.EXTERNAL,
                    )
                },
                onFileClick = {},
                onShowAllClick = {},
                onImportClick = {},
                onDismissRequest = {},
            )
        }
    }
}
