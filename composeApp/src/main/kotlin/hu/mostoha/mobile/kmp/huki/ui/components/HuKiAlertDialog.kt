package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuKiAlertDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = null,
    isDestructive: Boolean = true,
    confirmTestTag: String? = null,
) {
    val confirmModifier = confirmTestTag?.let { Modifier.testTagAsResourceId(it) } ?: Modifier
    BasicAlertDialog(onDismissRequest = onDismiss, modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(Dimens.ExtraLarge),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(Dimens.ExtraLarge)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = Dimens.Large)
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                )
                AdaptiveButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Dimens.ExtraLarge),
                ) {
                    if (dismissText != null) {
                        BaseButton(
                            iconResId = null,
                            text = dismissText,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            onClick = onDismiss,
                        )
                    }
                    if (isDestructive) {
                        NegativeButton(text = confirmText, onClick = onConfirm, modifier = confirmModifier)
                    } else {
                        PrimaryButton(
                            iconResId = null,
                            text = confirmText,
                            onClick = onConfirm,
                            modifier = confirmModifier,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun HuKiAlertDialogPreview() {
    HuKiTheme {
        HuKiAlertDialog(
            title = "Törlöd az összes offline területet?",
            message = "Egyik letöltött térkép sem töltődik be többé internet nélkül.",
            confirmText = "Törlés",
            dismissText = "Mégse",
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Info")
@Composable
private fun HuKiAlertDialogInfoPreview() {
    HuKiTheme {
        HuKiAlertDialog(
            title = "Route could not be saved",
            message = "Try again in a moment.",
            confirmText = "OK",
            isDestructive = false,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(fontScale = 2f)
@Composable
private fun HuKiAlertDialogLargeFontPreview() {
    HuKiTheme {
        HuKiAlertDialog(
            title = "Delete all offline areas?",
            message = "None of the downloaded maps will load without internet.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
