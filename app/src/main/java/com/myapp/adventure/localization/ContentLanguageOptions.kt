package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.engine.i18n.ExtractedString
import com.myapp.adventure.engine.i18n.extractStrings
import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.utils.LocaleController

enum class ContentLanguageOptionKind {
    DEFAULT,
    SAME_AS_APP,
    ORIGINAL,
    CATALOG,
}

enum class ContentLanguageOptionStatus {
    SOURCE,
    AVAILABLE,
    INCOMPLETE,
    INVALID,
    UNSUPPORTED,
    MISSING,
}

data class ContentLanguageOption(
    val kind: ContentLanguageOptionKind,
    val selection: ContentLanguageSelection,
    val localeTag: String?,
    val current: Int,
    val total: Int,
    val status: ContentLanguageOptionStatus,
)

data class ContentLanguageOptions(
    val questId: String,
    val sourceLocale: String?,
    val appLocale: String,
    val total: Int,
    val selection: ContentLanguageSelection,
    val resolvedTag: String?,
    val sameAsAppAvailable: Boolean = true,
    val options: List<ContentLanguageOption>,
    val globalSelection: ContentLanguageSelection = ContentLanguageSelection.SameAsApp,
    val globalResolvedTag: String? = null,
)

object ContentLanguageOptionsLoader {

    fun load(
        context: Context,
        questFileUri: Uri,
        adventure: Adventure,
        appLocale: String = currentAppLocale(context),
    ): ContentLanguageOptions {
        val appTag = LocalizationLocale.canonicalize(appLocale) ?: appLocale
        val source = extractStrings(adventure)
        val total = source.size
        val resolved = resolveStoredContentLanguage(context, questFileUri, appTag)
        val sourceLocale = resolved.sourceLocale
        val catalogLocales = resolved.catalogLocales

        val catalogOptions = catalogLocales
            .filter { it != sourceLocale }
            .map { locale ->
                catalogOption(
                    context = context,
                    questFileUri = questFileUri,
                    locale = locale,
                    source = source,
                    sourceLocale = sourceLocale,
                    total = total,
                )
            }
        val sameAsAppAvailable = sourceLocale != null &&
            (appTag == sourceLocale || appTag in catalogLocales)
        val effectiveSelection = if (
            resolved.selection == ContentLanguageSelection.SameAsApp &&
            !sameAsAppAvailable
        ) {
            ContentLanguageSelection.Original
        } else {
            resolved.selection
        }
        val catalogByLocale = catalogOptions.associateBy { it.localeTag }
        val sameAsAppTag = resolveContentLanguage(
            selection = ContentLanguageSelection.SameAsApp,
            appLocale = appTag,
            sourceLocale = sourceLocale,
            catalogLocales = catalogLocales,
        ).resolvedTag
        val resolvedAppCatalog = sameAsAppTag?.let { catalogByLocale[it] }
        val sameAsAppStatus = when {
            sameAsAppTag == null || sameAsAppTag == sourceLocale ->
                ContentLanguageOptionStatus.SOURCE
            else -> resolvedAppCatalog?.status
                ?: ContentLanguageOptionStatus.MISSING
        }
        val sameAsApp = ContentLanguageOption(
            kind = ContentLanguageOptionKind.SAME_AS_APP,
            selection = ContentLanguageSelection.SameAsApp,
            localeTag = sameAsAppTag,
            current = resolvedAppCatalog?.current ?: 0,
            total = total,
            status = sameAsAppStatus,
        )
        val defaultTag = resolved.globalResolvedTag
        val defaultCatalog = defaultTag?.let { catalogByLocale[it] }
        val defaultStatus = when {
            defaultTag == null || defaultTag == sourceLocale ->
                ContentLanguageOptionStatus.SOURCE
            else -> defaultCatalog?.status ?: ContentLanguageOptionStatus.MISSING
        }
        val default = ContentLanguageOption(
            kind = ContentLanguageOptionKind.DEFAULT,
            selection = ContentLanguageSelection.Default,
            localeTag = defaultTag,
            current = defaultCatalog?.current ?: 0,
            total = total,
            status = defaultStatus,
        )
        val original = ContentLanguageOption(
            kind = ContentLanguageOptionKind.ORIGINAL,
            selection = ContentLanguageSelection.Original,
            localeTag = sourceLocale,
            current = 0,
            total = total,
            status = ContentLanguageOptionStatus.SOURCE,
        )

        return ContentLanguageOptions(
            questId = resolved.questId,
            sourceLocale = sourceLocale,
            appLocale = appTag,
            total = total,
            selection = effectiveSelection,
            resolvedTag = resolved.resolvedTag,
            sameAsAppAvailable = sameAsAppAvailable,
            options = listOf(default, sameAsApp, original) + catalogOptions,
            globalSelection = resolved.globalSelection,
            globalResolvedTag = resolved.globalResolvedTag,
        )
    }

    fun currentAppLocale(context: Context): String {
        val override = LocaleController.currentOverrideTag()
        return LocalizationLocale.canonicalize(override.orEmpty())
            ?: LocaleController.systemResolvedTag(context)
    }

    private fun catalogOption(
        context: Context,
        questFileUri: Uri,
        locale: String,
        source: List<ExtractedString>,
        sourceLocale: String?,
        total: Int,
    ): ContentLanguageOption {
        val sourceTag = sourceLocale ?: ""
        val loaded = LocalizationCatalogStore.load(context, questFileUri, locale, sourceTag)
        val (current, status) = when (loaded) {
            CatalogLoadResult.Missing ->
                0 to ContentLanguageOptionStatus.MISSING
            is CatalogLoadResult.Invalid ->
                0 to ContentLanguageOptionStatus.INVALID
            is CatalogLoadResult.UnsupportedVersion ->
                0 to ContentLanguageOptionStatus.UNSUPPORTED
            is CatalogLoadResult.Loaded -> {
                val resolution = resolveCatalog(source, loaded)
                resolution.currentCount to if (resolution.currentCount == total) {
                    ContentLanguageOptionStatus.AVAILABLE
                } else {
                    ContentLanguageOptionStatus.INCOMPLETE
                }
            }
        }
        return ContentLanguageOption(
            kind = ContentLanguageOptionKind.CATALOG,
            selection = ContentLanguageSelection.Locale(locale),
            localeTag = locale,
            current = current,
            total = total,
            status = status,
        )
    }
}
