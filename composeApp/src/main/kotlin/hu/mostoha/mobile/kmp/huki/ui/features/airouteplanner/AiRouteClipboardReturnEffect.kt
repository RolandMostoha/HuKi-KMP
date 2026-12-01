package hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore
import hu.mostoha.mobile.kmp.huki.util.AiRouteClipboard
import org.koin.compose.koinInject

@Composable
fun AiRouteClipboardReturnEffect(incomingLinkStore: IncomingLinkStore = koinInject()) {
    val context = LocalContext.current
    // Android hands the clipboard only to a focused window: the activity's, or a modal sheet's of its own
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(isWindowFocused) {
        if (isWindowFocused) AiRouteClipboard.checkOnReturn(context, incomingLinkStore)
    }
}
