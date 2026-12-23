package hu.mostoha.mobile.kmp.huki.ui.components

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Lifts the 3-button navigation bar's system scrim while a sheet runs behind it, so the sheet is edge to edge.
 */
@Composable
fun NavigationBarContrastEffect(isSheetBehindBar: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, isSheetBehindBar) {
        val wasEnforced = window.isNavigationBarContrastEnforced
        if (isSheetBehindBar) window.isNavigationBarContrastEnforced = false
        onDispose { window.isNavigationBarContrastEnforced = wasEnforced }
    }
}
