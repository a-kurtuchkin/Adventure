package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.engine.ir.Chapter
import com.myapp.adventure.engine.ir.Scene
import com.myapp.adventure.engine.ir.SceneId
import com.myapp.adventure.localization.LocalizationMetadataError.MISSING_SOURCE
import com.myapp.adventure.utils.FakeSafProvider
import com.myapp.adventure.utils.QuestStorage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranslationTargetCatalogTest {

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
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
    }

    @Test
    fun createListSelectAndDeleteTarget() {
        val emptyList = TranslationTargetCatalogManager.list(context, questFile)
        assertEquals(
            TargetCatalogListResult.Ready("ru", emptyList()),
            emptyList,
        )

        assertEquals(
            TargetCatalogCreateResult.Created("en"),
            TranslationTargetCatalogManager.create(context, questFile, "en"),
        )
        assertEquals(
            TargetCatalogCreateResult.AlreadyExists,
            TranslationTargetCatalogManager.create(context, questFile, "EN"),
        )
        assertEquals(
            TargetCatalogListResult.Ready("ru", listOf("en")),
            TranslationTargetCatalogManager.list(context, questFile),
        )

        val selected = TranslationTargetCatalogManager.select(
            context,
            questFile,
            "en",
            adventure(),
        )
        assertTrue(selected is TranslationSessionResult.Ready)
        val session = (selected as TranslationSessionResult.Ready).session
        assertEquals("en", session.targetLocale)
        assertEquals(CatalogState.AVAILABLE, session.catalogState)
        assertTrue(session.units.all { it.status == CatalogEntryStatus.MISSING })

        assertEquals(
            TargetCatalogDeleteResult.Deleted("en"),
            TranslationTargetCatalogManager.delete(context, questFile, "en"),
        )
        assertEquals(
            TargetCatalogDeleteResult.Missing,
            TranslationTargetCatalogManager.delete(context, questFile, "en"),
        )
        assertEquals(
            TargetCatalogListResult.Ready("ru", emptyList()),
            TranslationTargetCatalogManager.list(context, questFile),
        )
    }

    @Test
    fun createRequiresFrozenIds() {
        LocalizationMetadataStore.updateIdsFrozen(context, questFile, false)

        assertEquals(
            TargetCatalogCreateResult.FreezeRequired,
            TranslationTargetCatalogManager.create(context, questFile, "en"),
        )
    }

    @Test
    fun rejectsInvalidAndSourceTargetsAndMissingMetadata() {
        assertEquals(
            TargetCatalogCreateResult.TargetEqualsSource,
            TranslationTargetCatalogManager.create(context, questFile, "ru"),
        )
        assertEquals(
            TargetCatalogCreateResult.InvalidTarget("../en"),
            TranslationTargetCatalogManager.create(context, questFile, "../en"),
        )
        assertEquals(
            TargetCatalogDeleteResult.TargetEqualsSource,
            TranslationTargetCatalogManager.delete(context, questFile, "ru"),
        )

        assertTrue(
            QuestStorage.writeLocalizationJson(
                context,
                questFile,
                """{"version":1}""",
            ),
        )
        assertEquals(
            TargetCatalogCreateResult.InvalidSourceMetadata(MISSING_SOURCE),
            TranslationTargetCatalogManager.create(context, questFile, "en"),
        )

        assertTrue(QuestStorage.deleteLocalizationFile(context, questFile))
        assertEquals(
            TargetCatalogCreateResult.SourceRequired,
            TranslationTargetCatalogManager.create(context, questFile, "en"),
        )
    }

    private fun adventure(): Adventure = Adventure(
        title = "Title",
        startScene = SceneId("start"),
        chapters = listOf(
            Chapter(
                id = "ch1",
                title = "Chapter",
                scenes = listOf(Scene(id = SceneId("start"), text = "Scene")),
            ),
        ),
    )

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
