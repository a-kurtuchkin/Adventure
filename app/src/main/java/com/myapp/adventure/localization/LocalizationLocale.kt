package com.myapp.adventure.localization

import java.util.Locale

object LocalizationLocale {

    private val SAFE_TAG = Regex("[A-Za-z0-9-]+")
    private const val MAX_TAG_LENGTH = 255

    fun canonicalize(tag: String): String? {
        if (tag.isEmpty() || tag.length > MAX_TAG_LENGTH) return null
        if (!SAFE_TAG.matches(tag)) return null

        val locale = runCatching {
            Locale.Builder().setLanguageTag(tag).build()
        }.getOrNull() ?: return null
        if (locale.language.isBlank() || locale.language.equals("und", ignoreCase = true)) {
            return null
        }

        val canonical = locale.toLanguageTag()
        return canonical.takeIf { it.isNotBlank() && SAFE_TAG.matches(it) }
    }

    fun isValid(tag: String): Boolean = canonicalize(tag) != null

    fun displayName(
        tag: String,
        inLocale: Locale = Locale.getDefault(),
    ): String? {
        val canonical = canonicalize(tag) ?: return null
        val name = Locale.forLanguageTag(canonical).getDisplayName(inLocale)
        return name.takeIf { it.isNotBlank() && it != "und" } ?: canonical
    }
}
