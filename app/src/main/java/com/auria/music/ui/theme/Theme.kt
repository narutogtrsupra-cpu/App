package com.auria.music.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.auria.music.domain.model.ThemeMode

/**
 * Brand values that Material's ColorScheme has no slot for.
 * Read with MaterialTheme.auria.
 */
@Immutable
data class AuriaExtras(
    val accent: Color,
    val accentEnd: Color,
    val isDark: Boolean,
) {
    /** Full-strength accent gradient, for decorative fills and the logo. */
    val gradient: Brush = Brush.linearGradient(listOf(accent, accentEnd))

    /** Softer gradient that keeps text readable on top (used by primary buttons). */
    val buttonGradient: Brush = Brush.linearGradient(listOf(accent, lerp(accent, accentEnd, 0.45f)))
}

val LocalAuriaExtras = staticCompositionLocalOf {
    AuriaExtras(AccentColor.Violet.primary, AccentColor.Violet.secondary, isDark = true)
}

val MaterialTheme.auria: AuriaExtras
    @Composable
    @ReadOnlyComposable
    get() = LocalAuriaExtras.current

private fun onColorFor(color: Color): Color =
    if (color.luminance() > 0.5f) Color.Black else Color.White

private fun darkScheme(accent: AccentColor, amoled: Boolean): ColorScheme {
    val background = if (amoled) AuriaPalette.Black else AuriaPalette.Charcoal
    return darkColorScheme(
        primary = accent.primary,
        onPrimary = onColorFor(accent.primary),
        primaryContainer = lerp(background, accent.primary, 0.28f),
        onPrimaryContainer = Color.White,
        secondary = accent.secondary,
        onSecondary = onColorFor(accent.secondary),
        secondaryContainer = lerp(background, accent.secondary, 0.22f),
        onSecondaryContainer = Color.White,
        background = background,
        onBackground = AuriaPalette.OnDark,
        surface = background,
        onSurface = AuriaPalette.OnDark,
        surfaceVariant = if (amoled) Color(0xFF16161A) else Color(0xFF1C1C20),
        onSurfaceVariant = AuriaPalette.OnDarkVariant,
        surfaceContainerLowest = background,
        surfaceContainerLow = if (amoled) Color(0xFF0B0B0D) else Color(0xFF17171A),
        surfaceContainer = if (amoled) Color(0xFF141417) else Color(0xFF1C1C20),
        surfaceContainerHigh = if (amoled) Color(0xFF1C1C21) else Color(0xFF26262B),
        surfaceContainerHighest = if (amoled) Color(0xFF26262C) else Color(0xFF303036),
        outline = Color(0xFF52525B),
        outlineVariant = Color(0xFF2A2A2F),
        error = AuriaPalette.ErrorDark,
        onError = Color.Black,
    )
}

private fun lightScheme(accent: AccentColor): ColorScheme = lightColorScheme(
    primary = accent.primary,
    onPrimary = onColorFor(accent.primary),
    primaryContainer = lerp(Color.White, accent.primary, 0.18f),
    onPrimaryContainer = AuriaPalette.OnLight,
    secondary = accent.secondary,
    onSecondary = onColorFor(accent.secondary),
    secondaryContainer = lerp(Color.White, accent.secondary, 0.18f),
    onSecondaryContainer = AuriaPalette.OnLight,
    background = AuriaPalette.LightBackground,
    onBackground = AuriaPalette.OnLight,
    surface = AuriaPalette.LightBackground,
    onSurface = AuriaPalette.OnLight,
    surfaceVariant = Color(0xFFEEEEF2),
    onSurfaceVariant = AuriaPalette.OnLightVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F6F9),
    surfaceContainer = Color(0xFFF0F0F4),
    surfaceContainerHigh = Color(0xFFEAEAEF),
    surfaceContainerHighest = Color(0xFFE3E3E9),
    outline = Color(0xFF8A8A94),
    outlineVariant = Color(0xFFD4D4DB),
    error = AuriaPalette.ErrorLight,
    onError = Color.White,
)

/**
 * App theme. Settings (Phase 13) will feed these parameters from DataStore.
 *
 * @param amoled true gives pure black backgrounds in dark mode; ignored in light mode.
 * @param dynamicColor true uses the Material You palette from the wallpaper. It only takes
 *   effect on Android 12 (API 31) and newer; older versions keep the brand accent.
 */
@Composable
fun AuriaTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    amoled: Boolean = true,
    accent: AccentColor = AccentColor.Violet,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
    }
    val context = LocalContext.current
    val useDynamic = dynamicColor && supportsDynamicColor()
    val colorScheme = remember(dark, amoled, accent, useDynamic) {
        // The SDK check is written out here (not only in supportsDynamicColor) so lint can see it.
        if (useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context).withAmoled(amoled) else dynamicLightColorScheme(context)
        } else if (dark) {
            darkScheme(accent, amoled)
        } else {
            lightScheme(accent)
        }
    }
    val extras = remember(colorScheme, dark, useDynamic) {
        if (useDynamic) {
            AuriaExtras(colorScheme.primary, colorScheme.tertiary, dark)
        } else {
            AuriaExtras(accent.primary, accent.secondary, dark)
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuriaTypography,
        shapes = AuriaShapes,
    ) {
        CompositionLocalProvider(LocalAuriaExtras provides extras, content = content)
    }
}

/** Material You colors exist from Android 12. */
fun supportsDynamicColor(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private fun ColorScheme.withAmoled(amoled: Boolean): ColorScheme =
    if (!amoled) this else copy(
        background = AuriaPalette.Black,
        surface = AuriaPalette.Black,
        surfaceContainerLowest = AuriaPalette.Black,
    )

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
