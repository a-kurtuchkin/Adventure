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
class ReaderContentLocalizationTest {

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
            description = "Description",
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
        ContentLanguagePreferenceStore.set(
            context,
            requireNotNull(QuestStorage.questIdForFile(context, questFile)),
            ContentLanguageSelection.Locale("en"),
        )
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
        context.getSharedPreferences("content_language_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun translatesEachKeyAndFallsBackToSource() {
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
                        LocalizationHash.sourceHash("Scene"),
                    ),
                    "scene.start.choice.c7f3k.text" to CatalogEntry(
                        "Choix",
                        LocalizationHash.sourceHash("Old choice"),
                    ),
                    "tag.sword.display_name" to CatalogEntry(
                        "Épée",
                        LocalizationHash.sourceHash("Sword"),
                    ),
                ),
            ),
        )

        val localized = localizeReaderAdventure(context, questFile, adventure, "en")

        assertEquals("en", localized.languageTag)
        assertEquals(CatalogState.AVAILABLE, localized.catalogState)
        assertEquals("Titre", localized.adventure.title)
        assertEquals("Description", localized.adventure.description)
        assertEquals("Chapter", localized.adventure.chapters.single().title)
        val scene = localized.adventure.chapters.single().scenes.single()
        assertEquals("Scène", scene.text)
        assertEquals("Choix", scene.choices.single().text)
        assertEquals("Death", localized.adventure.deathScene?.text)
        assertEquals("Épée", localized.adventure.tags.single().displayName)
    }

    @Test
    fun headerUsesSelectedCatalogAndFallsBackPerField() {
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
                ),
            ),
        )

        val header = localizeAdventureHeader(context, questFile, adventure)

        assertEquals("Titre", header.title)
        assertEquals("Description", header.description)
        assertEquals("en", header.languageTag)
        assertEquals("ru", header.sourceLocale)
        assertEquals(ContentLanguageOptionStatus.INCOMPLETE, header.catalogStatus)
        assertEquals(1, header.translatedCount)
        assertEquals(7, header.totalCount)
    }

    @Test
    fun headerFollowsGlobalDefaultWhenCardIsNotOverridden() {
        ContentLanguagePreferenceStore.clear(
            context,
            requireNotNull(QuestStorage.questIdForFile(context, questFile)),
        )
        GlobalContentLanguagePreferenceStore.set(
            context,
            ContentLanguageSelection.Locale("en"),
        )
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
                    "adventure.description" to CatalogEntry(
                        "Description traduite",
                        LocalizationHash.sourceHash("Description"),
                    ),
                ),
            ),
        )

        val header = localizeAdventureHeader(context, questFile, adventure)

        assertEquals("Titre", header.title)
        assertEquals("Description traduite", header.description)
        assertEquals("en", header.languageTag)
    }

    @Test
    fun missingAndInvalidCatalogsKeepSourceText() {
        ContentLanguagePreferenceStore.set(
            context,
            requireNotNull(QuestStorage.questIdForFile(context, questFile)),
            ContentLanguageSelection.Locale("de"),
        )
        val missing = localizeReaderAdventure(context, questFile, adventure, "en")
        assertEquals("Title", missing.adventure.title)
        assertEquals("ru", missing.languageTag)

        ContentLanguagePreferenceStore.set(
            context,
            requireNotNull(QuestStorage.questIdForFile(context, questFile)),
            ContentLanguageSelection.Locale("en"),
        )
        assertTrue(QuestStorage.writeCatalogJson(context, questFile, "en", "{"))
        val invalid = localizeReaderAdventure(context, questFile, adventure, "en")

        assertEquals("Title", invalid.adventure.title)
        assertEquals(CatalogState.INVALID, invalid.catalogState)
    }

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
