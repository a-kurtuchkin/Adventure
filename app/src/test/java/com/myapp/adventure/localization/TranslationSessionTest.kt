package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.engine.ir.Chapter
import com.myapp.adventure.engine.ir.Choice
import com.myapp.adventure.engine.ir.ChoiceId
import com.myapp.adventure.engine.ir.DeathScene
import com.myapp.adventure.engine.ir.Scene
import com.myapp.adventure.engine.ir.SceneId
import com.myapp.adventure.engine.ir.TagDefinition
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
class TranslationSessionTest {

    private lateinit var context: Context
    private lateinit var questFile: Uri
    private lateinit var adventure: Adventure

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
        adventure = Adventure(
            title = "Title",
            deathScene = DeathScene(SceneId("death"), "Death"),
            tags = listOf(TagDefinition("sword", "Sword")),
            startScene = SceneId("start"),
            chapters = listOf(
                Chapter(
                    id = "ch1",
                    title = "Chapter",
                    scenes = listOf(
                        Scene(
                            id = SceneId("start"),
                            text = "Scene",
                            choices = listOf(
                                Choice(
                                    id = ChoiceId("c7f3k"),
                                    text = "Choice",
                                    nextScene = SceneId("start"),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )
        LocalizationMetadataStore.create(context, questFile, "ru")
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
    }

    @Test
    fun loadsUnitsInOrderWithStatusesAndContext() {
        LocalizationCatalogStore.save(
            context,
            questFile,
            LocalizationCatalog(
                locale = "en",
                entries = mapOf(
                    "adventure.title" to CatalogEntry(
                        "Titre",
                        LocalizationHash.sourceHash("Title"),
                    ),
                    "scene.start.text" to CatalogEntry(
                        "Scène",
                        LocalizationHash.sourceHash("Old scene"),
                    ),
                    "tag.sword.display_name" to CatalogEntry("Épée", null),
                    "tag.old.display_name" to CatalogEntry("Old", null),
                ),
            ),
        )

        val result = TranslationSessionLoader.load(context, questFile, "en", adventure)
        assertTrue(result is TranslationSessionResult.Ready)
        val session = (result as TranslationSessionResult.Ready).session

        assertEquals("ru", session.sourceLocale)
        assertEquals("en", session.targetLocale)
        assertEquals(CatalogState.AVAILABLE, session.catalogState)
        assertEquals(7, session.units.size)
        assertEquals(
            listOf(
                "adventure.title",
                "chapter.ch1.title",
                "scene.start.text",
                "scene.start.choice.c7f3k.text",
                "death.death.text",
                "tag.sword.display_name",
                "tag.old.display_name",
            ),
            session.units.map { it.id },
        )
        assertEquals(CatalogEntryStatus.CURRENT, session.units[0].status)
        assertEquals(CatalogEntryStatus.MISSING, session.units[1].status)
        assertEquals(CatalogEntryStatus.STALE, session.units[2].status)
        assertEquals(CatalogEntryStatus.UNVERIFIED, session.units[5].status)
        assertEquals(CatalogEntryStatus.ORPHAN, session.units[6].status)
        assertEquals(TranslationUnitKind.CHOICE, session.units[3].context.kind)
        assertEquals("start", session.units[3].context.sceneId)
        assertEquals("c7f3k", session.units[3].context.choiceId)
        assertEquals(6, session.progress.total)
        assertEquals(1, session.progress.current)
        assertEquals(1, session.progress.stale)
        assertEquals(1, session.progress.unverified)
        assertEquals(3, session.progress.missing)
        assertEquals(1, session.progress.orphan)
        assertEquals(16, session.progress.percent)
    }

    @Test
    fun missingCatalogProducesEmptyTargetUnits() {
        val result = TranslationSessionLoader.load(context, questFile, "en", adventure)
        val session = (result as TranslationSessionResult.Ready).session

        assertEquals(CatalogState.MISSING, session.catalogState)
        assertEquals(6, session.units.size)
        assertTrue(session.units.all { it.status == CatalogEntryStatus.MISSING })
        assertEquals(0, session.progress.current)
        assertEquals(6, session.progress.missing)
    }

    @Test
    fun validatesSourceTargetAndCatalog() {
        assertEquals(
            TranslationSessionResult.TargetEqualsSource,
            TranslationSessionLoader.load(context, questFile, "ru", adventure),
        )
        assertTrue(
            TranslationSessionLoader.load(context, questFile, "../en", adventure) is
                TranslationSessionResult.InvalidTarget,
        )

        assertTrue(QuestStorage.writeCatalogJson(context, questFile, "en", "{"))
        assertEquals(
            TranslationSessionResult.InvalidCatalog(CatalogError.MALFORMED_JSON),
            TranslationSessionLoader.load(context, questFile, "en", adventure),
        )
    }

    @Test
    fun missingSourceMetadataRequestsSource() {
        assertTrue(QuestStorage.deleteLocalizationFile(context, questFile))
        assertEquals(
            TranslationSessionResult.SourceRequired,
            TranslationSessionLoader.load(context, questFile, "en", adventure),
        )
    }

    @Test
    fun invalidSourceMetadataIsReported() {
        assertTrue(QuestStorage.writeLocalizationJson(context, questFile, "{}"))
        assertEquals(
            TranslationSessionResult.InvalidSourceMetadata(
                LocalizationMetadataError.MISSING_VERSION,
            ),
            TranslationSessionLoader.load(context, questFile, "en", adventure),
        )
    }

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
