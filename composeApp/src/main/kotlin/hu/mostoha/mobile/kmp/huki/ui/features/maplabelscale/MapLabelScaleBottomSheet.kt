package hu.mostoha.mobile.kmp.huki.ui.features.maplabelscale

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.MapLabelScale
import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.SharedDimens
import hu.mostoha.mobile.kmp.huki.ui.components.ConnectedToggleGroup
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLabelScaleBottomSheet(
    sheetState: SheetState,
    labelScale: MapLabelScale,
    tileScale: MapTileScale,
    onFactorChanged: (Float) -> Unit,
    onFactorCommitted: (Float) -> Unit,
    onTileScaleSelected: (MapTileScale) -> Unit,
    onHikingLayerClick: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Transparent,
        dragHandle = null,
        sheetState = sheetState,
    ) {
        MapLabelScaleContent(
            labelScale = labelScale,
            tileScale = tileScale,
            onFactorChanged = onFactorChanged,
            onFactorCommitted = onFactorCommitted,
            onTileScaleSelected = onTileScaleSelected,
            onHikingLayerClick = onHikingLayerClick,
            onDismissRequest = onDismissRequest,
        )
    }
}

@Composable
private fun MapLabelScaleContent(
    labelScale: MapLabelScale,
    tileScale: MapTileScale,
    onFactorChanged: (Float) -> Unit,
    onFactorCommitted: (Float) -> Unit,
    onTileScaleSelected: (MapTileScale) -> Unit,
    onHikingLayerClick: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val fontScale = LocalConfiguration.current.fontScale
    var draggedFactor by remember { mutableStateOf<Float?>(null) }
    val displayedFactor = draggedFactor ?: labelScale.effectiveFactor(fontScale)
    val percentText = mokoString(SharedRes.strings.map_label_scale_percent, MapLabelScale.toPercent(displayedFactor))
    val textSizeTitle = mokoString(SharedRes.strings.map_text_size_title)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTagAsResourceId(TestTags.MAP_LABEL_SCALE_SHEET)
            .verticalScroll(rememberScrollState())
            .padding(
                start = Dimens.ExtraLarge,
                top = Dimens.Large,
                end = Dimens.Large,
                bottom = Dimens.ModalSheetBottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Medium),
    ) {
        SheetPageHeader(
            title = mokoString(SharedRes.strings.map_label_scale_title),
            onDismissRequest = onDismissRequest,
        )
        MapScaleSectionHeader(title = textSizeTitle, info = mokoString(SharedRes.strings.map_text_size_info))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Medium),
        ) {
            Text(
                text = "A",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Slider(
                value = displayedFactor,
                onValueChange = { factor ->
                    draggedFactor = factor
                    onFactorChanged(factor)
                },
                onValueChangeFinished = {
                    draggedFactor?.let(onFactorCommitted)
                    draggedFactor = null
                },
                valueRange = MapLabelScale.MIN_FACTOR..MapLabelScale.MAX_FACTOR,
                steps = MapLabelScale.FACTOR_STEPS - 1,
                modifier = Modifier
                    .weight(1f)
                    .testTagAsResourceId(TestTags.MAP_LABEL_SCALE_SLIDER)
                    .semantics {
                        contentDescription = textSizeTitle
                        stateDescription = percentText
                    },
            )
            Text(
                text = "A",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Text(
                text = percentText,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .widthIn(min = SharedDimens.MAP_LABEL_SCALE_PERCENT_MIN_WIDTH.dp)
                    .clearAndSetSemantics {},
            )
        }
        MapScaleSectionHeader(
            title = mokoString(SharedRes.strings.map_tile_scale_title),
            info = mokoString(SharedRes.strings.map_tile_scale_info),
            modifier = Modifier.padding(top = Dimens.Medium),
        )
        MapTileScaleSelector(tileScale = tileScale, onTileScaleSelected = onTileScaleSelected)
        HikingLayerSettingsRow(onClick = onHikingLayerClick, modifier = Modifier.padding(top = Dimens.Medium))
    }
}

@Composable
internal fun SheetPageHeader(title: String, onDismissRequest: () -> Unit, onBack: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTagAsResourceId(TestTags.MAP_HIKING_LAYER_BACK_BUTTON),
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_back),
                    contentDescription = mokoString(SharedRes.strings.map_hiking_layer_a11y_back),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(
            onClick = onDismissRequest,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.testTagAsResourceId(TestTags.MAP_LABEL_SCALE_CLOSE_BUTTON),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_close),
                contentDescription = mokoString(SharedRes.strings.a11y_close),
            )
        }
    }
}

@Composable
private fun HikingLayerSettingsRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .testTagAsResourceId(TestTags.MAP_HIKING_LAYER_SETTINGS_ROW),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Medium),
            modifier = Modifier.padding(Dimens.Medium),
        ) {
            Image(
                painter = painterResource(SharedRes.images.ic_layers_hiking.drawableResId),
                contentDescription = null,
                modifier = Modifier
                    .size(Dimens.HikingLayerSettingsImageSize)
                    .clip(MaterialTheme.shapes.medium),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mokoString(SharedRes.strings.map_hiking_layer_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = mokoString(SharedRes.strings.map_hiking_layer_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun MapScaleSectionHeader(title: String, info: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.ExtraSmall)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = info,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MapTileScaleSelector(tileScale: MapTileScale, onTileScaleSelected: (MapTileScale) -> Unit) {
    ConnectedToggleGroup(
        options = MapTileScale.entries,
        selected = tileScale,
        onSelect = onTileScaleSelected,
        label = { mokoString(it.title) },
        optionModifier = { Modifier.testTagAsResourceId(it.testTag) },
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    )
}

private val MapTileScale.title: StringResource
    get() = when (this) {
        MapTileScale.NORMAL -> SharedRes.strings.map_tile_scale_normal
        MapTileScale.LARGE -> SharedRes.strings.map_tile_scale_large
    }

private val MapTileScale.testTag: String
    get() = when (this) {
        MapTileScale.NORMAL -> TestTags.MAP_TILE_SCALE_NORMAL
        MapTileScale.LARGE -> TestTags.MAP_TILE_SCALE_LARGE
    }

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun MapLabelScaleBottomSheetPreview() {
    HuKiTheme {
        MapLabelScaleBottomSheet(
            sheetState = rememberModalBottomSheetState(),
            labelScale = MapLabelScale.DEFAULT,
            tileScale = MapTileScale.NORMAL,
            onFactorChanged = {},
            onFactorCommitted = {},
            onTileScaleSelected = {},
            onHikingLayerClick = {},
            onDismissRequest = {},
        )
    }
}

@Preview
@Composable
private fun MapLabelScaleContentPreview() {
    HuKiTheme {
        MapLabelScaleContent(
            labelScale = MapLabelScale(followSystem = false, factor = 1.5f),
            tileScale = MapTileScale.LARGE,
            onFactorChanged = {},
            onFactorCommitted = {},
            onTileScaleSelected = {},
            onHikingLayerClick = {},
            onDismissRequest = {},
        )
    }
}

@Preview
@Composable
private fun MapLabelScaleContentDarkPreview() {
    HuKiTheme(themeMode = ThemeMode.DARK) {
        MapLabelScaleContent(
            labelScale = MapLabelScale(followSystem = false, factor = 1.8f),
            tileScale = MapTileScale.NORMAL,
            onFactorChanged = {},
            onFactorCommitted = {},
            onTileScaleSelected = {},
            onHikingLayerClick = {},
            onDismissRequest = {},
        )
    }
}
