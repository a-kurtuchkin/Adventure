package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.engine.ir.Chapter
import com.myapp.adventure.engine.ir.Choice
import com.myapp.adventure.engine.ir.ChoiceId
import com.myapp.adventure.engine.ir.Scene
import com.myapp.adventure.engine.ir.SceneId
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
class ContentLanguageOptionsTest {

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
                    "chapter.ch1.title" to CatalogEntry(
                        "Chapitre",
                        LocalizationHash.sourceHash("Chapter"),
                    ),
                ),
            ),
        )
        QuestStorage.writeCatalogJson(context, questFile, "de", "{")
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
    }

    @Test
    fun optionsContainProgressAndInvalidCatalogMarkers() {
        val options = ContentLanguageOptionsLoader.load(
            context,
            questFile,
            adventure,
            appLocale = "en",
        )

        assertEquals(4, options.total)
        assertEquals(ContentLanguageSelection.Default, options.selection)
        assertEquals("en", options.resolvedTag)
        assertEquals(5, options.options.size)

        val default = options.options.first { it.kind == ContentLanguageOptionKind.DEFAULT }
        assertEquals("en", default.localeTag)
        assertEquals(2, default.current)
        assertEquals(4, default.total)
        assertEquals(ContentLanguageOptionStatus.INCOMPLETE, default.status)

        val same = options.options.first { it.kind == ContentLanguageOptionKind.SAME_AS_APP }
        assertEquals("en", same.localeTag)
        assertEquals(2, same.current)
        assertEquals(4, same.total)
        assertEquals(ContentLanguageOptionStatus.INCOMPLETE, same.status)

        val original = options.options.first { it.kind == ContentLanguageOptionKind.ORIGINAL }
        assertEquals("ru", original.localeTag)
        assertEquals(ContentLanguageOptionStatus.SOURCE, original.status)

        val en = options.options.first {
            it.selection == ContentLanguageSelection.Locale("en")
        }
        assertEquals(ContentLanguageOptionStatus.INCOMPLETE, en.status)

        val de = options.options.first {
            it.selection == ContentLanguageSelection.Locale("de")
        }
        assertEquals(ContentLanguageOptionStatus.INVALID, de.status)
        assertEquals(0, de.current)
    }

    @Test
    fun appLocaleEqualToSourceUsesOriginalContent() {
        val options = ContentLanguageOptionsLoader.load(
            context,
            questFile,
            adventure,
            appLocale = "ru",
        )

        assertEquals("ru", options.resolvedTag)
        val same = options.options.first { it.kind == ContentLanguageOptionKind.SAME_AS_APP }
        assertEquals(ContentLanguageOptionStatus.SOURCE, same.status)
    }

    @Test
    fun deletedCatalogClearsStoredSelection() {
        val questId = QuestStorage.questIdForFile(context, questFile)
        ContentLanguagePreferenceStore.set(
            context,
            requireNotNull(questId),
            ContentLanguageSelection.Locale("fr"),
        )

        val options = ContentLanguageOptionsLoader.load(
            context,
            questFile,
            adventure,
            appLocale = "en",
        )

        assertEquals(ContentLanguageSelection.Default, options.selection)
        assertEquals(
            ContentLanguageSelection.Default,
            ContentLanguagePreferenceStore.get(context, requireNotNull(questId)),
        )
        assertEquals("en", options.resolvedTag)
    }

    @Test
    fun sameAsAppIsUnavailableWithoutAppCatalog() {
        assertTrue(LocalizationCatalogStore.delete(context, questFile, "en"))

        val options = ContentLanguageOptionsLoader.load(
            context,
            questFile,
            adventure,
            appLocale = "en",
        )

        assertFalse(options.sameAsAppAvailable)
        assertEquals(ContentLanguageSelection.Default, options.selection)
        assertEquals("ru", options.resolvedTag)
        val same = options.options.first { it.kind == ContentLanguageOptionKind.SAME_AS_APP }
        assertEquals(ContentLanguageOptionStatus.SOURCE, same.status)
    }

    @Test
    fun missingSourceKeepsSameAsAppUnavailable() {
        assertTrue(QuestStorage.deleteLocalizationFile(context, questFile))

        val options = ContentLanguageOptionsLoader.load(
            context,
            questFile,
            adventure,
            appLocale = "en",
        )

        assertNull(options.sourceLocale)
        assertFalse(options.sameAsAppAvailable)
        assertEquals(ContentLanguageSelection.Default, options.selection)
    }

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
