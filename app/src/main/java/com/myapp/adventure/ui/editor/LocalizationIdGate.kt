package com.myapp.adventure.ui.editor

import android.content.Context
import androidx.core.net.toUri
import com.myapp.adventure.data.FileSaveStatus
import com.myapp.adventure.localization.LocalizationMetadataResult
import com.myapp.adventure.localization.LocalizationMetadataStore
import com.myapp.adventure.localization.LocalizationMetadataWriteResult
import com.myapp.adventure.projects.EditorProjectSession

internal enum class LocalizationIdGate {
    READY,
    NEEDS_SAVE,
    SOURCE_REQUIRED,
    INVALID_METADATA,
    UNSUPPORTED_METADATA,
    NEEDS_FREEZE,
}

internal sealed interface FreezeIdsResult {
    data object ConsentRequired : FreezeIdsResult
    data object Frozen : FreezeIdsResult
    data object AlreadyFrozen : FreezeIdsResult
    data object SaveFailed : FreezeIdsResult
    data object SourceRequired : FreezeIdsResult
    data object InvalidMetadata : FreezeIdsResult
    data object UnsupportedMetadata : FreezeIdsResult
    data object StorageError : FreezeIdsResult
}

internal fun localizationIdGate(
    context: Context,
    viewModel: AdventureEditorViewModel,
): LocalizationIdGate {
    val state = viewModel.uiState.value
    val project = EditorProjectSession.current(context)
    if (
        project == null ||
        viewModel.idsNeedSave ||
        state.fileStatus == FileSaveStatus.DIRTY ||
        state.hasUnsavedChanges
    ) {
        return LocalizationIdGate.NEEDS_SAVE
    }

    return when (val metadata = LocalizationMetadataStore.load(context, project.fileUri.toUri())) {
        LocalizationMetadataResult.Missing -> LocalizationIdGate.SOURCE_REQUIRED
        is LocalizationMetadataResult.Invalid -> LocalizationIdGate.INVALID_METADATA
        is LocalizationMetadataResult.UnsupportedVersion ->
            LocalizationIdGate.UNSUPPORTED_METADATA
        is LocalizationMetadataResult.Loaded ->
            if (metadata.metadata.idsFrozen) {
                LocalizationIdGate.READY
            } else {
                LocalizationIdGate.NEEDS_FREEZE
            }
    }
}

internal fun freezeLocalizationIds(
    context: Context,
    viewModel: AdventureEditorViewModel,
    consent: Boolean,
): FreezeIdsResult {
    if (!consent) return FreezeIdsResult.ConsentRequired
    if (viewModel.idsFrozen) return FreezeIdsResult.AlreadyFrozen

    val gate = localizationIdGate(context, viewModel)
    if (gate == LocalizationIdGate.NEEDS_SAVE) {
        if (!saveAdventureToFile(context, viewModel)) {
            return FreezeIdsResult.SaveFailed
        }
    }

    val project = EditorProjectSession.current(context) ?: return FreezeIdsResult.SaveFailed
    val current = LocalizationMetadataStore.load(context, project.fileUri.toUri())
    return when (current) {
        LocalizationMetadataResult.Missing -> FreezeIdsResult.SourceRequired
        is LocalizationMetadataResult.Invalid -> FreezeIdsResult.InvalidMetadata
        is LocalizationMetadataResult.UnsupportedVersion -> FreezeIdsResult.UnsupportedMetadata
        is LocalizationMetadataResult.Loaded -> {
            if (current.metadata.idsFrozen) {
                viewModel.setIdsFrozen(true)
                viewModel.setIdsNeedSave(false)
                FreezeIdsResult.AlreadyFrozen
            } else {
                when (
                    LocalizationMetadataStore.updateIdsFrozen(
                        context,
                        project.fileUri.toUri(),
                        true,
                    )
                ) {
                    is LocalizationMetadataWriteResult.Saved -> {
                        viewModel.setIdsFrozen(true)
                        viewModel.setIdsNeedSave(false)
                        FreezeIdsResult.Frozen
                    }
                    LocalizationMetadataWriteResult.StorageError,
                    is LocalizationMetadataWriteResult.NotWritable,
                    is LocalizationMetadataWriteResult.InvalidSource -> FreezeIdsResult.StorageError
                }
            }
        }
    }
}
