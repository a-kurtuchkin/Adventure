package com.myapp.adventure.utils

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Single source of truth for the app language override.
 *
 * `null` / an empty locale list means "system". AppCompat stores the
 * selection on API 26–32 through `autoStoreLocales` and delegates to the
 * framework on API 33+.
 */
object LocaleController {

    fun currentOverrideTag(): String? =
        AppCompatDelegate.getApplicationLocales()
            .takeUnless { it.isEmpty }
            ?.toLanguageTags()
            ?.takeIf { it.isNotBlank() }

    fun isSystem(): Boolean = currentOverrideTag() == null

    fun systemResolvedTag(context: Context): String = LocaleResolver.resolve(
        overrideTag = null,
        systemTags = systemTags(context),
    )

    fun setLanguage(tag: String) {
        val supported = SupportedLanguage.requireTag(tag)
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(supported),
        )
    }

    fun setSystem() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    }

    private fun systemTags(context: Context): List<String> {
        val locales = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.systemLocales
        } else {
            null
        } ?: LocaleList.getDefault()
        return (0 until locales.size()).map { locales[it].toLanguageTag() }
    }
}
