package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

@Composable
fun FontScaleLimit(maxFontScale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= maxFontScale) {
        content()
    } else {
        val limitedDensity = remember(density.density, maxFontScale) { Density(density.density, maxFontScale) }
        CompositionLocalProvider(LocalDensity provides limitedDensity, content = content)
    }
}
