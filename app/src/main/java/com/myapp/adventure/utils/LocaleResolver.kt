package com.myapp.adventure.utils

import java.util.Locale

/**
 * Pure locale selection policy: explicit app override first, then the
 * system locale list, then English. Unsupported locales never reach the
 * resource layer; Android uses the English default as the final fallback.
 */
object LocaleResolver {

    const val FALLBACK_TAG = "en"

    fun resolve(
        overrideTag: String?,
        systemTags: List<String>,
        supportedTags: List<String> = SupportedLanguage.tags,
    ): String {
        if (overrideTag != null) {
            match(overrideTag, supportedTags)?.let { return it }
        }
        return matchFirst(systemTags, supportedTags) ?: FALLBACK_TAG
    }

    private fun matchFirst(
        tags: List<String>,
        supportedTags: List<String>,
    ): String? {
        for (tag in tags) {
            match(tag, supportedTags)?.let { return it }
        }
        return null
    }

    private fun match(
        tag: String,
        supportedTags: List<String>,
    ): String? {
        if (tag.isBlank()) return null
        supportedTags.firstOrNull { it.equals(tag, ignoreCase = true) }?.let { return it }

        val language = Locale.forLanguageTag(tag).language
        if (language.isBlank()) return null
        return supportedTags.firstOrNull {
            Locale.forLanguageTag(it).language.equals(language, ignoreCase = true)
        }
    }
}
