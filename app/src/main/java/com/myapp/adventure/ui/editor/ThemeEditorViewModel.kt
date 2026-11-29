package com.myapp.adventure.ui.editor

import android.app.Application
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myapp.adventure.R
import com.myapp.adventure.data.theme.QuestThemeConfig
import com.myapp.adventure.data.theme.QuestThemeLoader
import com.myapp.adventure.data.theme.QuestThemePreset
import com.myapp.adventure.data.theme.QuestThemePresets
import com.myapp.adventure.projects.EditorProjectSession
import com.myapp.adventure.projects.ProjectRef
import com.myapp.adventure.utils.QuestStorage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

data class ThemeEditorUiState(
    val isLoading: Boolean = true,
    val project: ProjectRef? = null,
    val theme: QuestThemeConfig? = null,
    val error: String? = null,
    val isSaving: Boolean = false,
)

sealed interface ThemeEditorEvent {
    data class Saved(val preview: Boolean) : ThemeEditorEvent
    data object Deleted : ThemeEditorEvent
    data class Message(val text: String) : ThemeEditorEvent
}

class ThemeEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }
    private val _state = MutableStateFlow(ThemeEditorUiState())
    val state: StateFlow<ThemeEditorUiState> = _state.asStateFlow()
    private val _events = Channel<ThemeEditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        val project = EditorProjectSession.current(context)
        if (project == null) {
            _state.value = ThemeEditorUiState(
                isLoading = false,
                error = context.getString(R.string.theme_error_project_not_saved),
            )
            return
        }

        val themeUri = QuestStorage.themeFileForQuest(context, project.fileUri.toUri())
        val loaded = themeUri?.let { QuestThemeLoader.loadFromUri(context, it) }
        val fallback = QuestThemePresets.defaultFor(project.title)
        _state.value = ThemeEditorUiState(
            isLoading = false,
            project = project,
            theme = loaded ?: fallback,
            error = null,
        )
        if (themeUri != null && loaded == null) {
            viewModelScope.launch {
                _events.send(
                    ThemeEditorEvent.Message(
                        context.getString(R.string.theme_error_corrupt_fallback),
                    )
                )
            }
        }
    }

    fun applyPreset(preset: QuestThemePreset) {
        val theme = _state.value.theme ?: return
        _state.value = _state.value.copy(
            theme = theme.copy(
                light = preset.light,
                dark = preset.dark,
            )
        )
    }

    fun updateTheme(transform: (QuestThemeConfig) -> QuestThemeConfig) {
        val theme = _state.value.theme ?: return
        _state.value = _state.value.copy(theme = transform(theme))
    }

    fun save(preview: Boolean) {
        val state = _state.value
        val project = state.project
        val theme = state.theme
        if (project == null || theme == null || state.isSaving) return
        _state.value = state.copy(isSaving = true)
        viewModelScope.launch {
            val text = json.encodeToString(QuestThemeConfig.serializer(), theme)
            val parsed = QuestThemeLoader.parse(text)
            if (parsed.theme == null) {
                _state.value = _state.value.copy(isSaving = false)
                _events.send(
                    ThemeEditorEvent.Message(
                        parsed.error ?: context.getString(R.string.theme_error_validation_failed),
                    )
                )
                return@launch
            }
            val saved = QuestStorage.writeThemeFile(
                context,
                project.fileUri.toUri(),
                text,
            )
            _state.value = _state.value.copy(
                isSaving = false,
                theme = parsed.theme,
            )
            if (!saved) {
                _events.send(
                    ThemeEditorEvent.Message(context.getString(R.string.theme_error_save_failed)),
                )
                return@launch
            }
            parsed.warnings.firstOrNull()?.let {
                _events.send(ThemeEditorEvent.Message(it))
            }
            _events.send(ThemeEditorEvent.Saved(preview))
        }
    }

    fun deleteTheme() {
        val state = _state.value
        val project = state.project ?: return
        viewModelScope.launch {
            val deleted = QuestStorage.deleteThemeFile(context, project.fileUri.toUri())
            if (!deleted) {
                _events.send(
                    ThemeEditorEvent.Message(context.getString(R.string.theme_error_delete_failed)),
                )
                return@launch
            }
            _state.value = state.copy(
                theme = QuestThemePresets.defaultFor(project.title),
            )
            _events.send(ThemeEditorEvent.Deleted)
        }
    }
}
