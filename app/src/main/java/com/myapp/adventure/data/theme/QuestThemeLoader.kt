package com.myapp.adventure.data.theme

import android.content.Context
import android.net.Uri
import com.myapp.adventure.utils.Logger
import com.myapp.adventure.utils.QuestStorage
import java.util.Locale
import kotlinx.serialization.json.Json

data class QuestThemeParseResult(
    val theme: QuestThemeConfig?,
    val error: String? = null,
    val warnings: List<String> = emptyList(),
)

/**
 * U14.2: load and structurally validate `theme.json`.
 *
 * Structural problems reject the author theme (fallback to the user's
 * reader theme). Contrast is reported as a warning here; U14.3 decides the
 * final token fallback so the reader can stay readable without throwing
 * away an otherwise valid palette.
 */
object QuestThemeLoader {

    const val CURRENT_SCHEMA_VERSION = 1

    private val idPattern = Regex("^[a-z0-9_]+$")
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun load(context: Context, questFileUri: Uri): QuestThemeConfig? {
        val themeUri = QuestStorage.themeFileForQuest(context, questFileUri)
            ?: return null
        return loadFromUri(context, themeUri)
    }

    fun loadFromUri(context: Context, themeUri: Uri): QuestThemeConfig? {
        val text = QuestStorage.readQuestJson(context, themeUri) ?: run {
            Logger.log(context, "Theme read failed: $themeUri")
            return null
        }
        val result = parse(text)
        if (result.theme == null) {
            Logger.log(context, "Theme ignored ${themeUri.lastPathSegment}: ${result.error}")
        }
        result.warnings.forEach {
            Logger.log(context, "Theme warning ${themeUri.lastPathSegment}: $it")
        }
        return result.theme
    }

    internal fun parse(text: String): QuestThemeParseResult {
        val parsed = try {
            json.decodeFromString<QuestThemeConfig>(text)
        } catch (e: Exception) {
            return QuestThemeParseResult(
                theme = null,
                error = "invalid JSON: ${e.message}",
            )
        }

        if (parsed.schemaVersion != CURRENT_SCHEMA_VERSION) {
            return QuestThemeParseResult(
                theme = null,
                error = "unsupported schema_version ${parsed.schemaVersion}",
            )
        }
        if (!idPattern.matches(parsed.id)) {
            return QuestThemeParseResult(
                theme = null,
                error = "invalid id '${parsed.id}'",
            )
        }
        if (parsed.displayName.isBlank()) {
            return QuestThemeParseResult(
                theme = null,
                error = "display_name is blank",
            )
        }

        val warnings = mutableListOf<String>()
        val assetPath = parsed.assets.backgroundImage
        val safeAssets = if (assetPath != null && !isSafeAssetPath(assetPath)) {
            warnings += "unsafe background_image path '$assetPath'"
            parsed.assets.copy(backgroundImage = null)
        } else {
            parsed.assets
        }

        val safe = parsed.copy(assets = safeAssets)
        warnings += contrastWarnings("light", safe.light)
        warnings += contrastWarnings("dark", safe.dark)
        return QuestThemeParseResult(theme = safe, warnings = warnings)
    }

    private fun isSafeAssetPath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("/") || path.contains("://")) return false
        if (path.startsWith("\\") || path.contains("\\")) return false
        return path.split('/').none { it == ".." || it.isBlank() }
    }

    private fun contrastWarnings(label: String, c: ReaderColors): List<String> {
        val result = mutableListOf<String>()
        result += checkContrast(label, "text", c.text, c.background)
        result += checkContrast(label, "choice_text", c.choiceText, c.choiceBackground)
        result += checkContrast(label, "hud_text", c.hudText, c.hudBackground)
        return result
    }

    private fun checkContrast(
        label: String,
        token: String,
        foreground: Long,
        background: Long,
    ): List<String> {
        val ratio = contrastRatio(foreground, background)
        return if (ratio < 4.5) {
            listOf("$label.$token contrast ${String.format(Locale.US, "%.2f", ratio)} < 4.5")
        } else {
            emptyList()
        }
    }

    private fun contrastRatio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun luminance(color: Long): Double {
        fun channel(value: Int): Double {
            val v = value / 255.0
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        val r = channel(((color shr 16) and 0xFF).toInt())
        val g = channel(((color shr 8) and 0xFF).toInt())
        val b = channel((color and 0xFF).toInt())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}
