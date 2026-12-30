package hu.mostoha.mobile.kmp.huki.ui.features.offlinedownload

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.map.MapUiState
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadStep
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadUiEffects
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadUiEvents
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadUiState
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadViewModel
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineLayerDownload
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineLayerKind
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineLayerOption
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineSizeEstimate
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.DragHandle
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiAlertDialog
import hu.mostoha.mobile.kmp.huki.ui.components.NegativeButton
import hu.mostoha.mobile.kmp.huki.ui.components.PrimaryButton
import hu.mostoha.mobile.kmp.huki.ui.components.SecondaryButton
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.FileSizeFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId
import org.koin.compose.viewmodel.koinViewModel
import java.text.NumberFormat
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineDownloadBottomSheet(
    source: OfflineDownloadSource,
    mapUiState: MapUiState,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onManageAreasClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OfflineDownloadViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(source) {
        viewModel.onEvent(
            OfflineDownloadUiEvents.Opened(
                source = source,
                baseLayer = mapUiState.baseLayer,
                visibleOverlays = mapUiState.visibleOverlays,
            ),
        )
    }
    LaunchedEffect(viewModel) {
        viewModel.uiEffects.collect { effect ->
            when (effect) {
                OfflineDownloadUiEffects.Dismiss -> onDismiss()
                is OfflineDownloadUiEffects.Started -> Unit
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Transparent,
        dragHandle = { DragHandle(verticalPadding = Dimens.SmallMedium) },
        modifier = modifier.testTagAsResourceId(TestTags.OFFLINE_DOWNLOAD_SHEET),
    ) {
        Crossfade(targetState = uiState.isOpenedFor(source), label = "OfflineDownloadOpening") { isOpened ->
            if (isOpened) {
                OfflineDownloadContent(
                    uiState = uiState,
                    onEvent = viewModel::onEvent,
                    onClose = onDismiss,
                    onManageAreasClick = onManageAreasClick,
                )
            } else {
                Spacer(modifier = Modifier.fillMaxWidth().height(Dimens.OfflineDownloadOpeningHeight))
            }
        }
    }
}

/**
 * [areaLimitText] replaces the total of an area that can't be downloaded.
 */
@Composable
internal fun OfflineDownloadContent(
    uiState: OfflineDownloadUiState,
    onEvent: (OfflineDownloadUiEvents) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onManageAreasClick: () -> Unit = {},
    areaLimitText: String? = null,
) {
    AnimatedContent(
        targetState = uiState.step,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .then(
                if (uiState.step == OfflineDownloadStep.DOWNLOADING && !uiState.isPaused) {
                    Modifier.keepScreenOn()
                } else {
                    Modifier
                },
            ),
        label = "OfflineDownloadStep",
    ) { step ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Dimens.ExtraLarge),
        ) {
            when (step) {
                OfflineDownloadStep.SELECT_LAYERS -> SheetHeader(
                    mokoString(SharedRes.strings.offline_download_title),
                    onClose,
                )
                OfflineDownloadStep.DOWNLOADING -> SheetHeader(
                    mokoString(
                        if (uiState.isPaused) {
                            SharedRes.strings.offline_download_paused_title
                        } else {
                            SharedRes.strings.offline_download_downloading_title
                        },
                    ),
                    onClose,
                )
                OfflineDownloadStep.DONE -> Unit
            }
            Column(
                modifier = Modifier.padding(horizontal = Dimens.ExtraLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.Medium),
            ) {
                when (step) {
                    OfflineDownloadStep.SELECT_LAYERS -> SelectLayersStep(
                        uiState = uiState,
                        onEvent = onEvent,
                        onManageAreasClick = onManageAreasClick,
                        areaLimitText = areaLimitText,
                    )
                    OfflineDownloadStep.DOWNLOADING -> DownloadingStep(uiState, onEvent)
                    OfflineDownloadStep.DONE -> DoneStep(uiState, onEvent, onManageAreasClick)
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ExtraLarge, end = Dimens.Large),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag(TestTags.OFFLINE_DOWNLOAD_CLOSE_BUTTON),
            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_close),
                contentDescription = mokoString(SharedRes.strings.a11y_close),
            )
        }
    }
}

@Composable
private fun ColumnScope.SelectLayersStep(
    uiState: OfflineDownloadUiState,
    onEvent: (OfflineDownloadUiEvents) -> Unit,
    onManageAreasClick: () -> Unit,
    areaLimitText: String?,
) {
    Column {
        uiState.options.forEach { option ->
            LayerOptionRow(
                option = option,
                showEstimate = areaLimitText == null,
                onToggle = { onEvent(OfflineDownloadUiEvents.LayerToggled(option.id)) },
            )
        }
    }
    if (!uiState.hasDownloadableLayers) {
        Text(
            text = mokoString(SharedRes.strings.offline_download_no_layers),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.dividerColor)
    val limitText = areaLimitText ?: uiState.downloadLimitText?.let { mokoString(it) }
    Crossfade(targetState = limitText, label = "OfflineDownloadTotal") { limitText ->
        if (limitText != null) {
            Text(
                text = limitText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.OfflineDownloadTotalRowHeight)
                    .wrapContentHeight(Alignment.CenterVertically),
            )
        } else {
            OfflineTotalRow(uiState.totalEstimate, Modifier.testTag(TestTags.OFFLINE_DOWNLOAD_TOTAL))
        }
    }
    AnimatedVisibility(visible = uiState.canManageAreas) { ManageAreasButton(onManageAreasClick) }
    AnimatedVisibility(visible = uiState.isOffline) { OfflineNotice() }
    PrimaryButton(
        iconResId = R.drawable.ic_download,
        text = downloadButtonText(
            if (areaLimitText ==
                null
            ) {
                uiState.totalEstimate
            } else {
                OfflineSizeEstimate.Unavailable
            },
        ),
        onClick = { onEvent(OfflineDownloadUiEvents.DownloadClicked) },
        enabled = uiState.isDownloadEnabled && areaLimitText == null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestTags.OFFLINE_DOWNLOAD_START_BUTTON),
    )
}

@Composable
private fun downloadButtonText(total: OfflineSizeEstimate): String =
    if (total is OfflineSizeEstimate.Ready && total.sizeBytes > 0) {
        mokoString(
            SharedRes.strings.offline_download_start_with_size,
            FileSizeFormatter.formatEstimate(total.sizeBytes),
        )
    } else {
        mokoString(SharedRes.strings.offline_download_start)
    }

@Composable
private fun LayerOptionRow(option: OfflineLayerOption, showEstimate: Boolean, onToggle: () -> Unit) {
    var isOnlineOnlyInfoVisible by rememberSaveable { mutableStateOf(false) }
    if (isOnlineOnlyInfoVisible) {
        HuKiAlertDialog(
            title = mokoString(SharedRes.strings.offline_download_online_only),
            message = mokoString(SharedRes.strings.offline_download_online_only_message, mokoString(option.title)),
            confirmText = mokoString(SharedRes.strings.alert_ok),
            isDestructive = false,
            onConfirm = { isOnlineOnlyInfoVisible = false },
            onDismiss = { isOnlineOnlyInfoVisible = false },
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.MediumLarge),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (option.isOnlineOnly) {
                    Modifier.clickable { isOnlineOnlyInfoVisible = true }
                } else {
                    Modifier.toggleable(value = option.isSelected, role = Role.Checkbox, onValueChange = { onToggle() })
                },
            )
            .alpha(if (option.isOnlineOnly) DISABLED_ALPHA else 1f)
            .padding(vertical = Dimens.SmallMedium),
    ) {
        Image(
            painter = painterResource(option.image.drawableResId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Dimens.OfflineDownloadLayerImageSize)
                .clip(MaterialTheme.shapes.small),
        )
        Box(modifier = Modifier.weight(1f)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mokoString(option.title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (showEstimate && !option.isOnlineOnly) LayerSize(option.estimate)
                }
                Row {
                    Text(
                        text = mokoString(
                            when (option.kind) {
                                OfflineLayerKind.BASE_MAP -> SharedRes.strings.offline_download_base_map
                                OfflineLayerKind.OVERLAY -> SharedRes.strings.offline_download_overlay
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.weight(1f).widthIn(min = Dimens.Small))
                    val estimate = option.estimate
                    if (option.isOnlineOnly) {
                        Text(
                            text = mokoString(SharedRes.strings.offline_download_online_only),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (showEstimate && estimate is OfflineSizeEstimate.Ready && !estimate.isAlreadyDownloaded) {
                        Text(
                            text = countsText(estimate.counts),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
            if (showEstimate && !option.isOnlineOnly) {
                CenteredLayerEstimate(option.estimate, Modifier.align(Alignment.CenterEnd))
            }
        }
        Checkbox(checked = option.isSelected, onCheckedChange = null, enabled = !option.isOnlineOnly)
    }
}

@Composable
private fun CenteredLayerEstimate(estimate: OfflineSizeEstimate, modifier: Modifier = Modifier) {
    val isAlreadyDownloaded = estimate is OfflineSizeEstimate.Ready && estimate.isAlreadyDownloaded
    Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(visible = estimate is OfflineSizeEstimate.Loading, enter = fadeIn(), exit = fadeOut()) {
            EstimateProgress()
        }
        AnimatedVisibility(visible = isAlreadyDownloaded, enter = fadeIn(), exit = fadeOut()) {
            AlreadyDownloadedText()
        }
    }
}

@Composable
private fun LayerSize(estimate: OfflineSizeEstimate) {
    AnimatedContent(targetState = estimate, label = "LayerSize") { state ->
        when (state) {
            OfflineSizeEstimate.Loading -> Spacer(modifier = Modifier.size(Dimens.OfflineDownloadEstimateProgressSize))
            OfflineSizeEstimate.Unavailable -> Text(
                text = mokoString(SharedRes.strings.offline_download_size_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            is OfflineSizeEstimate.Ready -> if (state.isAlreadyDownloaded) {
                // Only keeps the title clear of the text centered over the row
                AlreadyDownloadedText(
                    modifier = Modifier
                        .padding(start = Dimens.Small)
                        .alpha(0f)
                        .clearAndSetSemantics {},
                )
            } else {
                Text(
                    text = FileSizeFormatter.formatEstimate(state.sizeBytes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = Dimens.Small),
                )
            }
        }
    }
}

@Composable
internal fun OfflineTotalRow(total: OfflineSizeEstimate, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.OfflineDownloadTotalRowHeight),
    ) {
        Text(
            text = when {
                total is OfflineSizeEstimate.Ready && total.isAlreadyDownloaded ->
                    mokoString(SharedRes.strings.offline_download_total_title)
                total is OfflineSizeEstimate.Ready && total.counts.isNotEmpty() ->
                    mokoString(SharedRes.strings.offline_download_total, countsText(total.counts))
                else -> mokoString(SharedRes.strings.offline_download_total, "–")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        AnimatedContent(targetState = total, label = "TotalEstimate") { state ->
            when (state) {
                OfflineSizeEstimate.Loading -> EstimateProgress()
                OfflineSizeEstimate.Unavailable -> Text(
                    text = mokoString(SharedRes.strings.offline_download_size_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                is OfflineSizeEstimate.Ready -> if (state.isAlreadyDownloaded) {
                    AlreadyDownloadedText()
                } else {
                    Text(
                        text = FileSizeFormatter.formatEstimate(state.sizeBytes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlreadyDownloadedText(modifier: Modifier = Modifier) {
    Text(
        text = mokoString(SharedRes.strings.offline_download_already_downloaded),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun countsText(counts: Map<OfflineCountUnit, Long>): String =
    OfflineCountUnit.entries.mapNotNull { unit ->
        val count = counts[unit] ?: return@mapNotNull null
        countText(unit, formatCount(count))
    }.joinToString(" · ")

@Composable
private fun EstimateProgress() {
    CircularProgressIndicator(
        modifier = Modifier.size(Dimens.OfflineDownloadEstimateProgressSize),
        strokeWidth = Dimens.OfflineDownloadEstimateProgressStroke,
    )
}

@Composable
private fun formatCount(count: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { NumberFormat.getIntegerInstance(locale) }.format(count)
}

@Composable
private fun ColumnScope.DownloadingStep(uiState: OfflineDownloadUiState, onEvent: (OfflineDownloadUiEvents) -> Unit) {
    DownloadSummary(uiState)
    LayerDownloads(uiState.layerDownloads)
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Medium)) {
        if (uiState.isPaused) {
            SecondaryButton(
                iconResId = null,
                text = mokoString(SharedRes.strings.offline_download_resume),
                onClick = { onEvent(OfflineDownloadUiEvents.ResumeClicked) },
                enabled = !uiState.isOffline,
                modifier = Modifier
                    .weight(1f)
                    .testTag(TestTags.OFFLINE_DOWNLOAD_RESUME_BUTTON),
            )
        } else {
            SecondaryButton(
                iconResId = null,
                text = mokoString(SharedRes.strings.offline_download_pause),
                onClick = { onEvent(OfflineDownloadUiEvents.PauseClicked) },
                modifier = Modifier
                    .weight(1f)
                    .testTag(TestTags.OFFLINE_DOWNLOAD_PAUSE_BUTTON),
            )
        }
        NegativeButton(
            text = mokoString(SharedRes.strings.offline_download_cancel),
            onClick = { onEvent(OfflineDownloadUiEvents.CancelClicked) },
            modifier = Modifier
                .weight(1f)
                .testTag(TestTags.OFFLINE_DOWNLOAD_CANCEL_BUTTON),
        )
    }
    if (uiState.isCancelConfirmShown) {
        HuKiAlertDialog(
            title = mokoString(SharedRes.strings.offline_download_cancel_dialog_title),
            message = mokoString(SharedRes.strings.offline_download_cancel_dialog_message),
            confirmText = mokoString(SharedRes.strings.offline_download_cancel_dialog_confirm),
            dismissText = mokoString(SharedRes.strings.offline_download_cancel_dialog_dismiss),
            onConfirm = { onEvent(OfflineDownloadUiEvents.CancelConfirmed) },
            onDismiss = { onEvent(OfflineDownloadUiEvents.CancelDismissed) },
            confirmTestTag = TestTags.OFFLINE_DOWNLOAD_CANCEL_DIALOG_CONFIRM_BUTTON,
        )
    }
}

@Composable
private fun DownloadSummary(uiState: OfflineDownloadUiState) {
    val downloadedBytes = uiState.downloadedBytes ?: 0L
    val expectedBytes = uiState.expectedBytes
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Small)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${(uiState.fraction * PERCENT).roundToInt()}%",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = bytesProgressText(downloadedBytes, expectedBytes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        LinearProgressIndicator(
            progress = { uiState.fraction },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TestTags.OFFLINE_DOWNLOAD_PROGRESS),
        )
        Row {
            Text(
                text = uiState.remainingTimeText?.let { mokoString(it) }.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (expectedBytes != null) {
                Text(
                    text = mokoString(
                        SharedRes.strings.offline_download_size_left,
                        FileSizeFormatter.formatSize((expectedBytes - downloadedBytes).coerceAtLeast(0)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun bytesProgressText(downloadedBytes: Long, expectedBytes: Long?): String =
    if (expectedBytes == null) {
        mokoString(SharedRes.strings.offline_download_size, FileSizeFormatter.formatSize(downloadedBytes))
    } else {
        FileSizeFormatter.formatSizeProgress(downloadedBytes, expectedBytes)
    }

@Composable
private fun ColumnScope.DoneStep(
    uiState: OfflineDownloadUiState,
    onEvent: (OfflineDownloadUiEvents) -> Unit,
    onManageAreasClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (uiState.isComplete) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            mokoColor(SharedRes.colors.errorContainer)
        },
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(top = Dimens.Medium)
            .size(Dimens.OfflineDownloadDoneIconSize),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(
                if (uiState.isComplete) R.drawable.ic_check else R.drawable.ic_download,
            ),
            contentDescription = null,
            tint = if (uiState.isComplete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(Dimens.MediumLarge),
        )
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Small),
        modifier = Modifier.fillMaxWidth(),
    ) {
        StepTitle(
            text = mokoString(
                if (uiState.isComplete) {
                    SharedRes.strings.offline_download_done_title
                } else {
                    SharedRes.strings.offline_download_incomplete_title
                },
            ),
        )
        Text(
            text = mokoString(
                when {
                    !uiState.isComplete -> SharedRes.strings.offline_download_incomplete_description
                    uiState.kind == OfflineAreaKind.MANUAL -> SharedRes.strings.offline_download_done_description_manual
                    else -> SharedRes.strings.offline_download_done_description
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        uiState.downloadedBytes?.let { DownloadedSize(it) }
    }
    if (uiState.isComplete) {
        AirplaneModeTip()
    } else {
        LayerDownloads(uiState.layerDownloads)
        AnimatedVisibility(visible = uiState.isOffline) { OfflineNotice() }
        if (uiState.canManageAreas) ManageAreasButton(onManageAreasClick)
        OutlinedButton(
            onClick = { onEvent(OfflineDownloadUiEvents.RetryClicked) },
            enabled = !uiState.isOffline,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TestTags.OFFLINE_DOWNLOAD_RETRY_BUTTON),
        ) {
            Text(mokoString(SharedRes.strings.offline_download_retry))
        }
    }
    PrimaryButton(
        iconResId = null,
        text = mokoString(SharedRes.strings.offline_download_done),
        onClick = { onEvent(OfflineDownloadUiEvents.DoneClicked) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestTags.OFFLINE_DOWNLOAD_DONE_BUTTON),
    )
}

@Composable
private fun ManageAreasButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestTags.OFFLINE_DOWNLOAD_MANAGE_AREAS_BUTTON),
    ) {
        Text(mokoString(SharedRes.strings.offline_download_manage_areas))
    }
}

@Composable
private fun AirplaneModeTip() {
    val airplaneMode = mokoString(SharedRes.strings.offline_download_airplane_mode)
    val tip = mokoString(SharedRes.strings.offline_download_airplane_tip, airplaneMode)
    val start = tip.indexOf(airplaneMode)
    NoticeCard(
        iconResId = R.drawable.ic_airplanemode_active,
        iconTint = MaterialTheme.colorScheme.primary,
        text = buildAnnotatedString {
            append(tip)
            if (start >= 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, start + airplaneMode.length)
        },
    )
}

@Composable
private fun OfflineNotice() {
    NoticeCard(
        iconResId = R.drawable.ic_cloud_off,
        iconTint = MaterialTheme.colorScheme.error,
        text = AnnotatedString(mokoString(SharedRes.strings.offline_download_offline)),
        modifier = Modifier.testTag(TestTags.OFFLINE_DOWNLOAD_OFFLINE_NOTICE),
    )
}

@Composable
private fun NoticeCard(
    @DrawableRes iconResId: Int,
    iconTint: Color,
    text: AnnotatedString,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.Small),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.MediumLarge),
            modifier = Modifier.padding(horizontal = Dimens.Large, vertical = Dimens.MediumLarge),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(iconResId),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(Dimens.IconSmall),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LayerDownloads(layerDownloads: List<OfflineLayerDownload>) {
    Column {
        layerDownloads.forEach { LayerDownloadRow(it) }
    }
}

@Composable
private fun LayerDownloadRow(layer: OfflineLayerDownload) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.MediumLarge),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.SmallMedium),
    ) {
        Image(
            painter = painterResource(layer.image.drawableResId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Dimens.OfflineDownloadProgressLayerImageSize)
                .clip(MaterialTheme.shapes.small),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.ExtraSmall),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Small),
            ) {
                Text(
                    text = mokoString(layer.title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                LayerDownloadHeadline(layer)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Small),
            ) {
                Box(modifier = Modifier.weight(1f)) { LayerDownloadStatus(layer) }
                LayerDownloadDetail(layer)
            }
            if (!layer.hasFailed) {
                // Stays full once the layer is done, so the row keeps its height while the others continue
                LinearProgressIndicator(
                    progress = { if (layer.isComplete) 1f else layer.fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LayerDownloadStatus(layer: OfflineLayerDownload) {
    when {
        layer.isComplete -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.ExtraSmall),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.IconExtraSmall),
            )
            Text(
                text = mokoString(SharedRes.strings.offline_download_layer_done),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        layer.hasFailed -> Text(
            text = mokoString(layer.failureText),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        layer.totalCount > 0 -> Text(
            text = countText(layer.unit, "${formatCount(layer.completedCount)} / ${formatCount(layer.totalCount)}"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LayerDownloadHeadline(layer: OfflineLayerDownload) {
    val text = when {
        layer.hasFailed -> null
        layer.isComplete -> layer.downloadedBytes?.let { FileSizeFormatter.formatSize(it) }
        else -> "${(layer.fraction * PERCENT).roundToInt()}%"
    } ?: return
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
    )
}

@Composable
private fun LayerDownloadDetail(layer: OfflineLayerDownload) {
    val text = when {
        layer.hasFailed -> return
        layer.isComplete -> countText(layer.unit, formatCount(layer.totalCount))
        else -> layerBytesText(layer)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

private fun layerBytesText(layer: OfflineLayerDownload): String {
    val downloaded = layer.downloadedBytes ?: 0L
    val expected = layer.expectedBytes ?: return FileSizeFormatter.formatSize(downloaded)
    return FileSizeFormatter.formatSizeProgress(downloaded, expected)
}

@Composable
private fun countText(unit: OfflineCountUnit, count: String): String =
    mokoString(
        when (unit) {
            OfflineCountUnit.TILES -> SharedRes.strings.offline_download_tile_count
            OfflineCountUnit.PACKS -> SharedRes.strings.offline_download_pack_count
        },
        count,
    )

@Composable
private fun DownloadedSize(bytes: Long, modifier: Modifier = Modifier) {
    Text(
        text = mokoString(SharedRes.strings.offline_download_size, FileSizeFormatter.formatSize(bytes)),
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StepTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    )
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadSelectLayersPreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = OfflineDownloadUiState(
                options = listOf(
                    OfflineLayerOption(
                        id = "mapbox:OUTDOORS",
                        title = SharedRes.strings.layers_base_outdoors_title,
                        image = SharedRes.images.ic_layers_outdoors,
                        kind = OfflineLayerKind.BASE_MAP,
                        isSelected = true,
                        estimate = OfflineSizeEstimate.Ready(
                            counts = mapOf(OfflineCountUnit.PACKS to 16L),
                            sizeBytes = 44_040_192,
                        ),
                    ),
                    OfflineLayerOption(
                        id = "tileset:turistautak",
                        title = SharedRes.strings.layers_overlay_hiking_title,
                        image = SharedRes.images.ic_layers_hiking,
                        kind = OfflineLayerKind.OVERLAY,
                        isSelected = true,
                        estimate = OfflineSizeEstimate.Ready(
                            counts = mapOf(OfflineCountUnit.TILES to 1_184L),
                            sizeBytes = 18_874_368,
                        ),
                    ),
                ),
            ),
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadEstimatingPreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = OfflineDownloadUiState(
                options = listOf(
                    OfflineLayerOption(
                        id = "mapbox:OUTDOORS",
                        title = SharedRes.strings.layers_base_outdoors_title,
                        image = SharedRes.images.ic_layers_outdoors,
                        kind = OfflineLayerKind.BASE_MAP,
                        isSelected = true,
                    ),
                    OfflineLayerOption(
                        id = "tileset:turistautak",
                        title = SharedRes.strings.layers_overlay_hiking_title,
                        image = SharedRes.images.ic_layers_hiking,
                        kind = OfflineLayerKind.OVERLAY,
                        isSelected = false,
                        estimate = OfflineSizeEstimate.Ready(
                            counts = mapOf(OfflineCountUnit.TILES to 1_184L),
                            sizeBytes = 18_874_368,
                        ),
                    ),
                ),
            ),
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadAlreadyDownloadedPreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = OfflineDownloadUiState(
                options = listOf(
                    OfflineLayerOption(
                        id = "mapbox:OUTDOORS",
                        title = SharedRes.strings.layers_base_outdoors_title,
                        image = SharedRes.images.ic_layers_outdoors,
                        kind = OfflineLayerKind.BASE_MAP,
                        isSelected = true,
                    ),
                    OfflineLayerOption(
                        id = "tileset:turistautak",
                        title = SharedRes.strings.layers_overlay_hiking_title,
                        image = SharedRes.images.ic_layers_hiking,
                        kind = OfflineLayerKind.OVERLAY,
                        isSelected = true,
                        estimate = OfflineSizeEstimate.Ready(
                            counts = mapOf(OfflineCountUnit.PACKS to 0L),
                            sizeBytes = 0,
                        ),
                    ),
                ),
            ),
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadNoLayersPreview() {
    HuKiTheme {
        OfflineDownloadContent(uiState = OfflineDownloadUiState(), onEvent = {}, onClose = {})
    }
}

private val previewDownloadingState = OfflineDownloadUiState(
    step = OfflineDownloadStep.DOWNLOADING,
    layerDownloads = listOf(
        OfflineLayerDownload(
            id = "mapbox:OUTDOORS",
            title = SharedRes.strings.layers_base_outdoors_title,
            image = SharedRes.images.ic_layers_outdoors,
            unit = OfflineCountUnit.PACKS,
            fraction = 1f,
            completedCount = 16,
            totalCount = 16,
            downloadedBytes = 42_000_000,
            expectedBytes = 42_000_000,
            isComplete = true,
        ),
        OfflineLayerDownload(
            id = "tileset:turistautak",
            title = SharedRes.strings.layers_overlay_hiking_title,
            image = SharedRes.images.ic_layers_hiking,
            unit = OfflineCountUnit.TILES,
            fraction = 0.35f,
            completedCount = 412,
            totalCount = 1_184,
            downloadedBytes = 6_000_000,
            expectedBytes = 18_000_000,
        ),
    ),
    fraction = 0.67f,
    downloadedBytes = 48_000_000,
    remainingTime = 25.seconds,
)

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadDownloadingPreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = previewDownloadingState,
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadPausedPreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = previewDownloadingState.copy(isPaused = true, remainingTime = null),
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadCancelConfirmPreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = previewDownloadingState.copy(isCancelConfirmShown = true),
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadDonePreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = OfflineDownloadUiState(
                step = OfflineDownloadStep.DONE,
                fraction = 1f,
                downloadedBytes = 60_000_000,
                isComplete = true,
            ),
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadIncompletePreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = OfflineDownloadUiState(
                step = OfflineDownloadStep.DONE,
                layerDownloads = listOf(
                    OfflineLayerDownload(
                        id = "tileset:turistautak",
                        title = SharedRes.strings.layers_overlay_hiking_title,
                        image = SharedRes.images.ic_layers_hiking,
                        unit = OfflineCountUnit.TILES,
                        fraction = 0.8f,
                        hasFailed = true,
                        failure = OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED,
                    ),
                ),
                fraction = 0.8f,
            ),
            onEvent = {},
            onClose = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OfflineDownloadLimitsPreview() {
    HuKiTheme {
        OfflineDownloadContent(
            uiState = OfflineDownloadUiState(
                options = listOf(
                    OfflineLayerOption(
                        id = "online_only_MAPNIK",
                        title = SharedRes.strings.layers_base_mapnik_title,
                        image = SharedRes.images.ic_layers_mapnik,
                        kind = OfflineLayerKind.BASE_MAP,
                        isSelected = false,
                        isOnlineOnly = true,
                    ),
                    OfflineLayerOption(
                        id = "tileset:turistautak",
                        title = SharedRes.strings.layers_overlay_hiking_title,
                        image = SharedRes.images.ic_layers_hiking,
                        kind = OfflineLayerKind.OVERLAY,
                        isSelected = true,
                        estimate = OfflineSizeEstimate.Ready(mapOf(OfflineCountUnit.TILES to 4_260L), 8_000_000),
                    ),
                ),
                availableBytes = 5_000_000,
            ),
            onEvent = {},
            onClose = {},
        )
    }
}

private const val PERCENT = 100

private const val DISABLED_ALPHA = 0.6f
