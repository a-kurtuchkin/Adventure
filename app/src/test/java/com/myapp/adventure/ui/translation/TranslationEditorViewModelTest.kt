package com.myapp.adventure.ui.translation

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.google.gson.Gson
import com.myapp.adventure.data.Adventure
import com.myapp.adventure.data.Chapter
import com.myapp.adventure.data.Scene
import com.myapp.adventure.localization.CatalogEntry
import com.myapp.adventure.localization.CatalogEntryStatus
import com.myapp.adventure.localization.CatalogSnapshotResult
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
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranslationEditorViewModelTest {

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
            Gson().toJson(
                Adventure(
                    title = "Title",
                    startScene = "start",
                    chapters = listOf(
                        Chapter(
                            id = "ch1",
                            title = "Chapter",
                            scenes = listOf(
                                Scene(id = "start", text = "Scene"),
                            ),
                        ),
                    ),
                ),
            ),
        )
        LocalizationMetadataStore.create(
            application,
            questFile,
            "ru",
            idsFrozen = true,
        )
        LocalizationCatalogStore.save(
            application,
            questFile,
            com.myapp.adventure.localization.LocalizationCatalog(locale = "en"),
        )
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
        Dispatchers.resetMain()
    }

    @Test
    fun loadsSourceTargetsAndSession() = runBlocking {
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )

        val state = withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.error == null }
        }

        assertEquals("ru", state.sourceLocale)
        assertEquals(true, state.idsFrozen)
        assertEquals(listOf("en"), state.targets)
        assertEquals("en", state.selectedTarget)
        assertNotNull(state.session)
        assertEquals("en", state.session?.targetLocale)
        assertEquals(3, state.session?.progress?.total)
    }

    @Test
    fun editsAndUndoesSelectedUnitWithFlush() = runBlocking {
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )
        withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.session != null }
        }

        viewModel.updateUnitText("Titre")
        val edited = viewModel.state.value
        assertEquals("Titre", edited.selectedUnit?.translationText)
        assertEquals(CatalogEntryStatus.CURRENT, edited.selectedUnit?.status)
        assertEquals(1, edited.session?.progress?.current)
        assertEquals(true, edited.canUndo)
        assertEquals(true, edited.isDirty)

        viewModel.flushEdits()
        val saved = LocalizationCatalogStore.loadSnapshot(
            application,
            questFile,
            "en",
            "ru",
        ) as CatalogSnapshotResult.Loaded
        assertEquals(
            "Titre",
            saved.snapshot.catalog.entries.getValue("adventure.title").text,
        )

        viewModel.undoUnitText()
        assertEquals(CatalogEntryStatus.MISSING, viewModel.state.value.selectedUnit?.status)
        viewModel.flushEdits()
        val afterUndo = LocalizationCatalogStore.loadSnapshot(
            application,
            questFile,
            "en",
            "ru",
        ) as CatalogSnapshotResult.Loaded
        assertEquals(
            false,
            afterUndo.snapshot.catalog.entries.containsKey("adventure.title"),
        )
    }

    @Test
    fun previousAndNextUnitFollowVisibleOrder() = runBlocking {
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )
        withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.session != null }
        }

        assertEquals("adventure.title", viewModel.state.value.selectedUnit?.id)
        viewModel.nextUnit()
        assertEquals("chapter.ch1.title", viewModel.state.value.selectedUnit?.id)
        viewModel.previousUnit()
        assertEquals("adventure.title", viewModel.state.value.selectedUnit?.id)
    }

    @Test
    fun filtersSearchSelectionAndNextUntranslated() = runBlocking {
        LocalizationCatalogStore.save(
            application,
            questFile,
            LocalizationCatalog(
                locale = "en",
                entries = mapOf(
                    "adventure.title" to CatalogEntry(
                        "Title",
                        LocalizationHash.sourceHash("Title"),
                    ),
                    "chapter.ch1.title" to CatalogEntry(
                        "Chapitre",
                        LocalizationHash.sourceHash("Old chapter"),
                    ),
                    "tag.old.display_name" to CatalogEntry("Old", null),
                ),
            ),
        )
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )

        val state = withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.session != null }
        }
        assertEquals(4, state.visibleUnits.size)
        assertEquals("adventure.title", state.selectedUnit?.id)
        assertEquals(true, state.selectedUnit?.isSourceIdentical)
        assertEquals(
            1,
            state.visibleUnits.count { it.status == CatalogEntryStatus.STALE },
        )

        viewModel.setFilter(TranslationUnitFilter.UNTRANSLATED)
        val untranslated = viewModel.state.value
        assertEquals(1, untranslated.visibleUnits.size)
        assertEquals("scene.start.text", untranslated.selectedUnit?.id)

        viewModel.setFilter(TranslationUnitFilter.ALL)
        viewModel.setQuery("chapter")
        assertEquals(1, viewModel.state.value.visibleUnits.size)
        assertEquals(
            "chapter.ch1.title",
            viewModel.state.value.selectedUnit?.id,
        )

        viewModel.setQuery("")
        viewModel.nextUntranslated()
        assertEquals("scene.start.text", viewModel.state.value.selectedUnitId)
    }

    @Test
    fun removesOrphanFromCatalog() = runBlocking {
        LocalizationCatalogStore.save(
            application,
            questFile,
            LocalizationCatalog(
                locale = "en",
                entries = mapOf(
                    "tag.old.display_name" to CatalogEntry("Old", null),
                ),
            ),
        )
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )
        withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.session != null }
        }

        viewModel.removeOrphan("tag.old.display_name")

        withTimeout(5_000) {
            viewModel.state.first {
                !it.isUpdating &&
                    it.session?.units?.none { unit -> unit.id == "tag.old.display_name" } == true
            }
        }
        val snapshot = LocalizationCatalogStore.loadSnapshot(
            application,
            questFile,
            "en",
            "ru",
        ) as CatalogSnapshotResult.Loaded
        assertEquals(false, snapshot.snapshot.catalog.entries.containsKey("tag.old.display_name"))
    }

    @Test
    fun addsLanguageAfterFreeze() = runBlocking {
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )
        withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.error == null }
        }

        viewModel.addTarget("de")

        val state = withTimeout(5_000) {
            viewModel.state.first {
                !it.isUpdating && "de" in it.targets && it.selectedTarget == "de"
            }
        }
        assertEquals(listOf("de", "en"), state.targets)
    }

    @Test
    fun sourceIsRequiredThenCanBeChosen() = runBlocking {
        QuestStorage.deleteLocalizationFile(application, questFile)
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )

        val required = withTimeout(5_000) {
            viewModel.state.first { !it.isLoading }
        }
        assertEquals(true, required.sourceRequired)

        viewModel.setSource("ru")

        val state = withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.sourceLocale == "ru" }
        }
        assertEquals("ru", state.sourceLocale)
    }

    @Test
    fun addLanguageRequiresFrozenIds() = runBlocking {
        LocalizationMetadataStore.updateIdsFrozen(application, questFile, false)
        val viewModel = TranslationEditorViewModel(
            application,
            SavedStateHandle(mapOf("fileUri" to questFile.toString())),
        )
        withTimeout(5_000) {
            viewModel.state.first { !it.isLoading && it.error == null }
        }

        viewModel.addTarget("de")

        assertEquals(
            TranslationEditorMessage.FREEZE_REQUIRED,
            viewModel.state.value.message,
        )
    }

    private fun prefs() =
        application.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
