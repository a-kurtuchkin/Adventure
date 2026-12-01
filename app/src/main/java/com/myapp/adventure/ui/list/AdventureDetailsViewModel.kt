package com.myapp.adventure.ui.list

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.myapp.adventure.data.AdventureLoadResult
import com.myapp.adventure.data.AdventureLoads
import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.localization.ContentLanguageOptions
import com.myapp.adventure.localization.ContentLanguageOptionsLoader
import com.myapp.adventure.localization.ContentLanguagePreferenceStore
import com.myapp.adventure.localization.ContentLanguageSelection
import com.myapp.adventure.localization.GlobalContentLanguagePreferenceStore
import com.myapp.adventure.localization.localizeAdventureHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AdventureDetailsUiState(
    val isLoading: Boolean = true,
    val adventure: Adventure? = null,
    val displayTitle: String = "",
    val displayDescription: String = "",
    val languageOptions: ContentLanguageOptions? = null,
    val isLanguageUpdating: Boolean = false,
    val error: Boolean = false,
)

class AdventureDetailsViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val fileUri = savedStateHandle.get<String>("fileUri").orEmpty()
    private val questUri = fileUri.toUri()
    private val _state = MutableStateFlow(AdventureDetailsUiState())
    val state: StateFlow<AdventureDetailsUiState> = _state.asStateFlow()
    private val languagePrefs = application.getSharedPreferences(
        GlobalContentLanguagePreferenceStore.PREFS_NAME,
        Context.MODE_PRIVATE,
    )
    private val languageListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == GlobalContentLanguagePreferenceStore.SELECTION_KEY) {
                load()
            }
        }

    init {
        languagePrefs.registerOnSharedPreferenceChangeListener(languageListener)
        load()
    }

    override fun onCleared() {
        languagePrefs.unregisterOnSharedPreferenceChangeListener(languageListener)
    }

    fun load() {
        if (fileUri.isBlank()) {
            _state.value = AdventureDetailsUiState(isLoading = false, error = true)
            return
        }
        viewModelScope.launch {
            _state.value = AdventureDetailsUiState(isLoading = true)
            val app = getApplication<Application>()
            val json = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver
                        .openInputStream(questUri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                }.getOrNull()
            }
            if (json == null) {
                _state.value = AdventureDetailsUiState(isLoading = false, error = true)
                return@launch
            }
            val result = AdventureLoads.load(json)
            if (result !is AdventureLoadResult.Success) {
                _state.value = AdventureDetailsUiState(isLoading = false, error = true)
                return@launch
            }
            val adventure = result.loaded.adventure
            val languageOptions = withContext(Dispatchers.IO) {
                runCatching {
                    ContentLanguageOptionsLoader.load(app, questUri, adventure)
                }.getOrNull()
            }
            val header = withContext(Dispatchers.IO) {
                runCatching {
                    localizeAdventureHeader(app, questUri, adventure)
                }.getOrNull()
            }
            _state.value = AdventureDetailsUiState(
                isLoading = false,
                adventure = adventure,
                displayTitle = header?.title ?: adventure.title,
                displayDescription = header?.description ?: adventure.description,
                languageOptions = languageOptions,
            )
        }
    }

    fun selectLanguage(selection: ContentLanguageSelection) {
        val current = _state.value
        val adventure = current.adventure ?: return
        val options = current.languageOptions ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLanguageUpdating = true) }
            val app = getApplication<Application>()
            val updatedOptions = withContext(Dispatchers.IO) {
                ContentLanguagePreferenceStore.set(app, options.questId, selection)
                runCatching {
                    ContentLanguageOptionsLoader.load(app, questUri, adventure)
                }.getOrNull()
            }
            val header = withContext(Dispatchers.IO) {
                runCatching {
                    localizeAdventureHeader(app, questUri, adventure)
                }.getOrNull()
            }
            _state.update {
                it.copy(
                    isLanguageUpdating = false,
                    languageOptions = updatedOptions ?: it.languageOptions,
                    displayTitle = header?.title ?: it.displayTitle,
                    displayDescription = header?.description ?: it.displayDescription,
                )
            }
        }
    }
}
