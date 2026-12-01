package com.myapp.adventure.ui.translation

import android.app.Application
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.myapp.adventure.data.AdventureLoadResult
import com.myapp.adventure.data.AdventureLoads
import com.myapp.adventure.engine.i18n.extractStrings
import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.localization.CatalogEntryStatus
import com.myapp.adventure.localization.CatalogSaveResult
import com.myapp.adventure.localization.CatalogSnapshotResult
import com.myapp.adventure.localization.LocalizationCatalogStore
import com.myapp.adventure.localization.LocalizationHash
import com.myapp.adventure.localization.LocalizationLocale
import com.myapp.adventure.localization.LocalizationMetadataResult
import com.myapp.adventure.localization.LocalizationMetadataStore
import com.myapp.adventure.localization.LocalizationMetadataWriteResult
import com.myapp.adventure.localization.TargetCatalogCreateResult
import com.myapp.adventure.localization.TargetCatalogDeleteResult
import com.myapp.adventure.localization.TargetCatalogListResult
import com.myapp.adventure.localization.TranslationCatalogEditor
import com.myapp.adventure.localization.TranslationEditorSaveResult
import com.myapp.adventure.localization.TranslationProgress
import com.myapp.adventure.localization.XliffExportResult
import com.myapp.adventure.localization.XliffExporter
import com.myapp.adventure.localization.XliffImportPreview
import com.myapp.adventure.localization.XliffImportResult
import com.myapp.adventure.localization.XliffImporter
import com.myapp.adventure.localization.XliffSafExport
import com.myapp.adventure.localization.XliffSafImport
import com.myapp.adventure.localization.TranslationSession
import com.myapp.adventure.localization.TranslationSessionResult
import com.myapp.adventure.localization.TranslationTargetCatalogManager
import com.myapp.adventure.localization.TranslationUnit
import com.myapp.adventure.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TranslationEditorError {
    LOAD_FAILED,
    SOURCE_INVALID,
    SOURCE_UNSUPPORTED,
}

enum class TranslationEditorMessage {
    INVALID_TAG,
    TARGET_EXISTS,
    TARGET_EQUALS_SOURCE,
    FREEZE_REQUIRED,
    STORAGE_FAILED,
    CATALOG_CONFLICT,
    IMPORT_FAILED,
}

data class PendingXliffImport(
    val preview: XliffImportPreview,
    val baselineHash: String?,
)

enum class TranslationExportResult {
    WRITTEN,
    INVALID_XML,
    STORAGE_ERROR,
    SAVE_FAILED,
}

enum class TranslationUnitFilter {
    ALL,
    UNTRANSLATED,
    STALE,
    UNVERIFIED,
    ORPHAN,
    INVALID,
}

data class TranslationEditorUiState(
    val isLoading: Boolean = true,
    val sourceLocale: String? = null,
    val idsFrozen: Boolean = false,
    val sourceRequired: Boolean = false,
    val targets: List<String> = emptyList(),
    val selectedTarget: String? = null,
    val session: TranslationSession? = null,
    val query: String = "",
    val filter: TranslationUnitFilter = TranslationUnitFilter.ALL,
    val selectedUnitId: String? = null,
    val canUndo: Boolean = false,
    val isDirty: Boolean = false,
    val isUpdating: Boolean = false,
    val pendingImport: PendingXliffImport? = null,
    val error: TranslationEditorError? = null,
    val message: TranslationEditorMessage? = null,
) {
    val visibleUnits: List<TranslationUnit>
        get() {
            val units = session?.units.orEmpty()
            val needle = query.trim()
            return units.filter { unit ->
                filter.matches(unit.status) &&
                    (
                        needle.isEmpty() ||
                            unit.id.contains(needle, ignoreCase = true) ||
                            unit.sourceText?.contains(needle, ignoreCase = true) == true ||
                            unit.translationText?.contains(needle, ignoreCase = true) == true
                        )
            }
        }

    val selectedUnit: TranslationUnit?
        get() = visibleUnits.firstOrNull { it.id == selectedUnitId } ?: visibleUnits.firstOrNull()
}

private fun TranslationUnitFilter.matches(status: CatalogEntryStatus): Boolean =
    when (this) {
        TranslationUnitFilter.ALL -> true
        TranslationUnitFilter.UNTRANSLATED ->
            status == CatalogEntryStatus.MISSING || status == CatalogEntryStatus.EMPTY
        TranslationUnitFilter.STALE -> status == CatalogEntryStatus.STALE
        TranslationUnitFilter.UNVERIFIED -> status == CatalogEntryStatus.UNVERIFIED
        TranslationUnitFilter.ORPHAN -> status == CatalogEntryStatus.ORPHAN
        TranslationUnitFilter.INVALID -> status == CatalogEntryStatus.INVALID
    }

class TranslationEditorViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val fileUri = savedStateHandle.get<String>("fileUri").orEmpty()
    private val questUri = fileUri.toUri()
    private var adventure: Adventure? = null
    private var catalogEditor: TranslationCatalogEditor? = null
    private var editorStateJob: Job? = null
    private val originalTexts = mutableMapOf<String, String?>()
    private val _state = MutableStateFlow(TranslationEditorUiState())
    val state: StateFlow<TranslationEditorUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(preferredTarget: String? = null) {
        detachEditor()
        if (fileUri.isBlank()) {
            _state.value = TranslationEditorUiState(
                isLoading = false,
                error = TranslationEditorError.LOAD_FAILED,
            )
            return
        }
        viewModelScope.launch {
            _state.value = TranslationEditorUiState(isLoading = true)
            val app = getApplication<Application>()
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val json = app.contentResolver.openInputStream(questUri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: return@runCatching null
                    val result = AdventureLoads.load(json)
                    (result as? AdventureLoadResult.Success)?.loaded?.adventure
                }.getOrNull()
            }
            if (parsed == null) {
                _state.value = TranslationEditorUiState(
                    isLoading = false,
                    error = TranslationEditorError.LOAD_FAILED,
                )
                return@launch
            }
            adventure = parsed
            val metadata = LocalizationMetadataStore.load(app, questUri)
            when (metadata) {
                LocalizationMetadataResult.Missing -> {
                    _state.value = TranslationEditorUiState(
                        isLoading = false,
                        sourceRequired = true,
                    )
                }
                is LocalizationMetadataResult.Invalid -> {
                    _state.value = TranslationEditorUiState(
                        isLoading = false,
                        error = TranslationEditorError.SOURCE_INVALID,
                    )
                }
                is LocalizationMetadataResult.UnsupportedVersion -> {
                    _state.value = TranslationEditorUiState(
                        isLoading = false,
                        error = TranslationEditorError.SOURCE_UNSUPPORTED,
                    )
                }
                is LocalizationMetadataResult.Loaded -> {
                    val targetsResult = withContext(Dispatchers.IO) {
                        TranslationTargetCatalogManager.list(app, questUri)
                    }
                    val list = targetsResult as? TargetCatalogListResult.Ready
                    if (list == null) {
                        _state.value = TranslationEditorUiState(
                            isLoading = false,
                            sourceLocale = metadata.metadata.sourceLocale,
                            idsFrozen = metadata.metadata.idsFrozen,
                            error = TranslationEditorError.LOAD_FAILED,
                        )
                    } else {
                        val selected = preferredTarget
                            ?.takeIf { it in list.targets }
                            ?: list.targets.firstOrNull()
                        val session = selected?.let {
                            loadSession(app, parsed, it)
                        }
                        attachEditor(
                            application = app,
                            sourceLocale = metadata.metadata.sourceLocale,
                            targetLocale = selected,
                            session = session,
                        )
                        _state.value = TranslationEditorUiState(
                            isLoading = false,
                            sourceLocale = metadata.metadata.sourceLocale,
                            idsFrozen = metadata.metadata.idsFrozen,
                            targets = list.targets,
                            selectedTarget = selected,
                            session = session,
                            selectedUnitId = session?.units?.firstOrNull()?.id,
                        )
                    }
                }
            }
        }
    }

    fun selectTarget(target: String) {
        val current = _state.value
        val adventure = adventure ?: return
        if (current.isUpdating) return
        detachEditor()
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isUpdating = true,
                    selectedTarget = target,
                    message = null,
                    isDirty = false,
                )
            }
            val app = getApplication<Application>()
            val session = withContext(Dispatchers.IO) {
                loadSession(app, adventure, target)
            }
            current.sourceLocale?.let { source ->
                attachEditor(app, source, target, session)
            }
            _state.update {
                it.copy(
                    isUpdating = false,
                    session = session,
                    selectedUnitId = session?.units?.firstOrNull()?.id,
                    canUndo = false,
                    error = if (session == null) {
                        TranslationEditorError.LOAD_FAILED
                    } else {
                        it.error
                    },
                )
            }
        }
    }

    fun setSource(tag: String) {
        val canonical = LocalizationLocale.canonicalize(tag)
        if (canonical == null) {
            _state.update { it.copy(message = TranslationEditorMessage.INVALID_TAG) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true, message = null) }
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                LocalizationMetadataStore.updateSource(app, questUri, canonical)
            }
            _state.update { it.copy(isUpdating = false) }
            when (result) {
                is LocalizationMetadataWriteResult.Saved -> load()
                is LocalizationMetadataWriteResult.InvalidSource ->
                    _state.update { it.copy(message = TranslationEditorMessage.INVALID_TAG) }
                else ->
                    _state.update { it.copy(message = TranslationEditorMessage.STORAGE_FAILED) }
            }
        }
    }

    fun freezeIds() {
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true, message = null) }
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                LocalizationMetadataStore.updateIdsFrozen(app, questUri, true)
            }
            when (result) {
                is LocalizationMetadataWriteResult.Saved ->
                    _state.update { it.copy(isUpdating = false, idsFrozen = true) }
                else ->
                    _state.update {
                        it.copy(
                            isUpdating = false,
                            message = TranslationEditorMessage.STORAGE_FAILED,
                        )
                    }
            }
        }
    }

    fun addTarget(tag: String) {
        val canonical = LocalizationLocale.canonicalize(tag)
        if (canonical == null) {
            _state.update { it.copy(message = TranslationEditorMessage.INVALID_TAG) }
            return
        }
        val current = _state.value
        if (canonical == current.sourceLocale) {
            _state.update { it.copy(message = TranslationEditorMessage.TARGET_EQUALS_SOURCE) }
            return
        }
        if (!current.idsFrozen) {
            _state.update { it.copy(message = TranslationEditorMessage.FREEZE_REQUIRED) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true, message = null) }
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                TranslationTargetCatalogManager.create(app, questUri, canonical)
            }
            _state.update { it.copy(isUpdating = false) }
            when (result) {
                is TargetCatalogCreateResult.Created -> load(result.targetLocale)
                TargetCatalogCreateResult.AlreadyExists ->
                    _state.update { it.copy(message = TranslationEditorMessage.TARGET_EXISTS) }
                TargetCatalogCreateResult.TargetEqualsSource ->
                    _state.update {
                        it.copy(message = TranslationEditorMessage.TARGET_EQUALS_SOURCE)
                    }
                TargetCatalogCreateResult.FreezeRequired ->
                    _state.update { it.copy(message = TranslationEditorMessage.FREEZE_REQUIRED) }
                is TargetCatalogCreateResult.InvalidTarget ->
                    _state.update { it.copy(message = TranslationEditorMessage.INVALID_TAG) }
                else ->
                    _state.update { it.copy(message = TranslationEditorMessage.STORAGE_FAILED) }
            }
        }
    }

    fun removeTarget(target: String) {
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true, message = null) }
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                TranslationTargetCatalogManager.delete(app, questUri, target)
            }
            _state.update { it.copy(isUpdating = false) }
            when (result) {
                is TargetCatalogDeleteResult.Deleted,
                TargetCatalogDeleteResult.Missing -> load()
                TargetCatalogDeleteResult.TargetEqualsSource ->
                    _state.update {
                        it.copy(message = TranslationEditorMessage.TARGET_EQUALS_SOURCE)
                    }
                is TargetCatalogDeleteResult.InvalidTarget ->
                    _state.update { it.copy(message = TranslationEditorMessage.INVALID_TAG) }
                else ->
                    _state.update { it.copy(message = TranslationEditorMessage.STORAGE_FAILED) }
            }
        }
    }

    fun setQuery(query: String) {
        _state.update { current ->
            val updated = current.copy(query = query)
            val selected = updated.selectedUnitId
                ?.takeIf { id -> updated.visibleUnits.any { it.id == id } }
                ?: updated.visibleUnits.firstOrNull()?.id
            updated.copy(
                selectedUnitId = selected,
                canUndo = selected != null && originalTexts.containsKey(selected),
            )
        }
    }

    fun setFilter(filter: TranslationUnitFilter) {
        _state.update { current ->
            val updated = current.copy(filter = filter)
            val selected = updated.selectedUnitId
                ?.takeIf { id -> updated.visibleUnits.any { it.id == id } }
                ?: updated.visibleUnits.firstOrNull()?.id
            updated.copy(
                selectedUnitId = selected,
                canUndo = selected != null && originalTexts.containsKey(selected),
            )
        }
    }

    fun selectUnit(unitId: String) {
        if (_state.value.visibleUnits.any { it.id == unitId }) {
            _state.update {
                it.copy(
                    selectedUnitId = unitId,
                    canUndo = originalTexts.containsKey(unitId),
                )
            }
        }
    }

    fun updateUnitText(text: String) {
        val current = _state.value
        val unit = current.selectedUnit ?: return
        val session = current.session ?: return
        val editor = catalogEditor ?: return
        if (unit.status == CatalogEntryStatus.ORPHAN) return
        val sourceHash = unit.sourceText
            ?.takeIf { it.isNotBlank() }
            ?.let(LocalizationHash::sourceHash)
        if (unit.id !in originalTexts) {
            originalTexts[unit.id] = unit.translationText
        }
        editor.updateTranslation(unit.id, text, sourceHash)
        val updatedUnits = session.units.map {
            if (it.id == unit.id) {
                it.copy(
                    translationText = text,
                    status = if (text.isBlank()) {
                        CatalogEntryStatus.EMPTY
                    } else {
                        CatalogEntryStatus.CURRENT
                    },
                )
            } else {
                it
            }
        }
        _state.update {
            it.copy(
                session = session.copy(
                    units = updatedUnits,
                    progress = progressFor(updatedUnits),
                ),
                selectedUnitId = unit.id,
                canUndo = true,
                isDirty = true,
            )
        }
    }

    fun undoUnitText() {
        val current = _state.value
        val unit = current.selectedUnit ?: return
        val session = current.session ?: return
        val editor = catalogEditor ?: return
        if (!originalTexts.containsKey(unit.id)) return
        val original = originalTexts.remove(unit.id)
        val sourceHash = unit.sourceText
            ?.takeIf { it.isNotBlank() }
            ?.let(LocalizationHash::sourceHash)
        if (original == null) {
            editor.removeEntry(unit.id)
        } else {
            editor.updateTranslation(unit.id, original, sourceHash)
        }
        val updatedUnits = session.units.map {
            if (it.id == unit.id) {
                it.copy(
                    translationText = original,
                    status = when {
                        original == null -> CatalogEntryStatus.MISSING
                        original.isBlank() -> CatalogEntryStatus.EMPTY
                        else -> CatalogEntryStatus.CURRENT
                    },
                )
            } else {
                it
            }
        }
        _state.update {
            it.copy(
                session = session.copy(
                    units = updatedUnits,
                    progress = progressFor(updatedUnits),
                ),
                canUndo = false,
                isDirty = true,
            )
        }
    }

    fun previousUnit() {
        moveSelectedUnit(-1)
    }

    fun nextUnit() {
        moveSelectedUnit(1)
    }

    suspend fun flushEdits(): Boolean {
        val editor = catalogEditor ?: return true
        return when (val result = editor.flush()) {
            is TranslationEditorSaveResult.Saved,
            TranslationEditorSaveResult.NoChanges -> true
            TranslationEditorSaveResult.Conflict -> {
                _state.update { it.copy(message = TranslationEditorMessage.CATALOG_CONFLICT) }
                false
            }
            TranslationEditorSaveResult.StorageError -> {
                _state.update { it.copy(message = TranslationEditorMessage.STORAGE_FAILED) }
                false
            }
        }
    }

    fun discardEdits() {
        catalogEditor?.cancelAutosave()
    }

    suspend fun exportXliff(context: android.content.Context, uri: android.net.Uri): TranslationExportResult {
        if (!flushEdits()) return TranslationExportResult.SAVE_FAILED
        val session = _state.value.session ?: return TranslationExportResult.STORAGE_ERROR
        val xml = XliffExporter.export(session)
        return when (XliffSafExport.write(context, uri, xml)) {
            XliffExportResult.WRITTEN -> TranslationExportResult.WRITTEN
            XliffExportResult.INVALID_XML -> TranslationExportResult.INVALID_XML
            XliffExportResult.STORAGE_ERROR -> TranslationExportResult.STORAGE_ERROR
        }
    }

    fun nextUntranslated() {
        val units = _state.value.session?.units.orEmpty()
        val candidates = units
            .withIndex()
            .filter {
                it.value.status == CatalogEntryStatus.MISSING ||
                    it.value.status == CatalogEntryStatus.EMPTY
            }
        if (candidates.isEmpty()) return
        val currentIndex = units.indexOfFirst { it.id == _state.value.selectedUnitId }
        val next = candidates.firstOrNull { it.index > currentIndex }
            ?: candidates.first()
        _state.update {
            it.copy(
                filter = TranslationUnitFilter.ALL,
                query = "",
                selectedUnitId = next.value.id,
                canUndo = originalTexts.containsKey(next.value.id),
            )
        }
    }

    fun removeOrphan(unitId: String) {
        val current = _state.value
        val target = current.selectedTarget ?: return
        val source = current.sourceLocale ?: return
        val unit = current.session?.units?.firstOrNull { it.id == unitId } ?: return
        if (unit.status != CatalogEntryStatus.ORPHAN) return
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true, message = null) }
            val app = getApplication<Application>()
            val snapshot = withContext(Dispatchers.IO) {
                LocalizationCatalogStore.loadSnapshot(app, questUri, target, source)
            }
            if (snapshot !is CatalogSnapshotResult.Loaded) {
                _state.update {
                    it.copy(
                        isUpdating = false,
                        message = TranslationEditorMessage.STORAGE_FAILED,
                    )
                }
                return@launch
            }
            val trimmed = snapshot.snapshot.catalog.copy(
                entries = snapshot.snapshot.catalog.entries - unitId,
            )
            val result = withContext(Dispatchers.IO) {
                LocalizationCatalogStore.saveIfUnchanged(
                    context = app,
                    questFileUri = questUri,
                    catalog = trimmed,
                    expectedContentHash = snapshot.snapshot.contentHash,
                )
            }
            _state.update { it.copy(isUpdating = false) }
            when (result) {
                is CatalogSaveResult.Saved -> load(target)
                CatalogSaveResult.Conflict ->
                    _state.update {
                        it.copy(message = TranslationEditorMessage.CATALOG_CONFLICT)
                    }
                else ->
                    _state.update { it.copy(message = TranslationEditorMessage.STORAGE_FAILED) }
            }
        }
    }

    fun previewImport(uri: android.net.Uri) {
        val current = _state.value
        val adventure = adventure ?: return
        val source = current.sourceLocale ?: return
        val target = current.selectedTarget ?: return
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true, message = null) }
            if (!flushEdits()) {
                _state.update { it.copy(isUpdating = false) }
                return@launch
            }
            val app = getApplication<Application>()
            val xml = withContext(Dispatchers.IO) {
                XliffSafImport.read(app, uri)
            }
            if (xml == null) {
                Logger.log(app, "XLIFF import read failed: $uri")
                _state.update {
                    it.copy(
                        isUpdating = false,
                        message = TranslationEditorMessage.IMPORT_FAILED,
                    )
                }
                return@launch
            }
            val snapshot = withContext(Dispatchers.IO) {
                LocalizationCatalogStore.loadSnapshot(app, questUri, target, source)
            }
            val existingCatalog = when (snapshot) {
                is CatalogSnapshotResult.Loaded -> snapshot.snapshot.catalog
                CatalogSnapshotResult.Missing -> null
                is CatalogSnapshotResult.Invalid,
                is CatalogSnapshotResult.UnsupportedVersion -> {
                    _state.update {
                        it.copy(
                            isUpdating = false,
                            message = TranslationEditorMessage.IMPORT_FAILED,
                        )
                    }
                    return@launch
                }
            }
            val baselineHash = (snapshot as? CatalogSnapshotResult.Loaded)
                ?.snapshot
                ?.contentHash
            val sourceUnits = withContext(Dispatchers.IO) {
                extractStrings(adventure)
            }
            when (
                val result = XliffImporter.preview(
                    xml = xml,
                    expectedSourceLocale = source,
                    expectedTargetLocale = target,
                    source = sourceUnits,
                    existingCatalog = existingCatalog,
                )
            ) {
                is XliffImportResult.Ready -> {
                    _state.update {
                        it.copy(
                            isUpdating = false,
                            pendingImport = PendingXliffImport(
                                preview = result.preview,
                                baselineHash = baselineHash,
                            ),
                        )
                    }
                }
                is XliffImportResult.Invalid -> {
                    Logger.log(
                        app,
                        "XLIFF import failed: ${result.error} " +
                            "(source=$source target=$target)",
                    )
                    _state.update {
                        it.copy(
                            isUpdating = false,
                            message = TranslationEditorMessage.IMPORT_FAILED,
                        )
                    }
                }
            }
        }
    }

    fun applyImport() {
        val pending = _state.value.pendingImport ?: return
        val target = pending.preview.targetLocale
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true, message = null) }
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                LocalizationCatalogStore.saveIfUnchanged(
                    context = app,
                    questFileUri = questUri,
                    catalog = pending.preview.proposedCatalog,
                    expectedContentHash = pending.baselineHash,
                )
            }
            _state.update { it.copy(isUpdating = false) }
            when (result) {
                is CatalogSaveResult.Saved -> {
                    _state.update { it.copy(pendingImport = null) }
                    load(target)
                }
                CatalogSaveResult.Conflict ->
                    _state.update {
                        it.copy(message = TranslationEditorMessage.CATALOG_CONFLICT)
                    }
                else ->
                    _state.update {
                        it.copy(message = TranslationEditorMessage.STORAGE_FAILED)
                    }
            }
        }
    }

    fun cancelImport() {
        _state.update { it.copy(pendingImport = null) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun moveSelectedUnit(delta: Int) {
        val current = _state.value
        val units = current.visibleUnits
        if (units.isEmpty()) return
        val index = units.indexOfFirst { it.id == current.selectedUnit?.id }
            .takeIf { it >= 0 }
            ?: 0
        val nextIndex = (index + delta).coerceIn(0, units.lastIndex)
        val next = units[nextIndex]
        _state.update {
            it.copy(
                selectedUnitId = next.id,
                canUndo = originalTexts.containsKey(next.id),
            )
        }
    }

    private fun progressFor(units: List<TranslationUnit>): TranslationProgress {
        val sourceUnits = units.filter { it.status != CatalogEntryStatus.ORPHAN }
        return TranslationProgress(
            total = sourceUnits.size,
            current = sourceUnits.count { it.status == CatalogEntryStatus.CURRENT },
            missing = sourceUnits.count { it.status == CatalogEntryStatus.MISSING },
            stale = sourceUnits.count { it.status == CatalogEntryStatus.STALE },
            empty = sourceUnits.count { it.status == CatalogEntryStatus.EMPTY },
            unverified = sourceUnits.count { it.status == CatalogEntryStatus.UNVERIFIED },
            orphan = units.count { it.status == CatalogEntryStatus.ORPHAN },
        )
    }

    private fun attachEditor(
        application: Application,
        sourceLocale: String?,
        targetLocale: String?,
        session: TranslationSession?,
    ) {
        detachEditor()
        originalTexts.clear()
        if (sourceLocale == null || targetLocale == null || session == null) return
        val editor = TranslationCatalogEditor(
            context = application,
            questFileUri = questUri,
            sourceLocale = sourceLocale,
            targetLocale = targetLocale,
            scope = viewModelScope,
        )
        editor.load()
        catalogEditor = editor
        editorStateJob = viewModelScope.launch {
            editor.state.collect { editorState ->
                _state.update {
                    it.copy(
                        isDirty = editorState.dirty,
                        message = if (editorState.conflict) {
                            TranslationEditorMessage.CATALOG_CONFLICT
                        } else {
                            it.message
                        },
                    )
                }
            }
        }
    }

    private fun detachEditor() {
        editorStateJob?.cancel()
        editorStateJob = null
        catalogEditor?.cancelAutosave()
        catalogEditor = null
        originalTexts.clear()
    }

    override fun onCleared() {
        detachEditor()
    }

    private fun loadSession(
        application: Application,
        adventure: Adventure,
        target: String,
    ): TranslationSession? {
        val result = TranslationTargetCatalogManager.select(
            application,
            questUri,
            target,
            adventure,
        )
        return (result as? TranslationSessionResult.Ready)?.session
    }
}
