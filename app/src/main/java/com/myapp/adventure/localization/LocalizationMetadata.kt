package com.myapp.adventure.localization

import java.util.Locale

data class LocalizationMetadata(
    val version: Int = CURRENT_VERSION,
    val sourceLocale: String,
    val idsFrozen: Boolean = false,
) {
    fun withSourceLocale(tag: String): LocalizationMetadata? =
        LocalizationLocale.canonicalize(tag)?.let { copy(sourceLocale = it) }

    fun withIdsFrozen(value: Boolean): LocalizationMetadata = copy(idsFrozen = value)

    fun sourceLabel(inLocale: Locale = Locale.getDefault()): String =
        LocalizationLocale.displayName(sourceLocale, inLocale) ?: sourceLocale

    companion object {
        const val CURRENT_VERSION: Int = 1

        fun create(
            sourceLocale: String,
            idsFrozen: Boolean = false,
        ): LocalizationMetadata? =
            LocalizationLocale.canonicalize(sourceLocale)?.let { canonical ->
                LocalizationMetadata(
                    version = CURRENT_VERSION,
                    sourceLocale = canonical,
                    idsFrozen = idsFrozen,
                )
            }
    }
}

enum class LocalizationMetadataError {
    MALFORMED_JSON,
    MISSING_VERSION,
    INVALID_VERSION,
    MISSING_SOURCE,
    INVALID_SOURCE,
    INVALID_IDS_FROZEN,
}

sealed interface LocalizationMetadataResult {
    data class Loaded(val metadata: LocalizationMetadata) : LocalizationMetadataResult

    data object Missing : LocalizationMetadataResult

    data class Invalid(val error: LocalizationMetadataError) : LocalizationMetadataResult

    data class UnsupportedVersion(val version: Int) : LocalizationMetadataResult
}
