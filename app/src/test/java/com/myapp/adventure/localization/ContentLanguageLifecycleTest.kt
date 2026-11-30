package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.utils.FakeSafProvider
import com.myapp.adventure.utils.QuestStorage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContentLanguageLifecycleTest {

    private lateinit var context: Context
    private lateinit var questFile: Uri
    private lateinit var questId: String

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
        questId = requireNotNull(QuestStorage.questIdForFile(context, questFile))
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
        context.getSharedPreferences("content_language_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun addingAndRemovingCatalogChangesAndClearsSelection() {
        ContentLanguagePreferenceStore.set(
            context,
            questId,
            ContentLanguageSelection.Locale("en"),
        )

        val before = resolveStoredContentLanguage(context, questFile, "en")
        assertEquals("ru", before.resolvedTag)
        assertEquals(
            ContentLanguageSelection.SameAsApp,
            ContentLanguagePreferenceStore.get(context, questId),
        )

        TranslationTargetCatalogManager.create(context, questFile, "en")
        ContentLanguagePreferenceStore.set(
            context,
            questId,
            ContentLanguageSelection.Locale("en"),
        )
        val afterCreate = resolveStoredContentLanguage(context, questFile, "en")
        assertEquals("en", afterCreate.resolvedTag)
        assertEquals(
            ContentLanguageSelection.Locale("en"),
            ContentLanguagePreferenceStore.get(context, questId),
        )

        TranslationTargetCatalogManager.delete(context, questFile, "en")
        val afterDelete = resolveStoredContentLanguage(context, questFile, "en")
        assertEquals("ru", afterDelete.resolvedTag)
        assertEquals(
            ContentLanguageSelection.SameAsApp,
            ContentLanguagePreferenceStore.get(context, questId),
        )
    }

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
