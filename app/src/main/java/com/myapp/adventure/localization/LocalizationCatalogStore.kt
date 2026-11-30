package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.utils.QuestStorage

sealed interface CatalogWriteResult {
    data class Saved(val catalog: LocalizationCatalog) : CatalogWriteResult

    data object InvalidLocale : CatalogWriteResult

    data object StorageError : CatalogWriteResult
}

object LocalizationCatalogStore {

    fun load(
        context: Context,
        questFileUri: Uri,
        localeTag: String,
        sourceLocale: String,
    ): CatalogLoadResult {
        val locale = LocalizationLocale.canonicalize(localeTag)
            ?: return CatalogLoadResult.Invalid(CatalogError.INVALID_LOCALE)
        val json = QuestStorage.readCatalogJson(context, questFileUri, locale)
            ?: return CatalogLoadResult.Missing
        return LocalizationCatalogJson.decode(json, locale, sourceLocale)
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
