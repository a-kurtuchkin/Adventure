package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.engine.i18n.StringId
import com.myapp.adventure.engine.i18n.extractStrings
import com.myapp.adventure.engine.ir.Adventure

enum class TranslationUnitKind {
    ADVENTURE,
    CHAPTER,
    SCENE,
    CHOICE,
    DEATH,
    TAG,
    ORPHAN,
}

data class TranslationUnitContext(
    val kind: TranslationUnitKind,
    val chapterId: String? = null,
    val chapterTitle: String? = null,
    val sceneId: String? = null,
    val choiceId: String? = null,
    val tagName: String? = null,
    val deathSceneId: String? = null,
)

data class TranslationUnit(
    val id: String,
    val sourceText: String?,
    val translationText: String?,
    val status: CatalogEntryStatus,
    val context: TranslationUnitContext,
) {
    val isSourceIdentical: Boolean
        get() = sourceText != null && translationText == sourceText
}

data class TranslationProgress(
    val total: Int,
    val current: Int,
    val missing: Int,
    val stale: Int,
    val empty: Int,
    val unverified: Int,
    val orphan: Int,
) {
    val percent: Int
        get() = if (total == 0) 0 else current * 100 / total
}

data class TranslationSession(
    val sourceLocale: String,
    val targetLocale: String,
    val units: List<TranslationUnit>,
    val progress: TranslationProgress,
    val catalogState: CatalogState,
)

sealed interface TranslationSessionResult {
    data class Ready(val session: TranslationSession) : TranslationSessionResult

    data object SourceRequired : TranslationSessionResult

    data class InvalidSourceMetadata(
        val error: LocalizationMetadataError,
    ) : TranslationSessionResult

    data class UnsupportedSourceMetadata(val version: Int) : TranslationSessionResult

    data class InvalidTarget(val value: String) : TranslationSessionResult

    data object TargetEqualsSource : TranslationSessionResult

    data class InvalidCatalog(val error: CatalogError) : TranslationSessionResult

    data class UnsupportedCatalog(val version: Int) : TranslationSessionResult
}

object TranslationSessionLoader {

    fun load(
        context: Context,
        questFileUri: Uri,
        targetLocale: String,
        adventure: Adventure,
    ): TranslationSessionResult {
        val target = LocalizationLocale.canonicalize(targetLocale)
            ?: return TranslationSessionResult.InvalidTarget(targetLocale)
        val metadataResult = LocalizationMetadataStore.load(context, questFileUri)
        val metadata = when (metadataResult) {
            LocalizationMetadataResult.Missing ->
                return TranslationSessionResult.SourceRequired
            is LocalizationMetadataResult.Invalid ->
                return TranslationSessionResult.InvalidSourceMetadata(metadataResult.error)
            is LocalizationMetadataResult.UnsupportedVersion ->
                return TranslationSessionResult.UnsupportedSourceMetadata(metadataResult.version)
            is LocalizationMetadataResult.Loaded -> metadataResult.metadata
        }
        if (target == metadata.sourceLocale) {
            return TranslationSessionResult.TargetEqualsSource
        }

        val source = extractStrings(adventure)
        val catalogResult = LocalizationCatalogStore.load(
            context,
            questFileUri,
            target,
            metadata.sourceLocale,
        )
        val catalogState: CatalogState
        val resolution: CatalogResolution
        when (catalogResult) {
            is CatalogLoadResult.Invalid ->
                return TranslationSessionResult.InvalidCatalog(catalogResult.error)
            is CatalogLoadResult.UnsupportedVersion ->
                return TranslationSessionResult.UnsupportedCatalog(catalogResult.version)
            CatalogLoadResult.Missing -> {
                catalogState = CatalogState.MISSING
                resolution = resolveCatalog(source, CatalogLoadResult.Missing)
            }
            is CatalogLoadResult.Loaded -> {
                catalogState = CatalogState.AVAILABLE
                resolution = resolveCatalog(source, catalogResult)
            }
        }

        val contexts = buildContexts(adventure)
        val units = resolution.entries.map { entry ->
            val orphan = entry.status == CatalogEntryStatus.ORPHAN
            TranslationUnit(
                id = entry.key,
                sourceText = entry.sourceText,
                translationText = entry.translationText,
                status = entry.status,
                context = if (orphan) {
                    TranslationUnitContext(TranslationUnitKind.ORPHAN)
                } else {
                    contexts[entry.key] ?: TranslationUnitContext(TranslationUnitKind.ORPHAN)
                },
            )
        }
        val sourceUnits = units.filter { it.status != CatalogEntryStatus.ORPHAN }
        val progress = TranslationProgress(
            total = sourceUnits.size,
            current = sourceUnits.count { it.status == CatalogEntryStatus.CURRENT },
            missing = sourceUnits.count { it.status == CatalogEntryStatus.MISSING },
            stale = sourceUnits.count { it.status == CatalogEntryStatus.STALE },
            empty = sourceUnits.count { it.status == CatalogEntryStatus.EMPTY },
            unverified = sourceUnits.count { it.status == CatalogEntryStatus.UNVERIFIED },
            orphan = units.count { it.status == CatalogEntryStatus.ORPHAN },
        )
        return TranslationSessionResult.Ready(
            TranslationSession(
                sourceLocale = metadata.sourceLocale,
                targetLocale = target,
                units = units,
                progress = progress,
                catalogState = catalogState,
            ),
        )
    }

    private fun buildContexts(adventure: Adventure): Map<String, TranslationUnitContext> {
        val contexts = linkedMapOf<String, TranslationUnitContext>()
        contexts[StringId.adventureTitle().value] =
            TranslationUnitContext(TranslationUnitKind.ADVENTURE)
        contexts[StringId.adventureDescription().value] =
            TranslationUnitContext(TranslationUnitKind.ADVENTURE)
        for (chapter in adventure.chapters) {
            contexts[StringId.chapterTitle(chapter.id).value] =
                TranslationUnitContext(
                    kind = TranslationUnitKind.CHAPTER,
                    chapterId = chapter.id,
                    chapterTitle = chapter.title,
                )
            for (scene in chapter.scenes) {
                contexts[StringId.sceneText(scene.id.value).value] =
                    TranslationUnitContext(
                        kind = TranslationUnitKind.SCENE,
                        chapterId = chapter.id,
                        chapterTitle = chapter.title,
                        sceneId = scene.id.value,
                    )
                for (choice in scene.choices) {
                    contexts[StringId.choiceText(scene.id.value, choice.id.value).value] =
                        TranslationUnitContext(
                            kind = TranslationUnitKind.CHOICE,
                            chapterId = chapter.id,
                            chapterTitle = chapter.title,
                            sceneId = scene.id.value,
                            choiceId = choice.id.value,
                        )
                }
            }
        }
        adventure.deathScene?.let { death ->
            contexts[StringId.deathText(death.id.value).value] =
                TranslationUnitContext(
                    kind = TranslationUnitKind.DEATH,
                    deathSceneId = death.id.value,
                )
        }
        for (tag in adventure.tags) {
            contexts[StringId.tagDisplayName(tag.name).value] =
                TranslationUnitContext(
                    kind = TranslationUnitKind.TAG,
                    tagName = tag.name,
                )
        }
        return contexts
    }
}
