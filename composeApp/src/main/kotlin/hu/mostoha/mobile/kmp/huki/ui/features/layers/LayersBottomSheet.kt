package hu.mostoha.mobile.kmp.huki.ui.features.layers

import androidx.annotation.DrawableRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.DragHandle
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString

@Composable
fun LayersBottomSheet(
    sheetState: SheetState,
    selectedBaseLayer: BaseLayer,
    isHikingLayerSelected: Boolean,
    isBikeLayerSelected: Boolean,
    isFreemapLayerSelected: Boolean,
    isGpxLayerSelected: Boolean,
    isGpxLoaded: Boolean,
    gpxLayerMenuFiles: List<GpxFileItem>,
    isGpxLayerMenuVisible: Boolean,
    onBaseLayerSelected: (BaseLayer) -> Unit,
    onHikingLayerSelected: () -> Unit,
    onBikeLayerSelected: () -> Unit,
    onFreemapLayerSelected: () -> Unit,
    onGpxLayerSelected: () -> Unit,
    onGpxLayerRemoveClick: () -> Unit,
    onGpxMenuFileClick: (GpxFileItem) -> Unit,
    onGpxMenuShowAllClick: () -> Unit,
    onGpxMenuImportClick: () -> Unit,
    onGpxMenuDismissRequest: () -> Unit,
    onSettingsClick: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surface,
        sheetState = sheetState,
        dragHandle = {
            DragHandle(
                modifier = Modifier.padding(top = Dimens.Small),
                verticalPadding = Dimens.SmallMedium,
            )
        },
    ) {
        Column(
            modifier = modifier
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(bottom = Dimens.ModalSheetBottomPadding),
        ) {
            Column(modifier = Modifier.padding(horizontal = Dimens.Large)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LayersHeaderButton(
                        iconResId = R.drawable.ic_settings,
                        contentDescription = mokoString(SharedRes.strings.map_label_scale_title),
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag(TestTags.LAYERS_SETTINGS_BUTTON),
                    )
                    Text(
                        text = mokoString(SharedRes.strings.layers_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = Dimens.Small)
                            .semantics { heading() },
                    )
                    LayersHeaderButton(
                        iconResId = R.drawable.ic_close,
                        contentDescription = mokoString(SharedRes.strings.a11y_close),
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag(TestTags.LAYERS_CLOSE_BUTTON),
                    )
                }
                LayersSectionTitle(text = mokoString(SharedRes.strings.layers_base_layers_title))
            }
            // Narrower spacing than the overlays, so the last item peeks in on common widths to show the row scrolls
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.Medium),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.Large),
            ) {
                BaseLayer.entries.forEach { baseLayer ->
                    LayersItem(
                        title = mokoString(baseLayer.title),
                        provider = baseLayer.provider,
                        imageRes = baseLayer.image.drawableResId,
                        selected = baseLayer == selectedBaseLayer,
                        onClick = { onBaseLayerSelected(baseLayer) },
                        modifier = Modifier.testTag(TestTags.layersBaseLayerItem(baseLayer.name)),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = Dimens.Large)) {
                HorizontalDivider(
                    modifier = Modifier.padding(top = Dimens.Large),
                    color = MaterialTheme.colorScheme.dividerColor,
                )
                LayersSectionTitle(text = mokoString(SharedRes.strings.layers_overlay_layers_title))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.Large),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.Large),
            ) {
                LayersItem(
                    title = mokoString(SharedRes.strings.layers_overlay_hiking_title),
                    provider = OverlayLayer.TURISTAUTAK.provider,
                    imageRes = SharedRes.images.ic_layers_hiking.drawableResId,
                    selected = isHikingLayerSelected,
                    showCheckmark = true,
                    onClick = onHikingLayerSelected,
                    modifier = Modifier.testTag(TestTags.LAYERS_ITEM_HIKING),
                )
                LayersItem(
                    title = mokoString(SharedRes.strings.layers_overlay_freemap_title),
                    provider = OverlayLayer.FREEMAP_HIKING.provider,
                    imageRes = SharedRes.images.ic_layers_freemap.drawableResId,
                    selected = isFreemapLayerSelected,
                    showCheckmark = true,
                    onClick = onFreemapLayerSelected,
                    modifier = Modifier.testTag(TestTags.LAYERS_ITEM_FREEMAP),
                )
                Box {
                    LayersItem(
                        title = mokoString(SharedRes.strings.layers_overlay_gpx_title),
                        provider = mokoString(SharedRes.strings.layers_provider_own_file),
                        imageRes = SharedRes.images.ic_layers_gpx.drawableResId,
                        selected = isGpxLayerSelected,
                        showCheckmark = true,
                        onRemoveClick = onGpxLayerRemoveClick.takeIf { isGpxLoaded },
                        onClick = onGpxLayerSelected,
                        modifier = Modifier.testTag(TestTags.LAYERS_ITEM_GPX),
                    )
                    GpxLayerMenu(
                        expanded = isGpxLayerMenuVisible,
                        files = gpxLayerMenuFiles,
                        onFileClick = onGpxMenuFileClick,
                        onShowAllClick = onGpxMenuShowAllClick,
                        onImportClick = onGpxMenuImportClick,
                        onDismissRequest = onGpxMenuDismissRequest,
                    )
                }
                LayersItem(
                    title = mokoString(SharedRes.strings.layers_overlay_bike_title),
                    provider = OverlayLayer.WAYMARKED_CYCLING.provider,
                    imageRes = SharedRes.images.ic_layers_bike.drawableResId,
                    selected = isBikeLayerSelected,
                    showCheckmark = true,
                    onClick = onBikeLayerSelected,
                    modifier = Modifier.testTag(TestTags.LAYERS_ITEM_BIKE),
                )
            }
        }
    }
}

@Composable
private fun LayersHeaderButton(
    @DrawableRes iconResId: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier,
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(iconResId),
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun LayersSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = Dimens.Large, bottom = Dimens.Medium),
    )
}

@Preview
@Composable
private fun LayersBottomSheetPreview() {
    HuKiTheme {
        LayersBottomSheet(
            sheetState = SheetState(
                skipPartiallyExpanded = true,
                positionalThreshold = { 0f },
                velocityThreshold = { 0f },
            ),
            isHikingLayerSelected = true,
            isBikeLayerSelected = true,
            isFreemapLayerSelected = true,
            isGpxLayerSelected = false,
            isGpxLoaded = false,
            gpxLayerMenuFiles = emptyList(),
            isGpxLayerMenuVisible = false,
            selectedBaseLayer = BaseLayer.TUHU,
            onBaseLayerSelected = {},
            onHikingLayerSelected = {},
            onBikeLayerSelected = {},
            onFreemapLayerSelected = {},
            onGpxLayerSelected = {},
            onGpxLayerRemoveClick = {},
            onGpxMenuFileClick = {},
            onGpxMenuShowAllClick = {},
            onGpxMenuImportClick = {},
            onGpxMenuDismissRequest = {},
            onSettingsClick = {},
            onDismissRequest = {},
        )
    }
}
