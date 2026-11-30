package com.myapp.adventure.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationCatalogTest {

    @Test
    fun sourceHashNormalizesLineEndingsAndOuterWhitespace() {
        assertEquals(
            LocalizationHash.sourceHash("line one\nline two"),
            LocalizationHash.sourceHash("  line one\r\nline two  "),
        )
        val hash = LocalizationHash.sourceHash("Forest")
        assertTrue(hash.startsWith("sha256:"))
        assertEquals(71, hash.length)
        assertTrue(LocalizationHash.isValidHash(hash))
        assertFalse(LocalizationHash.isValidHash("sha256:ABC"))
    }

    @Test
    fun catalogRoundTripsAndSortsKeys() {
        val sourceHash = LocalizationHash.sourceHash("The forest")
        val catalog = LocalizationCatalog(
            locale = "en",
            entries = linkedMapOf(
                "scene.forest.text" to CatalogEntry("The wood", sourceHash),
                "adventure.title" to CatalogEntry("Aventure", null),
            ),
        )

        val json = LocalizationCatalogJson.encode(catalog)
        assertTrue(
            json.indexOf("\"adventure.title\"") <
                json.indexOf("\"scene.forest.text\""),
        )
        assertTrue(json.contains("\"source_hash\""))

        val loaded = LocalizationCatalogJson.decode(json, "en", "ru")
        assertTrue(loaded is CatalogLoadResult.Loaded)
        assertEquals(catalog, (loaded as CatalogLoadResult.Loaded).catalog)
    }

    @Test
    fun missingHashAndEmptyTextAreRetained() {
        val result = LocalizationCatalogJson.decode(
            """{"version":1,"locale":"en","entries":{"scene.s.text":{"text":"  "}}}""",
            "en",
            "ru",
        )

        val entry = (result as CatalogLoadResult.Loaded).catalog.entries.getValue("scene.s.text")
        assertEquals("  ", entry.text)
        assertEquals(null, entry.sourceHash)
    }

    @Test
    fun malformedAndUnsupportedCatalogsAreDiagnosed() {
        invalid("", CatalogError.MALFORMED_JSON)
        assertEquals(
            CatalogLoadResult.UnsupportedVersion(2),
            LocalizationCatalogJson.decode(
                """{"version":2,"locale":"en","entries":{}}""",
                "en",
                "ru",
            ),
        )
        invalid("""{"locale":"en","entries":{}}""", CatalogError.MISSING_VERSION)
        invalid(
            """{"version":"1","locale":"en","entries":{}}""",
            CatalogError.INVALID_VERSION,
        )
        invalid("""{"version":1,"entries":{}}""", CatalogError.MISSING_LOCALE)
        invalid(
            """{"version":1,"locale":"en","entries":{}}""",
            CatalogError.LOCALE_MISMATCH,
            expectedLocale = "de",
        )
    }

    @Test
    fun invalidKeysAndEntriesAreRejected() {
        invalid(
            """{"version":1,"locale":"en","entries":{"hud.health":{"text":"HP"}}}""",
            CatalogError.INVALID_KEY,
        )
        invalid(
            """{"version":1,"locale":"en","entries":{"adventure.title":{"text":1}}}""",
            CatalogError.INVALID_TEXT,
        )
        invalid(
            """{"version":1,"locale":"en","entries":{"adventure.title":{}}}""",
            CatalogError.MISSING_TEXT,
        )
        invalid(
            """{"version":1,"locale":"en","entries":{"adventure.title":{"text":"A","source_hash":"md5:abc"}}}""",
            CatalogError.INVALID_HASH,
        )
        invalid(
            """{"version":1,"locale":"en","entries":{"adventure.title":{"text":"A"},"adventure.title":{"text":"B"}}}""",
            CatalogError.DUPLICATE_KEY,
        )
    }

    @Test
    fun sourceLocaleCannotBeTheTargetLocale() {
        invalid(
            """{"version":1,"locale":"en","entries":{}}""",
            CatalogError.SOURCE_LOCALE,
            sourceLocale = "en",
        )
    }

    private fun invalid(
        json: String,
        expected: CatalogError,
        expectedLocale: String = "en",
        sourceLocale: String = "ru",
    ) {
        val result = LocalizationCatalogJson.decode(json, expectedLocale, sourceLocale)
        assertTrue(result is CatalogLoadResult.Invalid)
        assertEquals(expected, (result as CatalogLoadResult.Invalid).error)
    }
}
