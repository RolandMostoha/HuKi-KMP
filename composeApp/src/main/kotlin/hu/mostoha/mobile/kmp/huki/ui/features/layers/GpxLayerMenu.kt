package hu.mostoha.mobile.kmp.huki.ui.features.layers

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.GpxOrigin
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiDropdownMenu
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiDropdownMenuDivider
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiDropdownMenuItem
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.formatter.TravelTimeFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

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
    HuKiDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .widthIn(max = 320.dp)
            .testTagAsResourceId(TestTags.GPX_LAYER_MENU),
    ) {
        files.forEach { file ->
            HuKiDropdownMenuItem(
                iconRes = R.drawable.ic_route,
                title = file.fileName,
                subtitle = "${DistanceFormatter.formatDistance(file.totalDistance)} · " +
                    mokoString(TravelTimeFormatter.formatTravelTime(file.travelTime)),
                onClick = { onFileClick(file) },
                modifier = Modifier.testTagAsResourceId(TestTags.GPX_LAYER_MENU_FILE_ITEM),
            )
        }
        if (files.isNotEmpty()) {
            HuKiDropdownMenuDivider()
        }
        HuKiDropdownMenuItem(
            iconRes = R.drawable.ic_list,
            title = mokoString(SharedRes.strings.layers_gpx_menu_show_all_title),
            subtitle = mokoString(SharedRes.strings.layers_gpx_menu_show_all_desc),
            onClick = onShowAllClick,
            modifier = Modifier.testTagAsResourceId(TestTags.GPX_LAYER_MENU_SHOW_ALL),
        )
        HuKiDropdownMenuItem(
            iconRes = R.drawable.ic_upload_file,
            title = mokoString(SharedRes.strings.layers_gpx_menu_import_title),
            subtitle = mokoString(SharedRes.strings.layers_gpx_menu_import_desc),
            onClick = onImportClick,
            modifier = Modifier.testTagAsResourceId(TestTags.GPX_LAYER_MENU_IMPORT),
        )
    }
}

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
