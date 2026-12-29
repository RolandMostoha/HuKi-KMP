package hu.mostoha.mobile.kmp.huki.ui.features.hikinglayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.main.MapScaleUiEvents
import hu.mostoha.mobile.kmp.huki.model.domain.HikingLayerSettings
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.features.maplabelscale.MapScaleSectionHeader
import hu.mostoha.mobile.kmp.huki.ui.features.maplabelscale.SheetPageHeader
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HikingLayerSettingsBottomSheet(
    sheetState: SheetState,
    settings: HikingLayerSettings,
    onEvent: (MapScaleUiEvents) -> Unit,
    onBack: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Transparent,
        dragHandle = null,
        sheetState = sheetState,
    ) {
        HikingLayerSettingsContent(
            settings = settings,
            onEvent = onEvent,
            onBack = onBack,
            onDismissRequest = onDismissRequest,
        )
    }
}

@Composable
private fun HikingLayerSettingsContent(
    settings: HikingLayerSettings,
    onEvent: (MapScaleUiEvents) -> Unit,
    onBack: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTagAsResourceId(TestTags.HIKING_LAYER_SETTINGS_SHEET)
            .verticalScroll(rememberScrollState())
            .padding(
                start = Dimens.Large,
                top = Dimens.Large,
                end = Dimens.Large,
                bottom = Dimens.ModalSheetBottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Medium),
    ) {
        SheetPageHeader(
            title = mokoString(SharedRes.strings.map_hiking_layer_title),
            onDismissRequest = onDismissRequest,
            onBack = onBack,
        )
        HikingFactorSlider(
            title = mokoString(SharedRes.strings.map_hiking_line_width_title),
            factor = settings.lineWidthFactor,
            onFactorChanged = { onEvent(MapScaleUiEvents.HikingLineWidthChanged(it)) },
            onFactorCommitted = { onEvent(MapScaleUiEvents.HikingLineWidthCommitted(it)) },
            testTag = TestTags.MAP_HIKING_LINE_WIDTH_SLIDER,
        )
        HikingFactorSlider(
            title = mokoString(SharedRes.strings.map_hiking_sign_size_title),
            factor = settings.signScaleFactor,
            onFactorChanged = { onEvent(MapScaleUiEvents.HikingSignScaleChanged(it)) },
            onFactorCommitted = { onEvent(MapScaleUiEvents.HikingSignScaleCommitted(it)) },
            testTag = TestTags.MAP_HIKING_SIGN_SIZE_SLIDER,
        )
        HikingSwitchRow(
            title = mokoString(SharedRes.strings.map_hiking_color_by_jel_title),
            info = mokoString(SharedRes.strings.map_hiking_color_by_jel_info),
            checked = settings.colorByJel,
            onCheckedChange = { onEvent(MapScaleUiEvents.HikingColorByJelChanged(it)) },
            testTag = TestTags.MAP_HIKING_COLOR_BY_JEL_SWITCH,
        )
        HikingSwitchRow(
            title = mokoString(SharedRes.strings.map_hiking_mtb_routes_title),
            info = mokoString(SharedRes.strings.map_hiking_mtb_routes_info),
            checked = settings.showMtbRoutes,
            onCheckedChange = { onEvent(MapScaleUiEvents.HikingMtbRoutesChanged(it)) },
            testTag = TestTags.MAP_HIKING_MTB_ROUTES_SWITCH,
        )
    }
}

@Composable
private fun HikingSwitchRow(
    title: String,
    info: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Medium),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(start = Dimens.Small, top = Dimens.ExtraSmall, bottom = Dimens.ExtraSmall),
    ) {
        MapScaleSectionHeader(
            title = title,
            info = info,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.testTagAsResourceId(testTag),
        )
    }
}

@Composable
private fun HikingFactorSlider(
    title: String,
    factor: Float,
    onFactorChanged: (Float) -> Unit,
    onFactorCommitted: (Float) -> Unit,
    testTag: String,
) {
    var draggedFactor by remember { mutableStateOf<Float?>(null) }
    val displayedFactor = draggedFactor ?: factor
    val percentText = mokoString(
        SharedRes.strings.map_label_scale_percent,
        HikingLayerSettings.toPercent(displayedFactor),
    )
    Column(modifier = Modifier.padding(start = Dimens.Small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Text(
                text = percentText,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Slider(
            value = displayedFactor,
            onValueChange = { value ->
                draggedFactor = value
                onFactorChanged(value)
            },
            onValueChangeFinished = {
                draggedFactor?.let(onFactorCommitted)
                draggedFactor = null
            },
            valueRange = HikingLayerSettings.MIN_FACTOR..HikingLayerSettings.MAX_FACTOR,
            steps = HikingLayerSettings.stepCount - 1,
            modifier = Modifier
                .fillMaxWidth()
                .testTagAsResourceId(testTag)
                .semantics {
                    contentDescription = title
                    stateDescription = percentText
                },
        )
    }
}

@Preview
@Composable
private fun HikingLayerSettingsContentPreview() {
    HuKiTheme {
        HikingLayerSettingsContent(
            settings = HikingLayerSettings(
                lineWidthFactor = 1.5f,
                signScaleFactor = 1.25f,
                colorByJel = true,
                showMtbRoutes = false,
            ),
            onEvent = {},
            onBack = {},
            onDismissRequest = {},
        )
    }
}

@Preview
@Composable
private fun HikingLayerSettingsContentDarkPreview() {
    HuKiTheme(themeMode = ThemeMode.DARK) {
        HikingLayerSettingsContent(
            settings = HikingLayerSettings.DEFAULT,
            onEvent = {},
            onBack = {},
            onDismissRequest = {},
        )
    }
}
