package hu.mostoha.mobile.kmp.huki.ui.features.offlineareas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineStorageUiModel
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.InfoTooltipBox
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.FileSizeFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineStorageCard(storage: OfflineStorageUiModel, modifier: Modifier = Modifier) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.Large),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.5.dp,
    ) {
        Row(
            modifier = Modifier
                .clickable(
                    onClickLabel = mokoString(SharedRes.strings.offline_areas_a11y_vector_packs_info),
                    role = Role.Button,
                    onClick = { coroutineScope.launch { tooltipState.show() } },
                )
                .testTag(TestTags.OFFLINE_AREAS_STORAGE)
                .height(IntrinsicSize.Min)
                .padding(Dimens.Large),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Large),
        ) {
            StorageMeter(
                title = mokoString(SharedRes.strings.offline_areas_storage),
                value = FileSizeFormatter.formatSize(storage.usedBytes),
                limit = storage.availableBytes?.let { FileSizeFormatter.formatSize(it) },
                fraction = storage.usedFraction,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.fillMaxHeight(),
                color = MaterialTheme.colorScheme.dividerColor,
            )
            Box(modifier = Modifier.weight(1f)) {
                InfoTooltipBox(
                    title = mokoString(SharedRes.strings.offline_areas_vector_packs),
                    text = mokoString(
                        SharedRes.strings.offline_areas_vector_packs_info,
                        storage.mapboxTilePackLimit.toString(),
                    ),
                    tooltipState = tooltipState,
                ) {
                    StorageMeter(
                        title = mokoString(SharedRes.strings.offline_areas_vector_packs),
                        value = storage.mapboxTilePacks.toString(),
                        limit = storage.mapboxTilePackLimit.toString(),
                        fraction = storage.mapboxTilePackFraction,
                        hasInfoIcon = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageMeter(
    title: String,
    value: String,
    limit: String?,
    fraction: Float,
    modifier: Modifier = Modifier,
    hasInfoIcon: Boolean = false,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Small)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.ExtraSmall),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (hasInfoIcon) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_help),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.IconExtraSmall),
                )
            }
        }
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(value) }
                if (limit != null) {
                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        ),
                    ) { append(" / $limit") }
                }
            },
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            drawStopIndicator = {},
        )
    }
}

@Preview
@Composable
private fun OfflineStorageCardPreview() {
    HuKiTheme {
        OfflineStorageCard(
            storage = OfflineStorageUiModel(
                usedBytes = 170_000_000,
                availableBytes = 21_400_000_000,
                mapboxTilePacks = 210,
                mapboxTilePackLimit = 750,
            ),
            modifier = Modifier.padding(Dimens.Large),
        )
    }
}
