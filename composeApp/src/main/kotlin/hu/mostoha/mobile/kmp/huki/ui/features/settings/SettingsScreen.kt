package hu.mostoha.mobile.kmp.huki.ui.features.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.settings.SettingsUiEffects
import hu.mostoha.mobile.kmp.huki.features.settings.SettingsUiEvents
import hu.mostoha.mobile.kmp.huki.features.settings.SettingsUiState
import hu.mostoha.mobile.kmp.huki.features.settings.SettingsViewModel
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiAlertDialog
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiSwitchDefaults
import hu.mostoha.mobile.kmp.huki.ui.components.ScreenViewEffect
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onMapLabelScaleClicked: () -> Unit,
    onHikingLayerSettingsClicked: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ScreenViewEffect { viewModel.onEvent(SettingsUiEvents.ScreenViewed) }
    SettingsContent(
        uiState = uiState,
        uiEffects = viewModel.uiEffects,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onMapLabelScaleClicked = onMapLabelScaleClicked,
        onHikingLayerSettingsClicked = onHikingLayerSettingsClicked,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    uiState: SettingsUiState,
    uiEffects: Flow<SettingsUiEffects>,
    onEvent: (SettingsUiEvents) -> Unit,
    onBack: () -> Unit,
    onMapLabelScaleClicked: () -> Unit,
    onHikingLayerSettingsClicked: () -> Unit,
) {
    LaunchedEffect(uiEffects) {
        uiEffects.collect { effect ->
            when (effect) {
                SettingsUiEffects.NavigateBack -> onBack()
                SettingsUiEffects.NavigateToMapLabelScale -> onMapLabelScaleClicked()
                SettingsUiEffects.NavigateToHikingLayerSettings -> onHikingLayerSettingsClicked()
            }
        }
    }
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag(TestTags.SETTINGS_SCREEN_ROOT),
        containerColor = backgroundColor,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = mokoString(SharedRes.strings.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        modifier = Modifier.testTag(TestTags.SETTINGS_BACK_BUTTON),
                        onClick = { onEvent(SettingsUiEvents.BackClicked) },
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_back),
                            contentDescription = mokoString(SharedRes.strings.settings_a11y_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor),
            )
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
                .verticalScroll(rememberScrollState())
                .padding(bottom = innerPadding.calculateBottomPadding() + Dimens.ExtraLarge),
        ) {
            SettingsSectionHeader(text = mokoString(SharedRes.strings.settings_section_appearance))
            SettingsCard {
                SettingsPickerItem(title = mokoString(SharedRes.strings.settings_theme_title)) {
                    SettingsThemePicker(
                        selectedThemeMode = uiState.themeMode,
                        onThemeModeSelected = { onEvent(SettingsUiEvents.ThemeModeSelected(it)) },
                    )
                }
            }
            SettingsSectionHeader(text = mokoString(SharedRes.strings.settings_section_map_labels))
            SettingsCard {
                SettingsNavigationItem(
                    title = mokoString(SharedRes.strings.map_label_scale_title),
                    description = mokoString(SharedRes.strings.settings_map_label_scale_description),
                    iconResId = R.drawable.ic_format_size,
                    testTag = TestTags.SETTINGS_MAP_LABEL_SCALE_ROW,
                    onClick = { onEvent(SettingsUiEvents.MapLabelScaleClicked) },
                )
                SettingsNavigationItem(
                    title = mokoString(SharedRes.strings.map_hiking_layer_title),
                    description = mokoString(SharedRes.strings.map_hiking_layer_summary),
                    iconResId = SharedRes.images.ic_trail_sign.drawableResId,
                    testTag = TestTags.SETTINGS_HIKING_LAYER_SETTINGS_ROW,
                    onClick = { onEvent(SettingsUiEvents.HikingLayerSettingsClicked) },
                )
            }
            SettingsSectionHeader(text = mokoString(SharedRes.strings.settings_section_map_controls))
            SettingsCard {
                SettingsSwitchItem(
                    title = mokoString(SharedRes.strings.settings_zoom_controls_title),
                    description = mokoString(SharedRes.strings.settings_zoom_controls_description),
                    checked = uiState.mapZoomControlsVisible,
                    testTag = TestTags.SETTINGS_ZOOM_CONTROLS_TOGGLE,
                    onCheckedChange = { onEvent(SettingsUiEvents.MapZoomControlsToggled(it)) },
                )
                SettingsSwitchItem(
                    title = mokoString(SharedRes.strings.settings_map_rotation_title),
                    description = mokoString(SharedRes.strings.settings_map_rotation_description),
                    checked = uiState.mapRotationEnabled,
                    testTag = TestTags.SETTINGS_MAP_ROTATION_TOGGLE,
                    onCheckedChange = { onEvent(SettingsUiEvents.MapRotationToggled(it)) },
                )
            }
            SettingsSectionHeader(text = mokoString(SharedRes.strings.settings_section_gpx))
            SettingsCard {
                SettingsSwitchItem(
                    title = mokoString(SharedRes.strings.settings_gpx_distances_title),
                    description = mokoString(SharedRes.strings.settings_gpx_distances_description),
                    checked = uiState.gpxDistancesVisible,
                    testTag = TestTags.SETTINGS_GPX_DISTANCES_TOGGLE,
                    onCheckedChange = { onEvent(SettingsUiEvents.GpxDistancesToggled(it)) },
                )
                SettingsSwitchItem(
                    title = mokoString(SharedRes.strings.settings_gpx_slope_colors_title),
                    description = mokoString(SharedRes.strings.settings_gpx_slope_colors_description),
                    checked = uiState.gpxSlopeColorsVisible,
                    testTag = TestTags.SETTINGS_GPX_SLOPE_COLORS_TOGGLE,
                    onCheckedChange = { onEvent(SettingsUiEvents.GpxSlopeColorsToggled(it)) },
                )
            }
            SettingsSectionHeader(text = mokoString(SharedRes.strings.settings_section_lock_screen))
            SettingsCard {
                SettingsSwitchItem(
                    title = mokoString(SharedRes.strings.settings_show_on_lock_screen_title),
                    description = mokoString(SharedRes.strings.settings_show_on_lock_screen_description),
                    checked = uiState.showOnLockScreen,
                    testTag = TestTags.SETTINGS_SHOW_ON_LOCK_SCREEN_TOGGLE,
                    onCheckedChange = { onEvent(SettingsUiEvents.ShowOnLockScreenToggled(it)) },
                )
            }
            SettingsSectionHeader(text = mokoString(SharedRes.strings.settings_section_storage))
            SettingsCard {
                SettingsNavigationItem(
                    title = mokoString(SharedRes.strings.settings_clear_map_cache_title),
                    description = mokoString(SharedRes.strings.settings_clear_map_cache_description),
                    iconResId = R.drawable.ic_cleaning_services,
                    testTag = TestTags.SETTINGS_CLEAR_MAP_CACHE_ROW,
                    showChevron = false,
                    isDestructive = true,
                    onClick = { onEvent(SettingsUiEvents.ClearMapCacheClicked) },
                )
            }
        }
    }
    if (uiState.isClearMapCachePending) {
        ClearMapCacheDialog(
            onConfirm = { onEvent(SettingsUiEvents.ClearMapCacheConfirmed) },
            onDismiss = { onEvent(SettingsUiEvents.ClearMapCacheDismissed) },
        )
    }
}

@Composable
private fun ClearMapCacheDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    HuKiAlertDialog(
        title = mokoString(SharedRes.strings.settings_clear_map_cache_dialog_title),
        message = mokoString(SharedRes.strings.settings_clear_map_cache_dialog_message),
        confirmText = mokoString(SharedRes.strings.settings_clear_map_cache_confirm),
        dismissText = mokoString(SharedRes.strings.gpx_collection_delete_dialog_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmTestTag = TestTags.SETTINGS_CLEAR_MAP_CACHE_CONFIRM_BUTTON,
    )
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Dimens.ExtraLarge,
                end = Dimens.ExtraLarge,
                top = Dimens.Large,
                bottom = Dimens.Medium,
            ),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Large),
        shape = RoundedCornerShape(Dimens.Large),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.5.dp,
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsPickerItem(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Large, vertical = Dimens.MediumLarge),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = Dimens.Medium),
        )
        content()
    }
}

@Composable
private fun SettingsNavigationItem(
    title: String,
    description: String,
    @DrawableRes iconResId: Int,
    testTag: String,
    onClick: () -> Unit,
    showChevron: Boolean = true,
    isDestructive: Boolean = false,
) {
    val iconContainerColor = if (isDestructive) {
        mokoColor(SharedRes.colors.errorContainer)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val iconColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = Dimens.Large, vertical = Dimens.Large),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.IconContainer)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(iconResId),
                contentDescription = null,
                tint = iconColor,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Dimens.ExtraSmall),
            )
        }
        if (showChevron) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Large, vertical = Dimens.MediumLarge)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Dimens.ExtraSmall),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = HuKiSwitchDefaults.colors(),
            thumbContent = HuKiSwitchDefaults.thumbContent(checked),
            modifier = Modifier
                .padding(start = Dimens.Large)
                .testTag(testTag),
        )
    }
}

@Preview
@Composable
private fun SettingsContentPreview() {
    HuKiTheme {
        SettingsContent(
            uiState = SettingsUiState.Default,
            uiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onMapLabelScaleClicked = {},
            onHikingLayerSettingsClicked = {},
        )
    }
}
