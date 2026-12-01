package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.engine.i18n.extractStrings
import com.myapp.adventure.engine.ir.Adventure

data class LocalizedAdventureHeader(
    val title: String,
    val description: String,
    val languageTag: String?,
    val sourceLocale: String? = null,
    val catalogStatus: ContentLanguageOptionStatus = ContentLanguageOptionStatus.SOURCE,
    val translatedCount: Int = 0,
    val totalCount: Int = 0,
)

/**
 * Localizes a library card header and returns the compact catalog status
 * needed by the language badge. Untranslated quests skip full extraction.
 */
fun localizeAdventureHeader(
    context: Context,
    questFileUri: Uri,
    adventure: Adventure,
): LocalizedAdventureHeader {
    val resolved = resolveStoredContentLanguage(
        context = context,
        questFileUri = questFileUri,
        appLocale = ContentLanguageOptionsLoader.currentAppLocale(context),
    )
    val tag = resolved.resolvedTag
    val sourceLocale = resolved.sourceLocale
    val fallback = LocalizedAdventureHeader(
        title = adventure.title,
        description = adventure.description,
        languageTag = tag,
        sourceLocale = sourceLocale,
    )
    if (sourceLocale == null || tag == null || tag == sourceLocale) return fallback

    val source = extractStrings(adventure)
    if (source.isEmpty()) return fallback
    val loaded = LocalizationCatalogStore.load(context, questFileUri, tag, sourceLocale)
    val resolution = (loaded as? CatalogLoadResult.Loaded)
        ?.let { resolveCatalog(source, it) }
    val current = resolution?.currentCount ?: 0
    val status = when (loaded) {
        CatalogLoadResult.Missing -> ContentLanguageOptionStatus.MISSING
        is CatalogLoadResult.Invalid -> ContentLanguageOptionStatus.INVALID
        is CatalogLoadResult.UnsupportedVersion -> ContentLanguageOptionStatus.UNSUPPORTED
        is CatalogLoadResult.Loaded -> if (current == source.size) {
            ContentLanguageOptionStatus.AVAILABLE
        } else {
            ContentLanguageOptionStatus.INCOMPLETE
        }
    }
    if (resolution == null) {
        return fallback.copy(
            catalogStatus = status,
            translatedCount = current,
            totalCount = source.size,
        )
    }
    return LocalizedAdventureHeader(
        title = resolution.entryFor("adventure.title")?.readerText ?: adventure.title,
        description = resolution.entryFor("adventure.description")?.readerText
            ?: adventure.description,
        languageTag = tag,
        sourceLocale = sourceLocale,
        catalogStatus = status,
        translatedCount = current,
        totalCount = source.size,
    )
}
