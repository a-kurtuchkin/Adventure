package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.utils.FakeSafProvider
import com.myapp.adventure.utils.QuestStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranslationCatalogEditorTest {

    private lateinit var context: Context
    private lateinit var questFile: Uri

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val provider = Robolectric.buildContentProvider(FakeSafProvider::class.java)
            .create(FakeSafProvider.AUTHORITY)
            .get()
        prefs().edit()
            .putString("adventure_folder_uri", provider.treeUri.toString())
            .commit()
        val folder = provider.createFolder("quest")
        questFile = provider.createFileIn(folder, QuestStorage.QUEST_FILE)
        LocalizationMetadataStore.create(
            context,
            questFile,
            "ru",
            idsFrozen = true,
        )
        LocalizationCatalogStore.save(
            context,
            questFile,
            LocalizationCatalog(locale = "en"),
        )
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
    }

    @Test
    fun autosaveIsDebouncedAndFlushesChanges() = runTest {
        val editor = editor(scope = this)
        editor.load()
        editor.updateTranslation(
            "adventure.title",
            "Titre",
            LocalizationHash.sourceHash("Title"),
        )
        assertTrue(editor.state.value.dirty)

        advanceTimeBy(699)
        runCurrent()
        assertTrue(editor.state.value.dirty)

        advanceTimeBy(1)
        runCurrent()

        assertFalse(editor.state.value.dirty)
        val snapshot = LocalizationCatalogStore.loadSnapshot(
            context,
            questFile,
            "en",
            "ru",
        ) as CatalogSnapshotResult.Loaded
        assertEquals("Titre", snapshot.snapshot.catalog.entries.getValue("adventure.title").text)
        assertEquals(snapshot.snapshot.contentHash, editor.state.value.contentHash)
    }

    @Test
    fun flushSavesImmediatelyForBlurOrBack() = runTest {
        val editor = editor(scope = this)
        editor.load()
        editor.updateTranslation("adventure.title", "Titre", null)

        val result = editor.flush()

        assertTrue(result is TranslationEditorSaveResult.Saved)
        assertFalse(editor.state.value.dirty)
        assertFalse(editor.state.value.conflict)
    }

    @Test
    fun conflictRequiresReloadOrOverwrite() = runTest {
        val editor = editor(scope = this)
        editor.load()
        LocalizationCatalogStore.save(
            context,
            questFile,
            LocalizationCatalog(
                locale = "en",
                entries = mapOf("adventure.title" to CatalogEntry("External")),
            ),
        )
        editor.updateTranslation("adventure.title", "Mine", null)

        val conflict = editor.flush()

        assertEquals(TranslationEditorSaveResult.Conflict, conflict)
        assertTrue(editor.state.value.conflict)
        assertTrue(editor.state.value.dirty)

        editor.reload()
        assertFalse(editor.state.value.dirty)
        assertEquals(
            "External",
            editor.state.value.catalog?.entries?.getValue("adventure.title")?.text,
        )

        editor.updateTranslation("adventure.title", "Mine", null)
        val overwritten = editor.overwrite()
        assertTrue(overwritten is TranslationEditorSaveResult.Saved)
        val snapshot = LocalizationCatalogStore.loadSnapshot(
            context,
            questFile,
            "en",
            "ru",
        ) as CatalogSnapshotResult.Loaded
        assertEquals("Mine", snapshot.snapshot.catalog.entries.getValue("adventure.title").text)
    }

    @Test
    fun flushWithoutChangesIsNoOp() = runTest {
        val editor = editor(scope = this)
        editor.load()

        assertEquals(
            TranslationEditorSaveResult.NoChanges,
            editor.flush(),
        )
    }

    @Test
    fun repeatedEditsDebounceToLatestValue() = runTest {
        val editor = editor(scope = this)
        editor.load()
        editor.updateTranslation("adventure.title", "First", null)
        advanceTimeBy(300)
        editor.updateTranslation("adventure.title", "Second", null)
        advanceTimeBy(700)
        runCurrent()

        val snapshot = LocalizationCatalogStore.loadSnapshot(
            context,
            questFile,
            "en",
            "ru",
        ) as CatalogSnapshotResult.Loaded
        assertEquals(
            "Second",
            snapshot.snapshot.catalog.entries.getValue("adventure.title").text,
        )
    }

    @Test
    fun externalDeleteConflictsAndReloadReportsMissing() = runTest {
        val editor = editor(scope = this)
        editor.load()
        assertTrue(LocalizationCatalogStore.delete(context, questFile, "en"))
        editor.updateTranslation("adventure.title", "Mine", null)

        assertEquals(TranslationEditorSaveResult.Conflict, editor.flush())
        assertEquals(CatalogSnapshotResult.Missing, editor.reload())
        assertEquals(null, editor.state.value.catalog)
    }

    private fun editor(scope: kotlinx.coroutines.CoroutineScope) =
        TranslationCatalogEditor(
            context = context,
            questFileUri = questFile,
            sourceLocale = "ru",
            targetLocale = "en",
            scope = scope,
        )

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
