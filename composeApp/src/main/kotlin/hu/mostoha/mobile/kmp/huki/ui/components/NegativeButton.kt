package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.mokoColor

@Composable
fun NegativeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconResId: Int? = null,
    enabled: Boolean = true,
    size: ButtonSize = ButtonSize.REGULAR,
) {
    BaseButton(
        iconResId = iconResId,
        text = text,
        colors = ButtonDefaults.buttonColors(
            containerColor = mokoColor(SharedRes.colors.errorContainer),
            contentColor = MaterialTheme.colorScheme.error,
        ),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = size,
    )
}

@Preview
@Composable
private fun NegativeButtonPreview() {
    HuKiTheme {
        NegativeButton(text = "Cancel", onClick = {})
    }
}

@Preview
@Composable
private fun NegativeButtonIconPreview() {
    HuKiTheme {
        NegativeButton(text = "Delete", onClick = {}, iconResId = R.drawable.ic_close)
    }
}
