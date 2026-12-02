package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.mokoString

@Composable
fun TopBarNavigationButton(
    isClose: Boolean,
    backContentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        modifier = modifier,
        onClick = onClick,
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(if (isClose) R.drawable.ic_close else R.drawable.ic_back),
            contentDescription = if (isClose) mokoString(SharedRes.strings.a11y_close) else backContentDescription,
        )
    }
}

@Preview
@Composable
private fun TopBarNavigationButtonPreview() {
    HuKiTheme {
        Row {
            TopBarNavigationButton(isClose = false, backContentDescription = "Back", onClick = {})
            TopBarNavigationButton(isClose = true, backContentDescription = "Back", onClick = {})
        }
    }
}
