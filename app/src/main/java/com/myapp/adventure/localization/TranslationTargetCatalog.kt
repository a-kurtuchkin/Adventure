package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.engine.ir.Adventure

sealed interface TargetCatalogListResult {
    data class Ready(
        val sourceLocale: String,
        val targets: List<String>,
    ) : TargetCatalogListResult

    data object SourceRequired : TargetCatalogListResult
    data class InvalidSourceMetadata(val error: LocalizationMetadataError) :
        TargetCatalogListResult
    data class UnsupportedSourceMetadata(val version: Int) : TargetCatalogListResult
}

sealed interface TargetCatalogCreateResult {
    data class Created(val targetLocale: String) : TargetCatalogCreateResult
    data object AlreadyExists : TargetCatalogCreateResult
    data class InvalidTarget(val value: String) : TargetCatalogCreateResult
    data object TargetEqualsSource : TargetCatalogCreateResult
    data object FreezeRequired : TargetCatalogCreateResult
    data object SourceRequired : TargetCatalogCreateResult
    data class InvalidSourceMetadata(val error: LocalizationMetadataError) :
        TargetCatalogCreateResult
    data class UnsupportedSourceMetadata(val version: Int) : TargetCatalogCreateResult
    data object StorageError : TargetCatalogCreateResult
}

sealed interface TargetCatalogDeleteResult {
    data class Deleted(val targetLocale: String) : TargetCatalogDeleteResult
    data object Missing : TargetCatalogDeleteResult
    data class InvalidTarget(val value: String) : TargetCatalogDeleteResult
    data object TargetEqualsSource : TargetCatalogDeleteResult
    data object SourceRequired : TargetCatalogDeleteResult
    data class InvalidSourceMetadata(val error: LocalizationMetadataError) :
        TargetCatalogDeleteResult
    data class UnsupportedSourceMetadata(val version: Int) : TargetCatalogDeleteResult
}

object TranslationTargetCatalogManager {

    fun list(
        context: Context,
        questFileUri: Uri,
    ): TargetCatalogListResult {
        return when (val loaded = loadMetadata(context, questFileUri)) {
            is MetadataLoad.Missing -> TargetCatalogListResult.SourceRequired
            is MetadataLoad.Invalid ->
                TargetCatalogListResult.InvalidSourceMetadata(loaded.error)
            is MetadataLoad.Unsupported ->
                TargetCatalogListResult.UnsupportedSourceMetadata(loaded.version)
            is MetadataLoad.Loaded -> {
                val source = loaded.metadata.sourceLocale
                TargetCatalogListResult.Ready(
                    sourceLocale = source,
                    targets = LocalizationCatalogStore.listLocales(context, questFileUri)
                        .filter { it != source },
                )
            }
        }
    }

    fun create(
        context: Context,
        questFileUri: Uri,
        targetLocale: String,
    ): TargetCatalogCreateResult {
        val target = LocalizationLocale.canonicalize(targetLocale)
            ?: return TargetCatalogCreateResult.InvalidTarget(targetLocale)
        val metadata = when (val loaded = loadMetadata(context, questFileUri)) {
            is MetadataLoad.Missing -> return TargetCatalogCreateResult.SourceRequired
            is MetadataLoad.Invalid -> return TargetCatalogCreateResult.InvalidSourceMetadata(
                loaded.error,
            )
            is MetadataLoad.Unsupported ->
                return TargetCatalogCreateResult.UnsupportedSourceMetadata(loaded.version)
            is MetadataLoad.Loaded -> loaded.metadata
        }
        if (target == metadata.sourceLocale) {
            return TargetCatalogCreateResult.TargetEqualsSource
        }
        if (!metadata.idsFrozen) {
            return TargetCatalogCreateResult.FreezeRequired
        }
        if (
            LocalizationCatalogStore.load(
                context,
                questFileUri,
                target,
                metadata.sourceLocale,
            ) != CatalogLoadResult.Missing
        ) {
            return TargetCatalogCreateResult.AlreadyExists
        }
        return when (
            LocalizationCatalogStore.save(
                context,
                questFileUri,
                LocalizationCatalog(locale = target),
            )
        ) {
            is CatalogWriteResult.Saved -> TargetCatalogCreateResult.Created(target)
            CatalogWriteResult.InvalidLocale -> TargetCatalogCreateResult.InvalidTarget(target)
            CatalogWriteResult.StorageError -> TargetCatalogCreateResult.StorageError
        }
    }

    fun select(
        context: Context,
        questFileUri: Uri,
        targetLocale: String,
        adventure: Adventure,
    ): TranslationSessionResult =
        TranslationSessionLoader.load(context, questFileUri, targetLocale, adventure)

    fun delete(
        context: Context,
        questFileUri: Uri,
        targetLocale: String,
    ): TargetCatalogDeleteResult {
        val target = LocalizationLocale.canonicalize(targetLocale)
            ?: return TargetCatalogDeleteResult.InvalidTarget(targetLocale)
        val metadata = when (val loaded = loadMetadata(context, questFileUri)) {
            is MetadataLoad.Missing -> return TargetCatalogDeleteResult.SourceRequired
            is MetadataLoad.Invalid -> return TargetCatalogDeleteResult.InvalidSourceMetadata(
                loaded.error,
            )
            is MetadataLoad.Unsupported ->
                return TargetCatalogDeleteResult.UnsupportedSourceMetadata(loaded.version)
            is MetadataLoad.Loaded -> loaded.metadata
        }
        if (target == metadata.sourceLocale) {
            return TargetCatalogDeleteResult.TargetEqualsSource
        }
        return if (LocalizationCatalogStore.delete(context, questFileUri, target)) {
            TargetCatalogDeleteResult.Deleted(target)
        } else {
            TargetCatalogDeleteResult.Missing
        }
    }

    private fun loadMetadata(context: Context, questFileUri: Uri): MetadataLoad =
        when (val result = LocalizationMetadataStore.load(context, questFileUri)) {
            LocalizationMetadataResult.Missing -> MetadataLoad.Missing
            is LocalizationMetadataResult.Invalid -> MetadataLoad.Invalid(result.error)
            is LocalizationMetadataResult.UnsupportedVersion ->
                MetadataLoad.Unsupported(result.version)
            is LocalizationMetadataResult.Loaded -> MetadataLoad.Loaded(result.metadata)
        }

    private sealed interface MetadataLoad {
        data class Loaded(val metadata: LocalizationMetadata) : MetadataLoad
        data object Missing : MetadataLoad
        data class Invalid(val error: LocalizationMetadataError) : MetadataLoad
        data class Unsupported(val version: Int) : MetadataLoad
    }
}
