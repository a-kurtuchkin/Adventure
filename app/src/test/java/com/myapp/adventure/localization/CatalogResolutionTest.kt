package com.myapp.adventure.localization

import com.myapp.adventure.engine.i18n.ExtractedString
import com.myapp.adventure.engine.i18n.StringId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogResolutionTest {

    @Test
    fun resolvesPerKeyStatusesAndFallback() {
        val source = listOf(
            ExtractedString(StringId.adventureTitle(), "Title"),
            ExtractedString(StringId.sceneText("start"), "Scene"),
            ExtractedString(StringId.choiceText("start", "c7f3k"), "Choice"),
            ExtractedString(StringId.deathText("death"), "Death"),
            ExtractedString(StringId.tagDisplayName("sword"), "Sword"),
            ExtractedString(StringId.tagDisplayName("missing"), "Missing"),
        )
        val catalog = LocalizationCatalog(
            locale = "en",
            entries = mapOf(
                "adventure.title" to CatalogEntry(
                    text = "Titre",
                    sourceHash = LocalizationHash.sourceHash("Title"),
                ),
                "scene.start.text" to CatalogEntry(
                    text = "Scène",
                    sourceHash = LocalizationHash.sourceHash("Old scene"),
                ),
                "scene.start.choice.c7f3k.text" to CatalogEntry(
                    text = "Choix",
                    sourceHash = null,
                ),
                "death.death.text" to CatalogEntry(
                    text = " ",
                    sourceHash = LocalizationHash.sourceHash("Death"),
                ),
                "tag.old.display_name" to CatalogEntry(
                    text = "Old",
                    sourceHash = LocalizationHash.sourceHash("Old tag"),
                ),
            ),
        )

        val resolution = resolveCatalog(
            source,
            CatalogLoadResult.Loaded(catalog),
        )

        assertEquals(CatalogState.AVAILABLE, resolution.state)
        assertEquals(1, resolution.currentCount)
        assertEquals(
            CatalogEntryStatus.CURRENT,
            resolution.entryFor("adventure.title")?.status,
        )
        assertEquals("Titre", resolution.entryFor("adventure.title")?.readerText)
        assertEquals(
            CatalogEntryStatus.STALE,
            resolution.entryFor("scene.start.text")?.status,
        )
        assertEquals(
            "Scène",
            resolution.entryFor("scene.start.text")?.readerText,
        )
        assertEquals(
            CatalogEntryStatus.UNVERIFIED,
            resolution.entryFor("scene.start.choice.c7f3k.text")?.status,
        )
        assertEquals(
            "Choix",
            resolution.entryFor("scene.start.choice.c7f3k.text")?.readerText,
        )
        assertEquals(
            CatalogEntryStatus.EMPTY,
            resolution.entryFor("death.death.text")?.status,
        )
        assertEquals("Death", resolution.entryFor("death.death.text")?.readerText)
        assertEquals(
            CatalogEntryStatus.MISSING,
            resolution.entryFor("tag.sword.display_name")?.status,
        )
        assertEquals(
            "Sword",
            resolution.entryFor("tag.sword.display_name")?.readerText,
        )
        assertEquals(
            CatalogEntryStatus.MISSING,
            resolution.entryFor("tag.missing.display_name")?.status,
        )
        assertEquals(
            CatalogEntryStatus.ORPHAN,
            resolution.entryFor("tag.old.display_name")?.status,
        )
        assertNull(resolution.entryFor("tag.old.display_name")?.readerText)
    }

    @Test
    fun missingAndInvalidCatalogsFallBackToSource() {
        val source = listOf(ExtractedString(StringId.adventureTitle(), "Title"))

        val missing = resolveCatalog(source, CatalogLoadResult.Missing)
        assertEquals(CatalogState.MISSING, missing.state)
        assertEquals(CatalogEntryStatus.MISSING, missing.entries.single().status)
        assertEquals("Title", missing.entries.single().readerText)
        assertEquals(0, missing.currentCount)

        val invalid = resolveCatalog(
            source,
            CatalogLoadResult.Invalid(CatalogError.MALFORMED_JSON),
        )
        assertEquals(CatalogState.INVALID, invalid.state)
        assertEquals(CatalogEntryStatus.INVALID, invalid.entries.single().status)
        assertEquals("Title", invalid.entries.single().readerText)

        val unsupported = resolveCatalog(
            source,
            CatalogLoadResult.UnsupportedVersion(2),
        )
        assertEquals(CatalogState.UNSUPPORTED_VERSION, unsupported.state)
        assertEquals(CatalogEntryStatus.INVALID, unsupported.entries.single().status)
        assertEquals("Title", unsupported.entries.single().readerText)
    }
}
