package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.utils.FakeSafProvider
import com.myapp.adventure.utils.QuestStorage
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalizationMetadataStoreTest {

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
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
    }

    @Test
    fun missingMetadataRequestsSourceWithoutFailing() {
        assertEquals(
            LocalizationMetadataResult.Missing,
            LocalizationMetadataStore.load(context, questFile),
        )
    }

    @Test
    fun createAndLoadRoundTripsSourceAndFreeze() {
        val saved = LocalizationMetadataStore.create(
            context = context,
            questFileUri = questFile,
            sourceLocale = "pt-br",
            idsFrozen = true,
        )
        assertTrue(saved is LocalizationMetadataWriteResult.Saved)
        val metadata = (saved as LocalizationMetadataWriteResult.Saved).metadata
        assertEquals("pt-BR", metadata.sourceLocale)
        assertTrue(metadata.idsFrozen)

        val loaded = LocalizationMetadataStore.load(context, questFile)
        assertTrue(loaded is LocalizationMetadataResult.Loaded)
        assertEquals(metadata, (loaded as LocalizationMetadataResult.Loaded).metadata)
        assertTrue(QuestStorage.localizationFileForQuest(context, questFile) != null)
    }

    @Test
    fun existingMetadataIsNotOverwrittenByCreate() {
        assertTrue(
            LocalizationMetadataStore.create(context, questFile, "en") is
                LocalizationMetadataWriteResult.Saved,
        )

        val second = LocalizationMetadataStore.create(context, questFile, "de")

        assertTrue(second is LocalizationMetadataWriteResult.NotWritable)
        val loaded = LocalizationMetadataStore.load(context, questFile) as
            LocalizationMetadataResult.Loaded
        assertEquals("en", loaded.metadata.sourceLocale)
    }

    @Test
    fun sourceAndFreezeCanBeUpdated() {
        LocalizationMetadataStore.create(context, questFile, "en", idsFrozen = true)

        val sourceResult = LocalizationMetadataStore.updateSource(
            context,
            questFile,
            "de-DE",
        )
        assertTrue(sourceResult is LocalizationMetadataWriteResult.Saved)

        val freezeResult = LocalizationMetadataStore.updateIdsFrozen(
            context,
            questFile,
            false,
        )
        assertTrue(freezeResult is LocalizationMetadataWriteResult.Saved)

        val loaded = LocalizationMetadataStore.load(context, questFile) as
            LocalizationMetadataResult.Loaded
        assertEquals("de-DE", loaded.metadata.sourceLocale)
        assertFalse(loaded.metadata.idsFrozen)
    }

    @Test
    fun invalidSourceDoesNotCreateMetadata() {
        val result = LocalizationMetadataStore.create(
            context,
            questFile,
            "../en",
        )

        assertTrue(result is LocalizationMetadataWriteResult.InvalidSource)
        assertEquals(
            LocalizationMetadataResult.Missing,
            LocalizationMetadataStore.load(context, questFile),
        )
    }

    @Test
    fun malformedAndUnsupportedMetadataAreReadOnly() {
        assertTrue(
            QuestStorage.writeLocalizationJson(context, questFile, "{"),
        )
        assertEquals(
            LocalizationMetadataError.MALFORMED_JSON,
            (LocalizationMetadataStore.load(context, questFile) as
                LocalizationMetadataResult.Invalid).error,
        )
        val update = LocalizationMetadataStore.updateSource(context, questFile, "en")
        assertTrue(update is LocalizationMetadataWriteResult.NotWritable)

        assertTrue(
            QuestStorage.writeLocalizationJson(
                context,
                questFile,
                """{"version":2,"source_locale":"en"}""",
            ),
        )
        assertEquals(
            LocalizationMetadataResult.UnsupportedVersion(2),
            LocalizationMetadataStore.load(context, questFile),
        )
    }

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
