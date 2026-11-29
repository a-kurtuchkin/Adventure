package com.myapp.adventure.utils

import androidx.annotation.StringRes
import com.myapp.adventure.R

/**
 * Languages shipped in the APK. Add a language here, add matching
 * `values-<tag>` resources and mirror it in `res/xml/locales_config.xml`.
 */
enum class SupportedLanguage(
    val tag: String,
    @StringRes val labelRes: Int,
) {
    ENGLISH("en", R.string.language_english),
    RUSSIAN("ru", R.string.language_russian),
    ;

    companion object {
        val tags: List<String> = entries.map { it.tag }

        fun find(tag: String?): SupportedLanguage? =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }

        fun requireTag(tag: String): String =
            find(tag)?.tag ?: error("Unsupported application language: $tag")
    }
}
