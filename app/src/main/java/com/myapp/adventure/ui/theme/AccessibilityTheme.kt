package com.myapp.adventure.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal val LocalReduceMotion = staticCompositionLocalOf { false }
internal val LocalHighContrast = staticCompositionLocalOf { false }

internal fun contrastRatio(a: Color, b: Color): Double {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + 0.05) / (darker + 0.05)
}

internal fun ColorScheme.withHighContrast(isDark: Boolean): ColorScheme {
    val background = if (isDark) Color.Black else Color.White
    val foreground = if (isDark) Color.White else Color.Black

    return copy(
        primary = foreground,
        onPrimary = background,
        primaryContainer = background,
        onPrimaryContainer = foreground,
        inversePrimary = foreground,

        secondary = foreground,
        onSecondary = background,
        secondaryContainer = background,
        onSecondaryContainer = foreground,

        tertiary = foreground,
        onTertiary = background,
        tertiaryContainer = background,
        onTertiaryContainer = foreground,

        background = background,
        onBackground = foreground,
        surface = background,
        onSurface = foreground,
        surfaceVariant = background,
        onSurfaceVariant = foreground,
        surfaceTint = background,
        inverseSurface = foreground,
        inverseOnSurface = background,
        surfaceBright = background,
        surfaceDim = background,
        surfaceContainer = background,
        surfaceContainerHigh = background,
        surfaceContainerHighest = background,
        surfaceContainerLow = background,
        surfaceContainerLowest = background,

        error = foreground,
        onError = background,
        errorContainer = background,
        onErrorContainer = foreground,

        outline = foreground,
        outlineVariant = foreground,
        scrim = foreground,
    )
}

internal fun AdventureExtendedColors.withHighContrast(isDark: Boolean): AdventureExtendedColors {
    val foreground = if (isDark) Color.White else Color.Black
    return copy(
        statusSuccess = foreground,
        statusWarning = foreground,
        statusDanger = foreground,
        statusInfo = foreground,
        statusNeutral = foreground,
    )
}
