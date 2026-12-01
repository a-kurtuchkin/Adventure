package com.myapp.adventure.ui.editor

import android.app.Application
import android.content.Context
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.google.gson.Gson
import com.myapp.adventure.data.Adventure
import com.myapp.adventure.data.Chapter
import com.myapp.adventure.data.Choice
import com.myapp.adventure.data.EditorChoice
import com.myapp.adventure.data.EditorDraft
import com.myapp.adventure.data.EditorScene
import com.myapp.adventure.data.EditorTemplate
import com.myapp.adventure.data.FileSaveStatus
import com.myapp.adventure.data.Scene
import com.myapp.adventure.data.isValidChoiceId
import com.myapp.adventure.data.isValidSceneId
import com.myapp.adventure.localization.LocalizationMetadataResult
import com.myapp.adventure.localization.LocalizationMetadataStore
import com.myapp.adventure.projects.EditorProjectSession
import com.myapp.adventure.projects.ProjectRef
import com.myapp.adventure.utils.EditorDraftManager
import com.myapp.adventure.utils.FakeSafProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
class EditorChoiceIdSaveTest {

    private lateinit var application: Application
    private lateinit var provider: FakeSafProvider

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        provider = Robolectric.buildContentProvider(FakeSafProvider::class.java)
            .create(FakeSafProvider.AUTHORITY)
            .get()
        prefs().edit()
            .putString("adventure_folder_uri", provider.treeUri.toString())
            .commit()
        EditorProjectSession.clear(application)
        EditorDraftManager.clearDraft(application)
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
        EditorProjectSession.clear(application)
        EditorDraftManager.clearDraft(application)
    }

    @Test
    fun saveAndLoadPreservesChoiceId() {
        val editor = editorWithPersistedChoice()
        val questFile = provider.createFile("quest.json")
        EditorProjectSession.setCurrent(
            application,
            ProjectRef(
                id = "project",
                fileUri = questFile.toString(),
                fileName = "quest.json",
                title = "Choice ID",
                author = "",
                modifiedAt = 0L,
            ),
        )

        assertTrue(saveAdventureToFile(application, editor))
        assertFalse(editor.idsNeedSave)
        assertFalse(editor.idsFrozen)

        val saved = requireNotNull(EditorProjectSession.current(application))
        val loaded = AdventureEditorViewModel(application)
        loadAdventureFromUri(
            context = application,
            viewModel = loaded,
            uri = saved.fileUri.toUri(),
            clearDraft = false,
        )

        assertFalse(loaded.idsNeedSave)
        assertEquals("c7f3k", loaded.scenes.single().choices.single().id)
    }

    @Test
    fun sourceLanguagePersistsWithSavedQuest() {
        val editor = editorWithPersistedChoice()
        val folder = provider.createFolder("source-quest")
        val questFile = provider.createFileIn(folder, "quest.json")
        EditorProjectSession.setCurrent(
            application,
            ProjectRef(
                id = "project-source",
                fileUri = questFile.toString(),
                fileName = "quest.json",
                title = "Source",
                author = "",
                modifiedAt = 0L,
            ),
        )
        editor.setSourceLocale("ru")

        assertTrue(saveAdventureToFile(application, editor))
        val metadata = LocalizationMetadataStore.load(application, questFile) as
            LocalizationMetadataResult.Loaded
        assertEquals("ru", metadata.metadata.sourceLocale)

        val loaded = AdventureEditorViewModel(application)
        loadAdventureFromUri(
            context = application,
            viewModel = loaded,
            uri = questFile,
            clearDraft = false,
        )
        assertEquals("ru", loaded.sourceLocale)
    }

    @Test
    fun irBuildUsesPersistedChoiceId() {
        val (adventure, errors) = editorWithPersistedChoice().buildIrAdventure()

        assertTrue("unexpected parse errors: $errors", errors.isEmpty())
        assertEquals(
            "c7f3k",
            adventure.chapters
                .flatMap { it.scenes }
                .flatMap { it.choices }
                .single()
                .id
                .value,
        )
    }

    @Test
    fun legacyChoicesGetStableIdsAcrossSaveAndLoad() {
        val legacy = Adventure(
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
                                Choice(text = "A", nextScene = "Bad Start"),
                                Choice(text = "B", nextScene = "Bad Start"),
                            ),
                        ),
                    ),
                ),
            ),
        )
        val questFile = provider.createFile("quest.json")
        writeQuestFile(questFile.toString(), Gson().toJson(legacy))
        EditorProjectSession.setCurrent(
            application,
            ProjectRef(
                id = "project",
                fileUri = questFile.toString(),
                fileName = "quest.json",
                title = "Legacy",
                author = "",
                modifiedAt = 0L,
            ),
        )

        val loaded = AdventureEditorViewModel(application)
        loadAdventureFromUri(
            context = application,
            viewModel = loaded,
            uri = questFile,
            clearDraft = false,
        )
        assertTrue(loaded.idsNeedSave)
        assertFalse(loaded.idsFrozen)
        assertFalse(loaded.uiState.value.hasUnsavedChanges)
        assertEquals(FileSaveStatus.CLEAN, loaded.uiState.value.fileStatus)
        assertTrue(isValidSceneId(loaded.scenes.single().id))
        val migratedIds = loaded.scenes.single().choices.map { it.id }
        assertEquals(2, migratedIds.toSet().size)
        assertTrue(migratedIds.all(::isValidChoiceId))
        assertEquals(
            loaded.scenes.single().id,
            loaded.scenes.single().choices.first().nextSceneId,
        )

        assertTrue(saveAdventureToFile(application, loaded))
        assertFalse(loaded.idsNeedSave)

        val reloaded = AdventureEditorViewModel(application)
        loadAdventureFromUri(
            context = application,
            viewModel = reloaded,
            uri = requireNotNull(EditorProjectSession.current(application))
                .fileUri
                .toUri(),
            clearDraft = false,
        )
        assertFalse(reloaded.idsNeedSave)
        assertEquals(loaded.scenes.single().id, reloaded.scenes.single().id)
        assertEquals(migratedIds, reloaded.scenes.single().choices.map { it.id })
    }

    @Test
    fun newChoicesAndTemplatesGetUniqueIdsAndSurviveReorder() {
        val editor = AdventureEditorViewModel(application)
        val scene = EditorScene(uid = "scene-uid", id = "start", title = "Start")
        editor.scenes.add(scene)

        val first = requireNotNull(editor.addChoiceToScene(scene.uid))
        val second = requireNotNull(editor.addChoiceToScene(scene.uid))
        val firstId = first.id
        val secondId = second.id

        assertTrue(isValidChoiceId(firstId))
        assertTrue(isValidChoiceId(secondId))
        assertNotEquals(firstId, secondId)

        editor.updateChoiceText(scene.uid, first.uid, "Changed text")
        assertEquals(firstId, first.id)

        scene.choices.reverse()
        assertEquals(firstId, scene.choices[1].id)
        assertEquals(secondId, scene.choices[0].id)

        editor.templates.add(
            EditorTemplate(
                id = "tpl",
                text = "From template",
                nextSceneId = "start",
            ),
        )
        assertTrue(editor.addChoiceFromTemplate(scene.uid, "tpl", emptyMap()))
        val templateChoice = scene.choices.last()
        assertTrue(isValidChoiceId(templateChoice.id))
        assertEquals(3, scene.choices.map { it.id }.toSet().size)
    }

    @Test
    fun rebuildBeforeFreezeUpdatesReferencesAndKeepsChoiceIds() {
        val editor = AdventureEditorViewModel(application)
        val start = editor.addSceneWithTitle("Start")
        val target = editor.addSceneWithTitle("Target")
        val choice = EditorChoice(
            id = "c7f3k",
            text = "Go",
            nextSceneId = start.id,
        )
        target.choices.add(choice)

        editor.updateSceneTitle(start.uid, "New Start")
        val rebuilt = requireNotNull(editor.rebuildSceneId(start.uid))

        assertEquals("new_start", rebuilt.newId)
        assertEquals("new_start", choice.nextSceneId)
        assertEquals("c7f3k", choice.id)
    }

    @Test
    fun legacyDraftGetsIdsAndSetsNeedSave() {
        val editor = AdventureEditorViewModel(application)
        val draft = EditorDraft(
            title = "Draft",
            scenes = listOf(
                EditorScene(
                    id = "Bad Id",
                    title = "Bad Id",
                    choices = mutableListOf(EditorChoice(id = "")),
                ),
            ),
        )

        applyDraft(application, editor, draft)

        assertTrue(editor.idsNeedSave)
        assertFalse(editor.idsFrozen)
        assertTrue(isValidSceneId(editor.scenes.single().id))
        assertTrue(isValidChoiceId(editor.scenes.single().choices.single().id))
    }

    @Test
    fun compoundConditionsDoNotCreateTags() {
        val editor = AdventureEditorViewModel(application)
        editor.title = "Tags"
        editor.scenes.add(
            EditorScene(
                uid = "scene-uid",
                id = "start",
                idIsAuto = false,
                title = "Start",
                choices = mutableListOf(
                    EditorChoice(
                        uid = "simple",
                        id = "c0001",
                        text = "A",
                        nextSceneId = "start",
                        conditionTag = "has_quest_started",
                    ),
                    EditorChoice(
                        uid = "negated",
                        id = "c0002",
                        text = "B",
                        nextSceneId = "start",
                        conditionTag = "!has_quest_completed",
                    ),
                    EditorChoice(
                        uid = "compound",
                        id = "c0003",
                        text = "C",
                        nextSceneId = "start",
                        conditionTag = "has_compound_flag && has_other_flag",
                    ),
                    EditorChoice(
                        uid = "alternative",
                        id = "c0004",
                        text = "D",
                        nextSceneId = "start",
                        conditionTag = "has_other_flag || has_quest_started",
                    ),
                ),
            ),
        )

        val adventure = editor.buildAdventure()

        assertEquals(
            listOf("quest_started", "quest_completed"),
            adventure.tags.orEmpty().map { it.name },
        )
    }

    @Test
    fun frozenIdsRejectRenameUntilExplicitlySet() {
        val editor = AdventureEditorViewModel(application)
        val scene = EditorScene(id = "", idIsAuto = true, title = "Start")
        editor.scenes.add(scene)

        editor.freezeAllPendingIds()
        assertFalse(editor.idsFrozen)
        assertFalse(scene.idIsAuto)
        val frozenSceneId = scene.id
        editor.updateSceneTitle(scene.uid, "Renamed")
        assertTrue(editor.previewRebuiltId(scene.uid) != null)

        editor.setIdsFrozen(true)

        assertNull(editor.previewRebuiltId(scene.uid))
        assertNull(editor.rebuildSceneId(scene.uid))
        assertFalse(editor.freezeSceneId(scene.uid))
        assertEquals(frozenSceneId, scene.id)
    }

    @Test
    fun generatedSceneIdsAreSafeAndUntitledSaveFreezesIds() {
        val editor = AdventureEditorViewModel(application)
        val unsafe = editor.generateSceneId("123 Start!", emptySet())
        assertTrue(isValidSceneId(unsafe))

        editor.scenes.add(EditorScene(title = "", id = "", idIsAuto = true))
        editor.scenes.add(
            EditorScene(
                id = "start",
                idIsAuto = false,
                title = "Start",
                choices = mutableListOf(
                    EditorChoice(id = ""),
                    EditorChoice(id = "legacy"),
                ),
            ),
        )

        editor.freezeAllPendingIds()

        assertTrue(isValidSceneId(editor.scenes[0].id))
        val frozenSceneId = editor.scenes[1].id
        editor.updateSceneTitle(editor.scenes[1].uid, "Renamed after freeze")
        assertEquals(frozenSceneId, editor.scenes[1].id)
        val choices = editor.scenes[1].choices
        assertTrue(choices.all { isValidChoiceId(it.id) })
        assertEquals(2, choices.map { it.id }.toSet().size)
    }

    private fun writeQuestFile(uri: String, json: String) {
        application.contentResolver.openOutputStream(uri.toUri(), "wt")?.use {
            it.write(json.toByteArray())
        }
    }

    private fun editorWithPersistedChoice(): AdventureEditorViewModel =
        AdventureEditorViewModel(application).apply {
            title = "Choice ID"
            scenes.add(
                EditorScene(
                    uid = "scene-uid",
                    id = "start",
                    idIsAuto = false,
                    title = "Start",
                    text = "Start text",
                    choices = mutableListOf(
                        EditorChoice(
                            uid = "choice-uid",
                            id = "c7f3k",
                            text = "Go",
                            nextSceneId = "start",
                        ),
                    ),
                ),
            )
        }

    private fun prefs() =
        application.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
