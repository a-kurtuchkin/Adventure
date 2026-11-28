package com.myapp.adventure.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myapp.adventure.data.theme.QuestThemeConfig
import com.myapp.adventure.data.theme.ReaderColors
import com.myapp.adventure.data.theme.ReaderThemeMode
import com.myapp.adventure.data.theme.ReaderThemeResolver
import com.myapp.adventure.data.theme.ReaderTypography
import com.myapp.adventure.utils.AccessibilitySettingsManager
import com.myapp.adventure.utils.FontManager
import com.myapp.adventure.utils.FontScope
import com.myapp.adventure.utils.ThemeManager

/**
 * Applies the resolved reader theme to a reader/preview subtree only.
 *
 * - No author theme or OVERRIDE: the user's reader theme + reader font.
 * - AUTHOR: author colours/shapes and author typography.
 * - ADAPTIVE: author colours/shapes, user's reader font/size.
 */
@Suppress("DEPRECATION")
@Composable
fun ReaderThemeHost(
    questTheme: QuestThemeConfig?,
    mode: ReaderThemeMode,
    isDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val userTheme by ThemeManager.currentReaderThemeFlow.collectAsStateWithLifecycle()
    val fontSettings by FontManager.settings.collectAsStateWithLifecycle()
    val accessibility by AccessibilitySettingsManager.settings.collectAsStateWithLifecycle()

    val plan = ReaderThemeResolver.resolve(
        hasAuthorTheme = questTheme != null,
        mode = mode,
    )
    val authorTheme = questTheme?.takeIf { plan.useAuthorColors }
    val baseColorScheme = if (authorTheme != null) {
        authorTheme.toReaderColorScheme(isDark)
    } else {
        userTheme.toColorScheme(isDark)
    }
    val colorScheme = remember(baseColorScheme, isDark, accessibility.highContrast) {
        if (accessibility.highContrast) {
            baseColorScheme.withHighContrast(isDark)
        } else {
            baseColorScheme
        }
    }
    val shapes = if (authorTheme != null) {
        authorTheme.shapes.toShapes()
    } else {
        userTheme.shapes.toShapes()
    }

    val view = LocalView.current
    val activity = view.context as? Activity
    DisposableEffect(activity, colorScheme.background, isDark) {
        val window = activity?.window
        val previousNav = window?.navigationBarColor
        val previousStatus = window?.statusBarColor
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightNav = controller?.isAppearanceLightNavigationBars
        val previousLightStatus = controller?.isAppearanceLightStatusBars

        val barColor = colorScheme.background.toArgb()
        window?.navigationBarColor = barColor
        window?.statusBarColor = barColor
        controller?.isAppearanceLightNavigationBars = !isDark
        controller?.isAppearanceLightStatusBars = !isDark

        onDispose {
            if (window != null) {
                previousNav?.let { window.navigationBarColor = it }
                previousStatus?.let { window.statusBarColor = it }
            }
            if (controller != null) {
                previousLightNav?.let { controller.isAppearanceLightNavigationBars = it }
                previousLightStatus?.let { controller.isAppearanceLightStatusBars = it }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = shapes,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            if (authorTheme != null && plan.useAuthorTypography) {
                AuthorReaderFont(
                    typography = authorTheme.typography,
                    userSizePx = fontSettings.reader.sizePx,
                ) {
                    content()
                }
            } else {
                FontScopeProvider(FontScope.READER) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun AuthorReaderFont(
    typography: ReaderTypography,
    userSizePx: Int,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val family = remember(typography.fontFamilyId) {
        resolveAuthorFont(context, typography.fontFamilyId)
    }
    val baseDensity = LocalAdventureBaseDensity.current ?: LocalDensity.current
    val userScale = userSizePx / FontManager.DEFAULT_FONT_SIZE_PX.toFloat()
    // Accessibility: a larger user size is a floor, never a ceiling.
    val scale = maxOf(typography.baseScale, userScale)
    val density = remember(baseDensity, scale) {
        Density(baseDensity.density, baseDensity.fontScale * scale)
    }
    val baseTypography = MaterialTheme.typography
    val scopedTypography = remember(baseTypography, family) {
        baseTypography.withFontFamily(family)
    }

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalTextStyle provides scopedTypography.bodyMedium,
    ) {
        MaterialTheme(typography = scopedTypography, content = content)
    }
}

private fun resolveAuthorFont(context: android.content.Context, id: String): FontFamily =
    when (id.lowercase()) {
        "system", "default" -> FontFamily.Default
        "serif" -> FontFamily.Serif
        "sans", "sansserif", "sans-serif" -> FontFamily.SansSerif
        "monospace", "mono" -> FontFamily.Monospace
        "cursive" -> FontFamily.Cursive
        else -> FontManager.getFontFamily(context, id)
    }

private fun QuestThemeConfig.toReaderColorScheme(isDark: Boolean): ColorScheme {
    val c: ReaderColors = if (isDark) dark else light
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.accent.toComposeColor(),
        onPrimary = c.background.toComposeColor(),
        primaryContainer = c.choiceBackground.toComposeColor(),
        onPrimaryContainer = c.choiceText.toComposeColor(),
        inversePrimary = c.muted.toComposeColor(),

        secondary = c.accent.toComposeColor(),
        onSecondary = c.background.toComposeColor(),
        secondaryContainer = c.hudBackground.toComposeColor(),
        onSecondaryContainer = c.hudText.toComposeColor(),

        tertiary = c.muted.toComposeColor(),
        onTertiary = c.background.toComposeColor(),
        tertiaryContainer = c.choiceBackground.toComposeColor(),
        onTertiaryContainer = c.choiceText.toComposeColor(),

        background = c.background.toComposeColor(),
        onBackground = c.text.toComposeColor(),
        surface = c.background.toComposeColor(),
        onSurface = c.text.toComposeColor(),
        surfaceVariant = c.hudBackground.toComposeColor(),
        onSurfaceVariant = c.hudText.toComposeColor(),
        inverseSurface = c.text.toComposeColor(),
        inverseOnSurface = c.background.toComposeColor(),

        error = c.warning.toComposeColor(),
        onError = c.background.toComposeColor(),
        errorContainer = c.choiceBackground.toComposeColor(),
        onErrorContainer = c.choiceText.toComposeColor(),

        outline = c.choiceBorder.toComposeColor(),
        outlineVariant = c.divider.toComposeColor(),
        scrim = c.background.toComposeColor(),
    )
}
