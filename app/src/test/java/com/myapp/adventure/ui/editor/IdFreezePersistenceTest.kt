package com.myapp.adventure.ui.editor

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.gson.Gson
import com.myapp.adventure.data.Adventure
import com.myapp.adventure.data.Chapter
import com.myapp.adventure.data.Choice
import com.myapp.adventure.data.Scene
import com.myapp.adventure.data.isValidChoiceId
import com.myapp.adventure.data.isValidSceneId
import com.myapp.adventure.localization.LocalizationMetadataResult
import com.myapp.adventure.localization.LocalizationMetadataStore
import com.myapp.adventure.localization.LocalizationMetadataWriteResult
import com.myapp.adventure.projects.EditorProjectSession
import com.myapp.adventure.projects.ProjectRef
import com.myapp.adventure.utils.FakeSafProvider
import com.myapp.adventure.utils.QuestStorage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IdFreezePersistenceTest {

    private lateinit var application: Application
    private lateinit var questFile: Uri

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        val provider = Robolectric.buildContentProvider(FakeSafProvider::class.java)
            .create(FakeSafProvider.AUTHORITY)
            .get()
        prefs().edit()
            .putString("adventure_folder_uri", provider.treeUri.toString())
            .commit()
        val folder = provider.createFolder("quest")
        questFile = provider.createFileIn(folder, QuestStorage.QUEST_FILE)
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
        EditorProjectSession.clear(application)
    }

    @Test
    fun frozenMetadataDisablesMigrationsAndRename() {
        writeLegacyQuest()
        assertTrue(
            LocalizationMetadataStore.create(
                application,
                questFile,
                "en",
                idsFrozen = true,
            ) is LocalizationMetadataWriteResult.Saved,
        )
        val editor = AdventureEditorViewModel(application)

        loadAdventureFromUri(application, editor, questFile, clearDraft = false)

        assertTrue(editor.idsFrozen)
        assertFalse(editor.idsNeedSave)
        assertEquals("Bad Start", editor.scenes.single().id)
        assertEquals("", editor.scenes.single().choices.single().id)
        assertNull(editor.rebuildSceneId(editor.scenes.single().uid))
    }

    @Test
    fun missingMetadataStillMigratesAndRequestsIdSave() {
        writeLegacyQuest()
        val editor = AdventureEditorViewModel(application)

        loadAdventureFromUri(application, editor, questFile, clearDraft = false)

        assertFalse(editor.idsFrozen)
        assertTrue(editor.idsNeedSave)
        assertTrue(isValidSceneId(editor.scenes.single().id))
        assertTrue(isValidChoiceId(editor.scenes.single().choices.single().id))
    }

    @Test
    fun freezeRequiresConsentSaveAndSourceMetadata() {
        writeLegacyQuest()
        setProjectSession()
        val editor = AdventureEditorViewModel(application)
        loadAdventureFromUri(application, editor, questFile, clearDraft = false)
        assertTrue(editor.idsNeedSave)

        assertEquals(
            FreezeIdsResult.ConsentRequired,
            freezeLocalizationIds(application, editor, consent = false),
        )
        assertEquals(
            FreezeIdsResult.SourceRequired,
            freezeLocalizationIds(application, editor, consent = true),
        )
        assertFalse(editor.idsFrozen)
        assertFalse(editor.idsNeedSave)

        assertTrue(
            LocalizationMetadataStore.create(application, questFile, "en") is
                LocalizationMetadataWriteResult.Saved,
        )
        assertEquals(
            LocalizationIdGate.NEEDS_FREEZE,
            localizationIdGate(application, editor),
        )

        assertEquals(
            FreezeIdsResult.Frozen,
            freezeLocalizationIds(application, editor, consent = true),
        )
        assertTrue(editor.idsFrozen)
        assertEquals(
            LocalizationIdGate.READY,
            localizationIdGate(application, editor),
        )
        val metadata = LocalizationMetadataStore.load(application, questFile) as
            LocalizationMetadataResult.Loaded
        assertTrue(metadata.metadata.idsFrozen)
    }

    @Test
    fun malformedMetadataDoesNotBlockReading() {
        writeLegacyQuest()
        assertTrue(QuestStorage.writeLocalizationJson(application, questFile, "{"))
        val editor = AdventureEditorViewModel(application)

        loadAdventureFromUri(application, editor, questFile, clearDraft = false)

        assertFalse(editor.idsFrozen)
        assertTrue(editor.idsNeedSave)
        assertTrue(isValidSceneId(editor.scenes.single().id))
    }

    private fun writeLegacyQuest() {
        val adventure = Adventure(
            title = "Legacy",
            startScene = "Bad Start",
            chapters = listOf(
                Chapter(
                    id = "chapter_1",
                    scenes = listOf(
                        Scene(
                            id = "Bad Start",
                            text = "Start",
                            choices = listOf(
                                Choice(text = "Go", nextScene = "Bad Start"),
                            ),
                        ),
                    ),
                ),
            ),
        )
        assertTrue(
            QuestStorage.writeQuestJson(
                application,
                questFile,
                Gson().toJson(adventure),
            ),
        )
    }

    private fun setProjectSession() {
        EditorProjectSession.setCurrent(
            application,
            ProjectRef(
                id = "project",
                fileUri = questFile.toString(),
                fileName = QuestStorage.QUEST_FILE,
                title = "Legacy",
                author = "",
                modifiedAt = 0L,
            ),
        )
    }

    private fun prefs() =
        application.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
