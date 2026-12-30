package hu.mostoha.mobile.kmp.huki.ui.features.offlineareas

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreaItem
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreasUiEffects
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreasUiEvents
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreasUiState
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreasViewModel
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineStorageUiModel
import hu.mostoha.mobile.kmp.huki.model.domain.InfoViewData
import hu.mostoha.mobile.kmp.huki.model.domain.InfoViewType
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaAge
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiAlertDialog
import hu.mostoha.mobile.kmp.huki.ui.components.InfoView
import hu.mostoha.mobile.kmp.huki.ui.components.ScreenViewEffect
import hu.mostoha.mobile.kmp.huki.ui.components.TopBarNavigationButton
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OfflineAreasScreen(
    onBack: () -> Unit,
    onOpenArea: (gpxFileUri: String) -> Unit,
    onOpenManualArea: (name: String, sourceReference: String) -> Unit,
    onDrawArea: () -> Unit,
    onOpenGuide: () -> Unit,
    isClosable: Boolean = false,
    viewModel: OfflineAreasViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ScreenViewEffect { viewModel.onEvent(OfflineAreasUiEvents.ScreenViewed) }
    OfflineAreasContent(
        uiState = uiState,
        uiEffects = viewModel.uiEffects,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onOpenArea = onOpenArea,
        onOpenManualArea = onOpenManualArea,
        onDrawArea = onDrawArea,
        onOpenGuide = onOpenGuide,
        isClosable = isClosable,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun OfflineAreasContent(
    uiState: OfflineAreasUiState,
    uiEffects: Flow<OfflineAreasUiEffects>,
    onEvent: (OfflineAreasUiEvents) -> Unit,
    onBack: () -> Unit,
    onOpenArea: (String) -> Unit,
    onOpenManualArea: (String, String) -> Unit,
    onDrawArea: () -> Unit,
    onOpenGuide: () -> Unit,
    isClosable: Boolean = false,
) {
    LaunchedEffect(uiEffects) {
        uiEffects.collect { effect ->
            when (effect) {
                OfflineAreasUiEffects.NavigateBack -> onBack()
                is OfflineAreasUiEffects.OpenArea -> onOpenArea(effect.gpxFileUri)
                is OfflineAreasUiEffects.OpenManualArea -> onOpenManualArea(effect.name, effect.sourceReference)
                OfflineAreasUiEffects.DrawArea -> onDrawArea()
                OfflineAreasUiEffects.NavigateToOfflineGuide -> onOpenGuide()
            }
        }
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val barColor = MaterialTheme.colorScheme.surfaceVariant
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag(TestTags.OFFLINE_AREAS_SCREEN_ROOT),
        containerColor = barColor,
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(text = mokoString(SharedRes.strings.offline_areas_title)) },
                navigationIcon = {
                    TopBarNavigationButton(
                        isClose = isClosable,
                        backContentDescription = mokoString(SharedRes.strings.gpx_collection_a11y_back),
                        onClick = { onEvent(OfflineAreasUiEvents.BackClicked) },
                        modifier = Modifier.testTag(TestTags.OFFLINE_AREAS_BACK_BUTTON),
                    )
                },
                actions = {
                    OfflineAreasOptionsMenu(
                        canDeleteAll = uiState.canDeleteAll,
                        onGuideClick = { onEvent(OfflineAreasUiEvents.GuideClicked) },
                        onDeleteAllClick = { onEvent(OfflineAreasUiEvents.DeleteAllClicked) },
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = barColor,
                    scrolledContainerColor = barColor,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            NewOfflineAreaFab(onClick = { onEvent(OfflineAreasUiEvents.AddClicked) })
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
            contentPadding = PaddingValues(
                start = Dimens.Large,
                end = Dimens.Large,
                top = Dimens.Small,
                bottom = innerPadding.calculateBottomPadding() + FabClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.Small),
        ) {
            uiState.storage?.let { storage ->
                item(key = "storage") {
                    OfflineStorageCard(storage = storage, modifier = Modifier.animateItem())
                }
            }
            item(key = "content") {
                Crossfade(
                    targetState = uiState.toContentState(),
                    modifier = Modifier.animateItem(),
                    label = "offline_areas_content",
                ) { state ->
                    when (state) {
                        ContentState.LOADING -> OfflineAreasLoadingView()
                        ContentState.EMPTY -> OfflineAreasEmptyView(
                            onGuideClick = { onEvent(OfflineAreasUiEvents.GuideClicked) },
                        )
                        ContentState.LIST -> OfflineAreasList(areas = uiState.areas, onEvent = onEvent)
                    }
                }
            }
        }
    }
    uiState.pendingDelete?.let { area ->
        OfflineAreaDeleteDialog(
            areaName = area.name,
            onConfirm = { onEvent(OfflineAreasUiEvents.DeleteConfirmed) },
            onDismiss = { onEvent(OfflineAreasUiEvents.DeleteDismissed) },
        )
    }
    uiState.pendingRefresh?.let { area ->
        OfflineAreaRefreshDialog(
            areaName = area.name,
            onConfirm = { onEvent(OfflineAreasUiEvents.RefreshConfirmed) },
            onDismiss = { onEvent(OfflineAreasUiEvents.RefreshDismissed) },
        )
    }
    uiState.pendingRename?.let { area ->
        OfflineAreaRenameBottomSheet(
            name = area.name,
            onDone = { onEvent(OfflineAreasUiEvents.RenameConfirmed(it)) },
            onDismiss = { onEvent(OfflineAreasUiEvents.RenameDismissed) },
        )
    }
    if (uiState.isDeleteAllPending) {
        OfflineAreasDeleteAllDialog(
            onConfirm = { onEvent(OfflineAreasUiEvents.DeleteAllConfirmed) },
            onDismiss = { onEvent(OfflineAreasUiEvents.DeleteAllDismissed) },
        )
    }
}

private val FabClearance = 88.dp

private enum class ContentState { LOADING, EMPTY, LIST }

private fun OfflineAreasUiState.toContentState(): ContentState =
    when {
        isLoading -> ContentState.LOADING
        areas.isEmpty() -> ContentState.EMPTY
        else -> ContentState.LIST
    }

@Composable
private fun OfflineAreasList(areas: List<OfflineAreaItem>, onEvent: (OfflineAreasUiEvents) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Small)) {
        Text(
            text = if (areas.size == 1) {
                mokoString(SharedRes.strings.offline_areas_count_single)
            } else {
                mokoString(SharedRes.strings.offline_areas_count, areas.size)
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = Dimens.Large, bottom = Dimens.ExtraSmall, start = Dimens.ExtraSmall),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.Large),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 0.5.dp,
        ) {
            Column {
                areas.forEachIndexed { index, area ->
                    OfflineAreaRow(
                        area = area,
                        onOpenClick = { onEvent(OfflineAreasUiEvents.OpenClicked(area)) },
                        onRefreshClick = { onEvent(OfflineAreasUiEvents.RefreshClicked(area)) },
                        onRenameClick = { onEvent(OfflineAreasUiEvents.RenameClicked(area)) },
                        onDeleteClick = { onEvent(OfflineAreasUiEvents.DeleteClicked(area)) },
                    )
                    if (index != areas.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 76.dp, end = Dimens.Large),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.dividerColor,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OfflineAreasLoadingView() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 120.dp),
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator()
    }
}

@Composable
private fun OfflineAreasEmptyView(onGuideClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Dimens.Huge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Medium),
    ) {
        InfoView(
            infoViewData = InfoViewData(
                infoViewType = InfoViewType.INFO,
                icon = SharedRes.images.ic_no_internet,
                title = SharedRes.strings.offline_areas_empty_title,
                message = SharedRes.strings.offline_areas_empty_message,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TestTags.OFFLINE_AREAS_EMPTY_VIEW),
        )
        TextButton(
            onClick = onGuideClick,
            modifier = Modifier.testTag(TestTags.OFFLINE_AREAS_EMPTY_GUIDE_BUTTON),
        ) {
            Text(
                text = mokoString(SharedRes.strings.offline_areas_empty_guide),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun OfflineAreaDeleteDialog(areaName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    HuKiAlertDialog(
        title = mokoString(SharedRes.strings.offline_areas_delete_dialog_title),
        message = mokoString(SharedRes.strings.offline_areas_delete_dialog_message, areaName),
        confirmText = mokoString(SharedRes.strings.offline_areas_action_delete),
        dismissText = mokoString(SharedRes.strings.gpx_collection_delete_dialog_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmTestTag = TestTags.OFFLINE_AREAS_DELETE_DIALOG_CONFIRM_BUTTON,
    )
}

@Composable
private fun OfflineAreaRefreshDialog(areaName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    HuKiAlertDialog(
        title = mokoString(SharedRes.strings.offline_areas_refresh_dialog_title),
        message = mokoString(SharedRes.strings.offline_areas_refresh_dialog_message, areaName),
        confirmText = mokoString(SharedRes.strings.offline_areas_refresh_dialog_confirm),
        dismissText = mokoString(SharedRes.strings.gpx_collection_delete_dialog_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        isDestructive = false,
        confirmTestTag = TestTags.OFFLINE_AREAS_REFRESH_DIALOG_CONFIRM_BUTTON,
    )
}

private val previewStorage = OfflineStorageUiModel(
    usedBytes = 331_000_000,
    availableBytes = 82_900_000_000,
    mapboxTilePacks = 116,
    mapboxTilePackLimit = 750,
)

private fun previewArea(
    id: String,
    name: String,
    status: OfflineAreaStatus = OfflineAreaStatus.COMPLETE,
    age: OfflineAreaAge = OfflineAreaAge.FRESH,
) = OfflineAreaItem(
    id = id,
    name = name,
    kind = OfflineAreaKind.GPX,
    status = status,
    sizeBytes = 67_300_000,
    rasterTiles = 901,
    mapboxTilePacks = 22,
    downloadedAt = LocalDate.parse("2026-12-18"),
    age = age,
    gpxFileUri = "external/$id.gpx",
    sourceReference = "external/$id.gpx",
)

@Preview
@Composable
private fun OfflineAreasContentPreview() {
    HuKiTheme {
        OfflineAreasContent(
            uiState = OfflineAreasUiState(
                isLoading = false,
                storage = previewStorage,
                areas = listOf(
                    previewArea("kiraly", "Király-völgyi út → Panoráma út"),
                    previewArea("borzsony", "Börzsöny", age = OfflineAreaAge.AGING),
                    previewArea("bukk", "Bükk-fennsík", age = OfflineAreaAge.OLD),
                    previewArea("okt15", "OKT-15 - Rozália téglagyár - Dobogókő", OfflineAreaStatus.INCOMPLETE),
                    previewArea("pilis", "Pilis kör", OfflineAreaStatus.DOWNLOADING),
                ),
            ),
            uiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onOpenArea = {},
            onOpenManualArea = { _, _ -> },
            onDrawArea = {},
            onOpenGuide = {},
        )
    }
}

@Preview(name = "Empty")
@Composable
private fun OfflineAreasEmptyPreview() {
    HuKiTheme {
        OfflineAreasContent(
            uiState = OfflineAreasUiState(isLoading = false, storage = previewStorage),
            uiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onOpenArea = {},
            onOpenManualArea = { _, _ -> },
            onDrawArea = {},
            onOpenGuide = {},
        )
    }
}

@Preview(name = "Loading")
@Composable
private fun OfflineAreasLoadingPreview() {
    HuKiTheme {
        OfflineAreasContent(
            uiState = OfflineAreasUiState(isLoading = true),
            uiEffects = emptyFlow(),
            onEvent = {},
            onBack = {},
            onOpenArea = {},
            onOpenManualArea = { _, _ -> },
            onDrawArea = {},
            onOpenGuide = {},
        )
    }
}
