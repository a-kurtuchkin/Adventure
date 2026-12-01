package com.myapp.adventure.localization

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContentLanguageTest {

    @Test
    fun sameAsAppUsesCatalogOrSource() {
        assertEquals(
            "en",
            resolveContentLanguage(
                ContentLanguageSelection.SameAsApp,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en", "de"),
            ).resolvedTag,
        )
        assertEquals(
            "ru",
            resolveContentLanguage(
                ContentLanguageSelection.SameAsApp,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("de"),
            ).resolvedTag,
        )
        assertEquals(
            "ru",
            resolveContentLanguage(
                ContentLanguageSelection.SameAsApp,
                appLocale = "ru",
                sourceLocale = "ru",
                catalogLocales = listOf("en"),
            ).resolvedTag,
        )
        assertNull(
            resolveContentLanguage(
                ContentLanguageSelection.SameAsApp,
                appLocale = "en",
                sourceLocale = null,
                catalogLocales = listOf("en"),
            ).resolvedTag,
        )
    }

    @Test
    fun originalAndCatalogSelectionsResolve() {
        assertEquals(
            "ru",
            resolveContentLanguage(
                ContentLanguageSelection.Original,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en"),
            ).resolvedTag,
        )
        assertEquals(
            "de",
            resolveContentLanguage(
                ContentLanguageSelection.Locale("de"),
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en", "de"),
            ).resolvedTag,
        )
    }

    @Test
    fun deletedCatalogFallsBackAndRequestsClear() {
        val result = resolveContentLanguage(
            ContentLanguageSelection.Locale("de"),
            appLocale = "en",
            sourceLocale = "ru",
            catalogLocales = listOf("en"),
        )

        assertEquals("en", result.resolvedTag)
        assertTrue(result.clearStoredSelection)
    }

    @Test
    fun preferenceStoreRoundTripsAndCanonicalizes() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val questId = "folder-1"

        ContentLanguagePreferenceStore.set(
            context,
            questId,
            ContentLanguageSelection.Locale("pt-br"),
        )
        assertEquals(
            ContentLanguageSelection.Locale("pt-BR"),
            ContentLanguagePreferenceStore.get(context, questId),
        )

        ContentLanguagePreferenceStore.set(
            context,
            questId,
            ContentLanguageSelection.Original,
        )
        assertEquals(
            ContentLanguageSelection.Original,
            ContentLanguagePreferenceStore.get(context, questId),
        )

        ContentLanguagePreferenceStore.set(
            context,
            questId,
            ContentLanguageSelection.SameAsApp,
        )
        assertEquals(
            ContentLanguageSelection.SameAsApp,
            ContentLanguagePreferenceStore.get(context, questId),
        )
    }

    @Test
    fun sourceAndDeletedTagsAreNotStoredAsLocale() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val questId = "folder-2"

        ContentLanguagePreferenceStore.set(
            context,
            questId,
            ContentLanguageSelection.Locale("ru"),
        )
        val result = resolveContentLanguage(
            ContentLanguageSelection.Locale("ru"),
            appLocale = "en",
            sourceLocale = "ru",
            catalogLocales = listOf("en"),
        )

        assertEquals("en", result.resolvedTag)
        assertTrue(result.clearStoredSelection)
        ContentLanguagePreferenceStore.clear(context, questId)
        assertEquals(
            ContentLanguageSelection.Default,
            ContentLanguagePreferenceStore.get(context, questId),
        )
    }

    @Test
    fun defaultSelectionFollowsGlobalThenAppThenSource() {
        assertEquals(
            "de",
            resolveContentLanguage(
                ContentLanguageSelection.Default,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en", "de"),
                globalSelection = ContentLanguageSelection.Locale("de"),
            ).resolvedTag,
        )
        assertEquals(
            "en",
            resolveContentLanguage(
                ContentLanguageSelection.Default,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en"),
                globalSelection = ContentLanguageSelection.Locale("de"),
            ).resolvedTag,
        )
        assertEquals(
            "ru",
            resolveContentLanguage(
                ContentLanguageSelection.Default,
                appLocale = "fr",
                sourceLocale = "ru",
                catalogLocales = listOf("en"),
                globalSelection = ContentLanguageSelection.Locale("de"),
            ).resolvedTag,
        )
        assertEquals(
            "ru",
            resolveContentLanguage(
                ContentLanguageSelection.Default,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en"),
                globalSelection = ContentLanguageSelection.Original,
            ).resolvedTag,
        )
    }

    @Test
    fun cardSelectionOverridesGlobal() {
        assertEquals(
            "en",
            resolveContentLanguage(
                ContentLanguageSelection.SameAsApp,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en", "de"),
                globalSelection = ContentLanguageSelection.Locale("de"),
            ).resolvedTag,
        )
        assertEquals(
            "ru",
            resolveContentLanguage(
                ContentLanguageSelection.Original,
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en", "de"),
                globalSelection = ContentLanguageSelection.Locale("de"),
            ).resolvedTag,
        )
        assertEquals(
            "en",
            resolveContentLanguage(
                ContentLanguageSelection.Locale("en"),
                appLocale = "en",
                sourceLocale = "ru",
                catalogLocales = listOf("en", "de"),
                globalSelection = ContentLanguageSelection.Locale("de"),
            ).resolvedTag,
        )
    }

    @Test
    fun missingCardCatalogFallsBackToGlobalAndClearsOverride() {
        val result = resolveContentLanguage(
            ContentLanguageSelection.Locale("de"),
            appLocale = "en",
            sourceLocale = "ru",
            catalogLocales = listOf("en", "fr"),
            globalSelection = ContentLanguageSelection.Locale("fr"),
        )

        assertEquals("fr", result.resolvedTag)
        assertTrue(result.clearStoredSelection)
    }

    @Test
    fun globalPreferenceStoreRoundTrips() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        GlobalContentLanguagePreferenceStore.clear(context)

        GlobalContentLanguagePreferenceStore.set(
            context,
            ContentLanguageSelection.Locale("de"),
        )
        assertEquals(
            ContentLanguageSelection.Locale("de"),
            GlobalContentLanguagePreferenceStore.get(context),
        )

        GlobalContentLanguagePreferenceStore.set(context, ContentLanguageSelection.Original)
        assertEquals(
            ContentLanguageSelection.Original,
            GlobalContentLanguagePreferenceStore.get(context),
        )

        GlobalContentLanguagePreferenceStore.set(context, ContentLanguageSelection.SameAsApp)
        assertEquals(
            ContentLanguageSelection.SameAsApp,
            GlobalContentLanguagePreferenceStore.get(context),
        )
    }

    @Test
    fun labelUsesDisplayName() {
        val label = contentLanguageLabel("ru", Locale.ENGLISH)
        assertTrue(!label.isNullOrBlank())
        assertTrue(label != "ru")
    }
}
