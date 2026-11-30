package com.myapp.adventure.localization

data class CatalogEntry(
    val text: String,
    val sourceHash: String? = null,
)

data class LocalizationCatalog(
    val version: Int = CURRENT_VERSION,
    val locale: String,
    val entries: Map<String, CatalogEntry> = emptyMap(),
) {
    companion object {
        const val CURRENT_VERSION: Int = 1
    }
}

enum class CatalogError {
    MALFORMED_JSON,
    MISSING_VERSION,
    INVALID_VERSION,
    MISSING_LOCALE,
    INVALID_LOCALE,
    LOCALE_MISMATCH,
    SOURCE_LOCALE,
    MISSING_ENTRIES,
    INVALID_ENTRIES,
    INVALID_KEY,
    DUPLICATE_KEY,
    INVALID_ENTRY,
    MISSING_TEXT,
    INVALID_TEXT,
    INVALID_HASH,
}

sealed interface CatalogLoadResult {
    data class Loaded(val catalog: LocalizationCatalog) : CatalogLoadResult

    data object Missing : CatalogLoadResult

    data class Invalid(val error: CatalogError) : CatalogLoadResult

    data class UnsupportedVersion(val version: Int) : CatalogLoadResult
}
