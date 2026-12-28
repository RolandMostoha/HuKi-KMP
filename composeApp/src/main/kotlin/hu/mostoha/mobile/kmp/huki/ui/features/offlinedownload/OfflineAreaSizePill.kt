package hu.mostoha.mobile.kmp.huki.ui.features.offlinedownload

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@Composable
fun OfflineAreaSizePill(
    areaSquareKilometers: Double,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    testTag: String = TestTags.OFFLINE_DOWNLOAD_AREA,
) {
    val area = DistanceFormatter.formatArea(areaSquareKilometers)
    val description = mokoString(SharedRes.strings.offline_download_area_a11y, area)
    Surface(
        modifier = modifier
            .testTagAsResourceId(testTag)
            .clearAndSetSemantics { contentDescription = description },
        shape = CircleShape,
        color = if (isError) MaterialTheme.colorScheme.error else mokoColor(SharedRes.colors.offlineAreaOutline),
        contentColor = if (isError) {
            MaterialTheme.colorScheme.onError
        } else {
            mokoColor(
                SharedRes.colors.onOfflineAreaOutline,
            )
        },
        shadowElevation = Dimens.Small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.Medium, vertical = Dimens.Small),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_select),
                contentDescription = null,
                modifier = Modifier.size(Dimens.OfflineAreaPillIconSize),
            )
            Text(
                text = area,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Preview
@Composable
private fun OfflineAreaSizePillPreview() {
    HuKiTheme {
        OfflineAreaSizePill(areaSquareKilometers = 61.4)
    }
}

@Preview
@Composable
private fun OfflineAreaSizePillErrorPreview() {
    HuKiTheme {
        OfflineAreaSizePill(areaSquareKilometers = 214.0, isError = true)
    }
}
