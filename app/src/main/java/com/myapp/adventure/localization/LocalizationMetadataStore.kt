package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import com.myapp.adventure.utils.QuestStorage

sealed interface LocalizationMetadataWriteResult {
    data class Saved(val metadata: LocalizationMetadata) : LocalizationMetadataWriteResult

    data class InvalidSource(val value: String) : LocalizationMetadataWriteResult

    data class NotWritable(
        val current: LocalizationMetadataResult,
    ) : LocalizationMetadataWriteResult

    data object StorageError : LocalizationMetadataWriteResult
}

object LocalizationMetadataStore {

    fun load(
        context: Context,
        questFileUri: Uri,
    ): LocalizationMetadataResult {
        val json = QuestStorage.readLocalizationJson(context, questFileUri)
            ?: return LocalizationMetadataResult.Missing
        return LocalizationMetadataJson.decode(json)
    }

    fun create(
        context: Context,
        questFileUri: Uri,
        sourceLocale: String,
        idsFrozen: Boolean = false,
    ): LocalizationMetadataWriteResult {
        val existing = load(context, questFileUri)
        if (existing !is LocalizationMetadataResult.Missing) {
            return LocalizationMetadataWriteResult.NotWritable(existing)
        }
        val metadata = LocalizationMetadata.create(sourceLocale, idsFrozen)
            ?: return LocalizationMetadataWriteResult.InvalidSource(sourceLocale)
        return save(context, questFileUri, metadata)
    }

    fun updateSource(
        context: Context,
        questFileUri: Uri,
        sourceLocale: String,
    ): LocalizationMetadataWriteResult {
        return when (val current = load(context, questFileUri)) {
            is LocalizationMetadataResult.Loaded -> {
                val metadata = current.metadata.withSourceLocale(sourceLocale)
                    ?: return LocalizationMetadataWriteResult.InvalidSource(sourceLocale)
                save(context, questFileUri, metadata)
            }
            LocalizationMetadataResult.Missing -> create(
                context,
                questFileUri,
                sourceLocale,
            )
            else -> LocalizationMetadataWriteResult.NotWritable(current)
        }
    }

    fun updateIdsFrozen(
        context: Context,
        questFileUri: Uri,
        idsFrozen: Boolean,
    ): LocalizationMetadataWriteResult {
        return when (val current = load(context, questFileUri)) {
            is LocalizationMetadataResult.Loaded -> save(
                context,
                questFileUri,
                current.metadata.withIdsFrozen(idsFrozen),
            )
            else -> LocalizationMetadataWriteResult.NotWritable(current)
        }
    }

    private fun save(
        context: Context,
        questFileUri: Uri,
        metadata: LocalizationMetadata,
    ): LocalizationMetadataWriteResult {
        val json = LocalizationMetadataJson.encode(metadata)
        return if (QuestStorage.writeLocalizationJson(context, questFileUri, json)) {
            LocalizationMetadataWriteResult.Saved(metadata)
        } else {
            LocalizationMetadataWriteResult.StorageError
        }
    }
}
