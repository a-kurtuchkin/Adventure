package com.myapp.adventure.localization

import com.myapp.adventure.engine.i18n.ExtractedString

enum class CatalogEntryStatus {
    MISSING,
    CURRENT,
    STALE,
    UNVERIFIED,
    EMPTY,
    ORPHAN,
    INVALID,
}

enum class CatalogState {
    MISSING,
    INVALID,
    UNSUPPORTED_VERSION,
    AVAILABLE,
}

data class ResolvedCatalogEntry(
    val key: String,
    val sourceText: String?,
    val translationText: String?,
    val status: CatalogEntryStatus,
) {
    val readerText: String?
        get() = when (status) {
            CatalogEntryStatus.CURRENT,
            CatalogEntryStatus.STALE,
            CatalogEntryStatus.UNVERIFIED -> translationText ?: sourceText
            CatalogEntryStatus.MISSING,
            CatalogEntryStatus.EMPTY,
            CatalogEntryStatus.INVALID -> sourceText
            CatalogEntryStatus.ORPHAN -> null
        }
}

data class CatalogResolution(
    val state: CatalogState,
    val entries: List<ResolvedCatalogEntry>,
) {
    val currentCount: Int
        get() = entries.count { it.status == CatalogEntryStatus.CURRENT }

    fun entryFor(key: String): ResolvedCatalogEntry? =
        entries.firstOrNull { it.key == key }
}

fun resolveCatalog(
    source: List<ExtractedString>,
    result: CatalogLoadResult,
): CatalogResolution {
    return when (result) {
        CatalogLoadResult.Missing -> CatalogResolution(
            state = CatalogState.MISSING,
            entries = source.map {
                ResolvedCatalogEntry(
                    key = it.id.value,
                    sourceText = it.text,
                    translationText = null,
                    status = CatalogEntryStatus.MISSING,
                )
            },
        )
        is CatalogLoadResult.Invalid -> CatalogResolution(
            state = CatalogState.INVALID,
            entries = source.map {
                ResolvedCatalogEntry(
                    key = it.id.value,
                    sourceText = it.text,
                    translationText = null,
                    status = CatalogEntryStatus.INVALID,
                )
            },
        )
        is CatalogLoadResult.UnsupportedVersion -> CatalogResolution(
            state = CatalogState.UNSUPPORTED_VERSION,
            entries = source.map {
                ResolvedCatalogEntry(
                    key = it.id.value,
                    sourceText = it.text,
                    translationText = null,
                    status = CatalogEntryStatus.INVALID,
                )
            },
        )
        is CatalogLoadResult.Loaded -> {
            val catalog = result.catalog
            val sourceKeys = source.mapTo(mutableSetOf()) { it.id.value }
            val sourceEntries = source.map { extracted ->
                val key = extracted.id.value
                val entry = catalog.entries[key]
                val status = when {
                    entry == null -> CatalogEntryStatus.MISSING
                    entry.text.isBlank() -> CatalogEntryStatus.EMPTY
                    entry.sourceHash == null -> CatalogEntryStatus.UNVERIFIED
                    entry.sourceHash != LocalizationHash.sourceHash(extracted.text) ->
                        CatalogEntryStatus.STALE
                    else -> CatalogEntryStatus.CURRENT
                }
                ResolvedCatalogEntry(
                    key = key,
                    sourceText = extracted.text,
                    translationText = entry?.text,
                    status = status,
                )
            }
            val orphans = catalog.entries
                .filterKeys { it !in sourceKeys }
                .toSortedMap()
                .map { (key, entry) ->
                    ResolvedCatalogEntry(
                        key = key,
                        sourceText = null,
                        translationText = entry.text,
                        status = CatalogEntryStatus.ORPHAN,
                    )
                }
            CatalogResolution(
                state = CatalogState.AVAILABLE,
                entries = sourceEntries + orphans,
            )
        }
    }
}
