package hu.mostoha.mobile.kmp.huki.theme

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.util.toComposeColor

val LocalIsDarkTheme = staticCompositionLocalOf { false }

/**
 * Resolves resources in the in-app theme's night mode; [LocalContext] stays the Activity for libraries that need it.
 */
val LocalThemedContext = staticCompositionLocalOf<Context?> { null }

private val LocalAppTheme = staticCompositionLocalOf<AppTheme?> { null }

private data class AppTheme(
    val isDark: Boolean,
    val themedContext: Context?,
)

private fun lightColors(context: Context): ColorScheme =
    lightColorScheme(
        primary = SharedRes.colors.primary.toComposeColor(context),
        onPrimary = SharedRes.colors.onPrimary.toComposeColor(context),
        secondary = SharedRes.colors.secondary.toComposeColor(context),
        onSecondary = SharedRes.colors.onSecondary.toComposeColor(context),
        background = LightBackground,
        primaryContainer = SharedRes.colors.primaryContainer.toComposeColor(context),
        // Material's default secondary container is lilac, e.g. on the Slider track and selected segments
        secondaryContainer = SharedRes.colors.primaryContainer.toComposeColor(context),
        onSecondaryContainer = SharedRes.colors.primaryStrong.toComposeColor(context),
        surface = LightBackground,
        surfaceTint = LightBackground,
        surfaceVariant = LightSurfaceVariant,
    )

private fun darkColors(context: Context): ColorScheme =
    darkColorScheme(
        primary = SharedRes.colors.primary.toComposeColor(context),
        onPrimary = SharedRes.colors.onPrimary.toComposeColor(context),
        secondary = SharedRes.colors.secondary.toComposeColor(context),
        onSecondary = SharedRes.colors.onSecondary.toComposeColor(context),
        background = DarkBackground,
        primaryContainer = SharedRes.colors.primaryContainer.toComposeColor(context),
        // Material's default secondary container is lilac, e.g. on the Slider track and selected segments
        secondaryContainer = SharedRes.colors.primaryContainer.toComposeColor(context),
        onSecondaryContainer = SharedRes.colors.primaryStrong.toComposeColor(context),
        surface = DarkBackground,
        surfaceTint = DarkBackground,
        surfaceVariant = DarkSurfaceVariant,
    )

@Composable
fun HuKiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val baseContext = LocalContext.current
    val themedContext = remember(baseContext, darkTheme) { baseContext.withNightMode(darkTheme) }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                dynamicDarkColorScheme(themedContext)
            } else {
                dynamicLightColorScheme(themedContext)
            }
        }
        darkTheme -> darkColors(themedContext)
        else -> lightColors(themedContext)
    }
    CompositionLocalProvider(LocalThemedContext provides themedContext, LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}

@Composable
fun MapInkTheme(isDarkMap: Boolean, content: @Composable () -> Unit) {
    val appTheme = AppTheme(isDark = LocalIsDarkTheme.current, themedContext = LocalThemedContext.current)
    val baseContext = LocalContext.current
    val mapContext = remember(baseContext, isDarkMap) { baseContext.withNightMode(isDarkMap) }
    CompositionLocalProvider(
        LocalAppTheme provides appTheme,
        LocalThemedContext provides mapContext,
        LocalIsDarkTheme provides isDarkMap,
        content = content,
    )
}

@Composable
fun AppThemeOnMap(content: @Composable () -> Unit) {
    val appTheme = LocalAppTheme.current ?: return content()
    CompositionLocalProvider(
        LocalThemedContext provides appTheme.themedContext,
        LocalIsDarkTheme provides appTheme.isDark,
        content = content,
    )
}

/**
 * Moko colors resolve through Android resources, which follow the system night mode, not the in-app theme.
 */
internal fun Context.withNightMode(isDarkTheme: Boolean): Context {
    val nightMode = if (isDarkTheme) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    val currentConfiguration = resources.configuration
    if (currentConfiguration.uiMode and Configuration.UI_MODE_NIGHT_MASK == nightMode) return this
    val configuration = Configuration(currentConfiguration).apply {
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
    }
    return createConfigurationContext(configuration)
}
