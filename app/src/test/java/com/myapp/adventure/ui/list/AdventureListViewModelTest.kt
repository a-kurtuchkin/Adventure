package com.myapp.adventure.ui.list

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.localization.CatalogEntry
import com.myapp.adventure.localization.ContentLanguageCatalogDiscovery
import com.myapp.adventure.localization.ContentLanguageOptionStatus
import com.myapp.adventure.localization.ContentLanguagePreferenceStore
import com.myapp.adventure.localization.ContentLanguageSelection
import com.myapp.adventure.localization.GlobalContentLanguagePreferenceStore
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
class AdventureListViewModelTest {

    private lateinit var application: Application
    private lateinit var questFile: Uri

    private val questJson = """
        {
          "version": 5,
          "title": "Title",
          "description": "Description",
          "start_scene": "s1",
          "chapters": [
            {
              "id": "c1",
              "title": "Chapter",
              "scenes": [{"id": "s1", "text": "Scene"}]
            }
          ]
        }
    """.trimIndent()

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
        val adventures = provider.createFolderAtRootPath(QuestStorage.ADVENTURES_DIR)
        val folder = provider.createFolderIn(adventures, "Test")
        questFile = provider.createFileIn(folder, QuestStorage.QUEST_FILE)
        application.contentResolver.openOutputStream(questFile)?.use { stream ->
            stream.write(questJson.toByteArray(Charsets.UTF_8))
        }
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
    fun listUsesGlobalLanguageAndCardOverride() = runBlocking {
        val viewModel = AdventureListViewModel(application)
        val initial = withTimeout(5_000) {
            viewModel.uiState.first { !it.isLoading && it.items.isNotEmpty() }
        }
        assertEquals("Titre", initial.items.single().displayTitle)
        assertEquals("Description traduite", initial.items.single().displayDescription)
        assertEquals("ru", initial.items.single().sourceLocale)
        assertEquals("en", initial.items.single().contentLanguageTag)
        assertEquals(ContentLanguageOptionStatus.INCOMPLETE, initial.items.single().catalogStatus)
        assertEquals(2, initial.items.single().translatedCount)
        assertEquals(4, initial.items.single().totalCount)

        GlobalContentLanguagePreferenceStore.set(
            application,
            ContentLanguageSelection.Original,
        )
        viewModel.loadAdventures()
        val original = withTimeout(5_000) {
            viewModel.uiState.first {
                !it.isLoading && it.items.singleOrNull()?.displayTitle == "Title"
            }
        }
        assertEquals("Description", original.items.single().displayDescription)
        assertEquals("ru", original.items.single().sourceLocale)
        assertEquals("ru", original.items.single().contentLanguageTag)
        assertEquals(ContentLanguageOptionStatus.SOURCE, original.items.single().catalogStatus)

        val questId = requireNotNull(QuestStorage.questIdForFile(application, questFile))
        ContentLanguagePreferenceStore.set(
            application,
            questId,
            ContentLanguageSelection.Locale("en"),
        )
        viewModel.loadAdventures()
        val overridden = withTimeout(5_000) {
            viewModel.uiState.first {
                !it.isLoading && it.items.singleOrNull()?.displayTitle == "Titre"
            }
        }
        assertEquals("Description traduite", overridden.items.single().displayDescription)
        assertEquals(
            listOf("en"),
            ContentLanguageCatalogDiscovery.discoverLocales(application),
        )
    }

    private fun prefs() =
        application.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
