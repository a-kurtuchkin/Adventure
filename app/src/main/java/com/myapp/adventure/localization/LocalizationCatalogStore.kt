package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.utils.QuestStorage

sealed interface CatalogWriteResult {
    data class Saved(val catalog: LocalizationCatalog) : CatalogWriteResult

    data object InvalidLocale : CatalogWriteResult

    data object StorageError : CatalogWriteResult
}

data class CatalogSnapshot(
    val catalog: LocalizationCatalog,
    val contentHash: String,
)

sealed interface CatalogSnapshotResult {
    data class Loaded(val snapshot: CatalogSnapshot) : CatalogSnapshotResult

    data object Missing : CatalogSnapshotResult

    data class Invalid(val error: CatalogError) : CatalogSnapshotResult

    data class UnsupportedVersion(val version: Int) : CatalogSnapshotResult
}

sealed interface CatalogSaveResult {
    data class Saved(val snapshot: CatalogSnapshot) : CatalogSaveResult

    data object Conflict : CatalogSaveResult

    data object InvalidLocale : CatalogSaveResult

    data object StorageError : CatalogSaveResult
}

object LocalizationCatalogStore {

    fun load(
        context: Context,
        questFileUri: Uri,
        localeTag: String,
        sourceLocale: String,
    ): CatalogLoadResult {
        return when (
            val snapshot = loadSnapshot(context, questFileUri, localeTag, sourceLocale)
        ) {
            is CatalogSnapshotResult.Loaded -> CatalogLoadResult.Loaded(snapshot.snapshot.catalog)
            CatalogSnapshotResult.Missing -> CatalogLoadResult.Missing
            is CatalogSnapshotResult.Invalid -> CatalogLoadResult.Invalid(snapshot.error)
            is CatalogSnapshotResult.UnsupportedVersion ->
                CatalogLoadResult.UnsupportedVersion(snapshot.version)
        }
    }

    fun loadSnapshot(
        context: Context,
        questFileUri: Uri,
        localeTag: String,
        sourceLocale: String,
    ): CatalogSnapshotResult {
        val locale = LocalizationLocale.canonicalize(localeTag)
            ?: return CatalogSnapshotResult.Invalid(CatalogError.INVALID_LOCALE)
        val json = QuestStorage.readCatalogJson(context, questFileUri, locale)
            ?: return CatalogSnapshotResult.Missing
        return when (val decoded = LocalizationCatalogJson.decode(json, locale, sourceLocale)) {
            is CatalogLoadResult.Loaded -> CatalogSnapshotResult.Loaded(
                CatalogSnapshot(
                    catalog = decoded.catalog,
                    contentHash = LocalizationHash.contentHash(json),
                ),
            )
            is CatalogLoadResult.Invalid -> CatalogSnapshotResult.Invalid(decoded.error)
            is CatalogLoadResult.UnsupportedVersion ->
                CatalogSnapshotResult.UnsupportedVersion(decoded.version)
            CatalogLoadResult.Missing -> CatalogSnapshotResult.Missing
        }
    }

    fun saveIfUnchanged(
        context: Context,
        questFileUri: Uri,
        catalog: LocalizationCatalog,
        expectedContentHash: String?,
    ): CatalogSaveResult {
        val locale = LocalizationLocale.canonicalize(catalog.locale)
            ?: return CatalogSaveResult.InvalidLocale
        val existing = QuestStorage.readCatalogJson(context, questFileUri, locale)
        when {
            existing == null && expectedContentHash != null -> return CatalogSaveResult.Conflict
            existing != null && expectedContentHash == null -> return CatalogSaveResult.Conflict
            existing != null &&
                LocalizationHash.contentHash(existing) != expectedContentHash ->
                return CatalogSaveResult.Conflict
        }
        val canonicalCatalog = catalog.copy(locale = locale)
        val json = LocalizationCatalogJson.encode(canonicalCatalog)
        return if (QuestStorage.writeCatalogJson(context, questFileUri, locale, json)) {
            CatalogSaveResult.Saved(
                CatalogSnapshot(
                    catalog = canonicalCatalog,
                    contentHash = LocalizationHash.contentHash(json),
                ),
            )
        } else {
            CatalogSaveResult.StorageError
        }
    }

    fun save(
        context: Context,
        questFileUri: Uri,
        catalog: LocalizationCatalog,
    ): CatalogWriteResult {
        val locale = LocalizationLocale.canonicalize(catalog.locale)
            ?: return CatalogWriteResult.InvalidLocale
        val canonicalCatalog = catalog.copy(locale = locale)
        return if (
            QuestStorage.writeCatalogJson(
                context,
                questFileUri,
                locale,
                LocalizationCatalogJson.encode(canonicalCatalog),
            )
        ) {
            CatalogWriteResult.Saved(canonicalCatalog)
        } else {
            CatalogWriteResult.StorageError
        }
    }

    fun saveForce(
        context: Context,
        questFileUri: Uri,
        catalog: LocalizationCatalog,
    ): CatalogSaveResult {
        val locale = LocalizationLocale.canonicalize(catalog.locale)
            ?: return CatalogSaveResult.InvalidLocale
        val canonicalCatalog = catalog.copy(locale = locale)
        val json = LocalizationCatalogJson.encode(canonicalCatalog)
        return if (QuestStorage.writeCatalogJson(context, questFileUri, locale, json)) {
            CatalogSaveResult.Saved(
                CatalogSnapshot(
                    catalog = canonicalCatalog,
                    contentHash = LocalizationHash.contentHash(json),
                ),
            )
        } else {
            CatalogSaveResult.StorageError
        }
    }

    fun delete(
        context: Context,
        questFileUri: Uri,
        localeTag: String,
    ): Boolean {
        val locale = LocalizationLocale.canonicalize(localeTag) ?: return false
        return QuestStorage.deleteCatalog(context, questFileUri, locale)
    }

    fun listLocales(context: Context, questFileUri: Uri): List<String> =
        QuestStorage.listCatalogLocales(context, questFileUri)
            .mapNotNull(LocalizationLocale::canonicalize)
            .distinct()
            .sorted()
}
