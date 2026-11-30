package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class TranslationCatalogEditorState(
    val catalog: LocalizationCatalog? = null,
    val contentHash: String? = null,
    val dirty: Boolean = false,
    val saving: Boolean = false,
    val conflict: Boolean = false,
    val error: CatalogError? = null,
)

sealed interface TranslationEditorSaveResult {
    data object NoChanges : TranslationEditorSaveResult

    data class Saved(val snapshot: CatalogSnapshot) : TranslationEditorSaveResult

    data object Conflict : TranslationEditorSaveResult

    data object StorageError : TranslationEditorSaveResult
}

class TranslationCatalogEditor(
    private val context: Context,
    private val questFileUri: Uri,
    private val sourceLocale: String,
    private val targetLocale: String,
    private val scope: CoroutineScope,
    private val autosaveDelayMs: Long = 700,
) {
    private val locale = LocalizationLocale.canonicalize(targetLocale)
        ?: targetLocale
    private val _state = MutableStateFlow(TranslationCatalogEditorState())
    val state: StateFlow<TranslationCatalogEditorState> = _state.asStateFlow()
    private val saveMutex = Mutex()
    private var autosaveJob: Job? = null

    fun load(): CatalogSnapshotResult {
        autosaveJob?.cancel()
        autosaveJob = null
        return when (
            val result = LocalizationCatalogStore.loadSnapshot(
                context,
                questFileUri,
                locale,
                sourceLocale,
            )
        ) {
            is CatalogSnapshotResult.Loaded -> {
                _state.value = TranslationCatalogEditorState(
                    catalog = result.snapshot.catalog,
                    contentHash = result.snapshot.contentHash,
                )
                result
            }
            else -> {
                _state.value = TranslationCatalogEditorState()
                result
            }
        }
    }

    fun updateTranslation(
        key: String,
        text: String,
        sourceHash: String?,
    ) {
        val catalog = _state.value.catalog ?: return
        val entries = catalog.entries.toMutableMap()
        val hash = sourceHash ?: entries[key]?.sourceHash
        entries[key] = CatalogEntry(text = text, sourceHash = hash)
        _state.update {
            it.copy(
                catalog = catalog.copy(entries = entries),
                dirty = true,
            )
        }
        scheduleAutosave()
    }

    fun removeEntry(key: String) {
        val catalog = _state.value.catalog ?: return
        if (key !in catalog.entries) return
        _state.update {
            it.copy(
                catalog = catalog.copy(entries = catalog.entries - key),
                dirty = true,
            )
        }
        scheduleAutosave()
    }

    suspend fun flush(): TranslationEditorSaveResult {
        autosaveJob?.cancel()
        autosaveJob = null
        return saveNow(force = false)
    }

    suspend fun overwrite(): TranslationEditorSaveResult {
        autosaveJob?.cancel()
        autosaveJob = null
        return saveNow(force = true)
    }

    suspend fun reload(): CatalogSnapshotResult {
        autosaveJob?.cancel()
        autosaveJob = null
        return load()
    }

    fun cancelAutosave() {
        autosaveJob?.cancel()
        autosaveJob = null
    }

    private fun scheduleAutosave() {
        if (_state.value.conflict) return
        autosaveJob?.cancel()
        autosaveJob = scope.launch {
            delay(autosaveDelayMs)
            saveNow(force = false)
        }
    }

    private suspend fun saveNow(force: Boolean): TranslationEditorSaveResult =
        saveMutex.withLock {
            val current = _state.value
            val catalog = current.catalog ?: return TranslationEditorSaveResult.StorageError
            if (!current.dirty) return TranslationEditorSaveResult.NoChanges
            _state.update { it.copy(saving = true, error = null) }
            val result = if (force) {
                LocalizationCatalogStore.saveForce(context, questFileUri, catalog)
            } else {
                LocalizationCatalogStore.saveIfUnchanged(
                    context = context,
                    questFileUri = questFileUri,
                    catalog = catalog,
                    expectedContentHash = current.contentHash,
                )
            }
            when (result) {
                is CatalogSaveResult.Saved -> {
                    _state.value = TranslationCatalogEditorState(
                        catalog = result.snapshot.catalog,
                        contentHash = result.snapshot.contentHash,
                    )
                    TranslationEditorSaveResult.Saved(result.snapshot)
                }
                CatalogSaveResult.Conflict -> {
                    _state.update { it.copy(saving = false, conflict = true) }
                    TranslationEditorSaveResult.Conflict
                }
                CatalogSaveResult.InvalidLocale,
                CatalogSaveResult.StorageError -> {
                    _state.update { it.copy(saving = false) }
                    TranslationEditorSaveResult.StorageError
                }
            }
        }
}
