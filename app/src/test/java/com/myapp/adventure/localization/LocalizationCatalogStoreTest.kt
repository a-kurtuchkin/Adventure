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
class LocalizationCatalogStoreTest {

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
    fun saveLoadAndListRoundTrip() {
        val catalog = LocalizationCatalog(
            locale = "pt-br",
            entries = mapOf(
                "adventure.title" to CatalogEntry(
                    text = "Aventura",
                    sourceHash = LocalizationHash.sourceHash("Adventure"),
                ),
            ),
        )

        val saved = LocalizationCatalogStore.save(context, questFile, catalog)
        assertTrue(saved is CatalogWriteResult.Saved)
        assertEquals("pt-BR", (saved as CatalogWriteResult.Saved).catalog.locale)

        val loaded = LocalizationCatalogStore.load(context, questFile, "pt-br", "ru")
        assertTrue(loaded is CatalogLoadResult.Loaded)
        assertEquals(
            "pt-BR",
            (loaded as CatalogLoadResult.Loaded).catalog.locale,
        )
        assertEquals(listOf("pt-BR"), LocalizationCatalogStore.listLocales(context, questFile))
    }

    @Test
    fun missingCatalogAndOverwriteAreSafe() {
        assertEquals(
            CatalogLoadResult.Missing,
            LocalizationCatalogStore.load(context, questFile, "en", "ru"),
        )

        LocalizationCatalogStore.save(
            context,
            questFile,
            LocalizationCatalog(locale = "en", entries = emptyMap()),
        )
        val second = LocalizationCatalogStore.save(
            context,
            questFile,
            LocalizationCatalog(
                locale = "en",
                entries = mapOf(
                    "adventure.title" to CatalogEntry(
                        text = "Adventure",
                        sourceHash = LocalizationHash.sourceHash("Adventure"),
                    ),
                ),
            ),
        )

        assertTrue(second is CatalogWriteResult.Saved)
        val loaded = LocalizationCatalogStore.load(context, questFile, "en", "ru")
        assertEquals(
            1,
            (loaded as CatalogLoadResult.Loaded).catalog.entries.size,
        )
        assertEquals(listOf("en"), LocalizationCatalogStore.listLocales(context, questFile))
    }

    @Test
    fun localeAndSourceValidationAreReported() {
        assertTrue(
            LocalizationCatalogStore.load(context, questFile, "../en", "ru") is
                CatalogLoadResult.Invalid,
        )
        assertTrue(
            LocalizationCatalogStore.save(
                context,
                questFile,
                LocalizationCatalog(locale = "../en"),
            ) is CatalogWriteResult.InvalidLocale,
        )

        LocalizationCatalogStore.save(
            context,
            questFile,
            LocalizationCatalog(locale = "ru"),
        )
        assertEquals(
            CatalogError.SOURCE_LOCALE,
            (LocalizationCatalogStore.load(context, questFile, "ru", "ru") as
                CatalogLoadResult.Invalid).error,
        )
    }

    @Test
    fun conditionalSaveDetectsConflicts() {
        val first = LocalizationCatalog(
            locale = "en",
            entries = mapOf("adventure.title" to CatalogEntry("A")),
        )
        val created = LocalizationCatalogStore.saveIfUnchanged(
            context,
            questFile,
            first,
            expectedContentHash = null,
        )
        assertTrue(created is CatalogSaveResult.Saved)
        val firstSnapshot = (created as CatalogSaveResult.Saved).snapshot
        assertEquals(1, firstSnapshot.catalog.entries.size)

        val second = first.copy(entries = mapOf("adventure.title" to CatalogEntry("B")))
        val updated = LocalizationCatalogStore.saveIfUnchanged(
            context,
            questFile,
            second,
            expectedContentHash = firstSnapshot.contentHash,
        )
        assertTrue(updated is CatalogSaveResult.Saved)
        val secondSnapshot = (updated as CatalogSaveResult.Saved).snapshot

        val stale = LocalizationCatalogStore.saveIfUnchanged(
            context,
            questFile,
            first,
            expectedContentHash = firstSnapshot.contentHash,
        )
        assertEquals(CatalogSaveResult.Conflict, stale)

        val overwriteWithoutBase = LocalizationCatalogStore.saveIfUnchanged(
            context,
            questFile,
            first,
            expectedContentHash = null,
        )
        assertEquals(CatalogSaveResult.Conflict, overwriteWithoutBase)

        val loaded = LocalizationCatalogStore.loadSnapshot(context, questFile, "en", "ru")
        assertEquals(
            secondSnapshot.contentHash,
            (loaded as CatalogSnapshotResult.Loaded).snapshot.contentHash,
        )
    }

    @Test
    fun missingConditionalFileIsConflictWhenBaseHashExpected() {
        assertEquals(
            CatalogSaveResult.Conflict,
            LocalizationCatalogStore.saveIfUnchanged(
                context,
                questFile,
                LocalizationCatalog(locale = "en"),
                expectedContentHash = "sha256:missing",
            ),
        )
    }

    @Test
    fun malformedCatalogIsReportedAndDoesNotBreakTheFolder() {
        assertTrue(
            QuestStorage.writeCatalogJson(context, questFile, "en", "{"),
        )

        assertEquals(
            CatalogError.MALFORMED_JSON,
            (LocalizationCatalogStore.load(context, questFile, "en", "ru") as
                CatalogLoadResult.Invalid).error,
        )
        assertEquals(listOf("en"), LocalizationCatalogStore.listLocales(context, questFile))
        assertTrue(LocalizationCatalogStore.delete(context, questFile, "en"))
        assertFalse(
            LocalizationCatalogStore.load(context, questFile, "en", "ru") is
                CatalogLoadResult.Loaded,
        )
    }

    private fun prefs() =
        context.getSharedPreferences("adventure_prefs", Context.MODE_PRIVATE)
}
