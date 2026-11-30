package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.engine.i18n.StringId
import com.myapp.adventure.engine.i18n.extractStrings
import com.myapp.adventure.engine.ir.Adventure

data class LocalizedReaderAdventure(
    val adventure: Adventure,
    val languageTag: String?,
    val catalogState: CatalogState?,
)

fun localizeReaderAdventure(
    context: Context,
    questFileUri: Uri,
    adventure: Adventure,
    appLocale: String = ContentLanguageOptionsLoader.currentAppLocale(context),
): LocalizedReaderAdventure {
    val resolved = resolveStoredContentLanguage(context, questFileUri, appLocale)
    val sourceLocale = resolved.sourceLocale
    val targetLocale = resolved.resolvedTag
    if (sourceLocale == null || targetLocale == null || targetLocale == sourceLocale) {
        return LocalizedReaderAdventure(adventure, targetLocale, null)
    }

    val result = LocalizationCatalogStore.load(
        context,
        questFileUri,
        targetLocale,
        sourceLocale,
    )
    val loaded = result as? CatalogLoadResult.Loaded
        ?: return LocalizedReaderAdventure(
            adventure = adventure,
            languageTag = targetLocale,
            catalogState = result.state(),
        )
    val resolution = resolveCatalog(extractStrings(adventure), loaded)
    val translations = resolution.entries
        .filter {
            it.status == CatalogEntryStatus.CURRENT ||
                it.status == CatalogEntryStatus.STALE ||
                it.status == CatalogEntryStatus.UNVERIFIED
        }
        .mapNotNull { entry ->
            entry.readerText?.let { text -> entry.key to text }
        }
        .toMap()

    return LocalizedReaderAdventure(
        adventure = adventure.withTranslations(translations),
        languageTag = targetLocale,
        catalogState = CatalogState.AVAILABLE,
    )
}

private fun CatalogLoadResult.state(): CatalogState = when (this) {
    CatalogLoadResult.Missing -> CatalogState.MISSING
    is CatalogLoadResult.Invalid -> CatalogState.INVALID
    is CatalogLoadResult.UnsupportedVersion -> CatalogState.UNSUPPORTED_VERSION
    is CatalogLoadResult.Loaded -> CatalogState.AVAILABLE
}

private fun Adventure.withTranslations(translations: Map<String, String>): Adventure {
    return copy(
        title = translations[StringId.adventureTitle().value] ?: title,
        description = translations[StringId.adventureDescription().value] ?: description,
        chapters = chapters.map { chapter ->
            chapter.copy(
                title = translations[StringId.chapterTitle(chapter.id).value] ?: chapter.title,
                scenes = chapter.scenes.map { scene ->
                    scene.copy(
                        text = translations[StringId.sceneText(scene.id.value).value] ?: scene.text,
                        choices = scene.choices.map { choice ->
                            choice.copy(
                                text = translations[
                                    StringId.choiceText(
                                        scene.id.value,
                                        choice.id.value,
                                    ).value
                                ] ?: choice.text,
                            )
                        },
                    )
                },
            )
        },
        deathScene = deathScene?.let { death ->
            death.copy(
                text = translations[StringId.deathText(death.id.value).value]
                    ?: death.text,
            )
        },
        tags = tags.map { tag ->
            tag.copy(
                displayName = translations[StringId.tagDisplayName(tag.name).value]
                    ?: tag.displayName,
            )
        },
    )
}
