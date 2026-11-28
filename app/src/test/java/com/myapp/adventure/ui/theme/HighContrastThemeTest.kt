package com.myapp.adventure.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HighContrastThemeTest {

    @Test
    fun lightThemeUsesBlackOnWhiteCoreRoles() {
        val scheme = lightColorScheme().withHighContrast(isDark = false)

        assertEquals(Color.White, scheme.background)
        assertEquals(Color.Black, scheme.onBackground)
        assertEquals(Color.White, scheme.surface)
        assertEquals(Color.Black, scheme.onSurface)
        assertTrue(contrastRatio(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 7.0)
        assertTrue(contrastRatio(scheme.outline, scheme.background) >= 7.0)
        assertMonochrome(scheme)
    }

    @Test
    fun darkThemeUsesWhiteOnBlackCoreRoles() {
        val scheme = darkColorScheme().withHighContrast(isDark = true)

        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.White, scheme.onBackground)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(Color.White, scheme.onSurface)
        assertTrue(contrastRatio(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 7.0)
        assertTrue(contrastRatio(scheme.outline, scheme.background) >= 7.0)
        assertMonochrome(scheme)
    }

    @Test
    fun extendedStatusColorsBecomeMonochrome() {
        val colors = AdventureExtendedColors(
            statusSuccess = Color.Red,
            statusWarning = Color.Yellow,
            statusDanger = Color.Magenta,
            statusInfo = Color.Blue,
            statusNeutral = Color.Gray,
        ).withHighContrast(isDark = false)

        assertEquals(Color.Black, colors.statusSuccess)
        assertEquals(Color.Black, colors.statusWarning)
        assertEquals(Color.Black, colors.statusDanger)
        assertEquals(Color.Black, colors.statusInfo)
        assertEquals(Color.Black, colors.statusNeutral)
    }

    @Test
    fun lowContrastAccentTextIsReplaced() {
        val scheme = lightColorScheme(
            primary = Color(0xFF777777),
            onPrimary = Color(0xFF888888),
        ).withHighContrast(isDark = false)

        assertTrue(contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5)
    }

    @Test
    fun lowContrastWarningIsReplacedForBodyText() {
        val scheme = lightColorScheme(
            error = Color(0xFFEEEEEE),
        ).withHighContrast(isDark = false)

        assertTrue(contrastRatio(scheme.error, scheme.background) >= 4.5)
    }

    private fun assertMonochrome(scheme: androidx.compose.material3.ColorScheme) {
        val roles = listOf(
            "primary" to scheme.primary,
            "onPrimary" to scheme.onPrimary,
            "primaryContainer" to scheme.primaryContainer,
            "onPrimaryContainer" to scheme.onPrimaryContainer,
            "inversePrimary" to scheme.inversePrimary,
            "secondary" to scheme.secondary,
            "onSecondary" to scheme.onSecondary,
            "secondaryContainer" to scheme.secondaryContainer,
            "onSecondaryContainer" to scheme.onSecondaryContainer,
            "tertiary" to scheme.tertiary,
            "onTertiary" to scheme.onTertiary,
            "tertiaryContainer" to scheme.tertiaryContainer,
            "onTertiaryContainer" to scheme.onTertiaryContainer,
            "background" to scheme.background,
            "onBackground" to scheme.onBackground,
            "surface" to scheme.surface,
            "onSurface" to scheme.onSurface,
            "surfaceVariant" to scheme.surfaceVariant,
            "onSurfaceVariant" to scheme.onSurfaceVariant,
            "surfaceTint" to scheme.surfaceTint,
            "inverseSurface" to scheme.inverseSurface,
            "inverseOnSurface" to scheme.inverseOnSurface,
            "surfaceBright" to scheme.surfaceBright,
            "surfaceDim" to scheme.surfaceDim,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainerLowest" to scheme.surfaceContainerLowest,
            "error" to scheme.error,
            "onError" to scheme.onError,
            "errorContainer" to scheme.errorContainer,
            "onErrorContainer" to scheme.onErrorContainer,
            "outline" to scheme.outline,
            "outlineVariant" to scheme.outlineVariant,
            "scrim" to scheme.scrim,
        )
        for ((name, color) in roles) {
            assertTrue("$name is not black or white: $color", color == Color.Black || color == Color.White)
        }
    }
}
