package com.myapp.adventure.ui.list

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.google.gson.Gson
import com.myapp.adventure.data.Adventure
import com.myapp.adventure.data.Chapter
import com.myapp.adventure.data.Choice
import com.myapp.adventure.data.Scene
import com.myapp.adventure.localization.CatalogEntry
import com.myapp.adventure.localization.ContentLanguagePreferenceStore
import com.myapp.adventure.localization.ContentLanguageSelection
import com.myapp.adventure.localization.LocalizationCatalog
import com.myapp.adventure.localization.LocalizationCatalogStore
import com.myapp.adventure.localization.LocalizationHash
import com.myapp.adventure.localization.LocalizationMetadataStore
import com.myapp.adventure.utils.FakeSafProvider
import com.myapp.adventure.utils.QuestStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdventureDetailsViewModelTest {

    private lateinit var application: Application
    private lateinit var questFile: Uri

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        application = ApplicationProvider.getApplicationContext()
        val provider = Robolectric.buildContentProvider(FakeSafProvider::class.java)
            .create(FakeSafProvider.AUTHORITY)
            .get()
        prefs().edit()
            .putString("adventure_folder_uri", provider.treeUri.toString())
            .commit()
        val folder = provider.createFolder("quest")
        questFile = provider.createFileIn(folder, QuestStorage.QUEST_FILE)
        QuestStorage.writeQuestJson(
            application,
            questFile,
            Gson().toJson(quest()),
        )
        LocalizationMetadataStore.create(application, questFile, "ru")
        LocalizationCatalogStore.save(
            application,
            questFile,
            LocalizationCatalog(
                locale = "en",
                entries = mapOf(
                    "adventure.title" to CatalogEntry(
                        "Titre",
                        LocalizationHash.sourceHash("Title"),
                    ),
                    "adventure.description" to CatalogEntry(
                        "Description traduite",
                        LocalizationHash.sourceHash("Description"),
                    ),
                ),
            ),
        )
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
        application.getSharedPreferences("content_language_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        Dispatchers.resetMain()
    }

    @Test
    fun loadsOptionsAndPersistsSelection() = runBlocking {
        val viewModel = AdventureDetailsViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )

        val loaded = withTimeout(5_000) {
            viewModel.state.first {
                !it.isLoading && (it.adventure != null || it.error)
            }
        }
        requireNotNull(loaded.adventure)
        val options = requireNotNull(loaded.languageOptions)
        assertEquals(4, options.options.size)
        assertEquals("Titre", loaded.displayTitle)
        assertEquals("Description traduite", loaded.displayDescription)

        viewModel.selectLanguage(ContentLanguageSelection.Locale("en"))

        val selected = withTimeout(5_000) {
            viewModel.state.first {
                !it.isLanguageUpdating &&
                    it.languageOptions?.selection == ContentLanguageSelection.Locale("en")
            }
        }
        assertEquals(
            ContentLanguageSelection.Locale("en"),
            selected.languageOptions?.selection,
        )
        assertEquals(
            ContentLanguageSelection.Locale("en"),
            ContentLanguagePreferenceStore.get(application, options.questId),
        )
    }

    private fun quest(): Adventure = Adventure(
        title = "Title",
        description = "Description",
        startScene = "start",
        chapters = listOf(
            Chapter(
                id = "ch1",
                title = "Chapter",
                scenes = listOf(
                    Scene(
                        id = "start",
                        text = "Scene",
                        choices = listOf(
                            Choice(
                                id = "c7f3k",
                                text = "Choice",
                                nextScene = "start",
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )

    private fun prefs() =
        application.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
