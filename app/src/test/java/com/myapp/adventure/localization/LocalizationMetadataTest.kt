package com.myapp.adventure.localization

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationMetadataTest {

    @Test
    fun metadataRoundTripsWithCanonicalSourceAndFreezeFlag() {
        val metadata = requireNotNull(
            LocalizationMetadata.create("pt-br", idsFrozen = true),
        )
        val json = LocalizationMetadataJson.encode(metadata)

        assertTrue(json.contains("\"source_locale\": \"pt-BR\""))
        assertTrue(json.contains("\"ids_frozen\": true"))
        val decoded = LocalizationMetadataJson.decode(json)
        assertTrue(decoded is LocalizationMetadataResult.Loaded)
        assertEquals(metadata, (decoded as LocalizationMetadataResult.Loaded).metadata)
    }

    @Test
    fun defaultFreezeFlagIsOmittedAndDecodedAsFalse() {
        val metadata = requireNotNull(LocalizationMetadata.create("en"))
        val json = LocalizationMetadataJson.encode(metadata)

        assertFalse(json.contains("ids_frozen"))
        val decoded = LocalizationMetadataJson.decode(
            """{"version":1,"source_locale":"en-US"}""",
        )
        assertTrue(decoded is LocalizationMetadataResult.Loaded)
        val loaded = (decoded as LocalizationMetadataResult.Loaded).metadata
        assertEquals("en-US", loaded.sourceLocale)
        assertFalse(loaded.idsFrozen)
    }

    @Test
    fun missingAndMalformedMetadataAreDiagnosed() {
        assertEquals(
            LocalizationMetadataError.MALFORMED_JSON,
            (LocalizationMetadataJson.decode("{") as LocalizationMetadataResult.Invalid).error,
        )
        assertEquals(
            LocalizationMetadataError.MISSING_VERSION,
            (LocalizationMetadataJson.decode("""{"source_locale":"en"}""") as
                LocalizationMetadataResult.Invalid).error,
        )
        assertEquals(
            LocalizationMetadataError.MISSING_SOURCE,
            (LocalizationMetadataJson.decode("""{"version":1}""") as
                LocalizationMetadataResult.Invalid).error,
        )
        assertEquals(
            LocalizationMetadataError.INVALID_IDS_FROZEN,
            (LocalizationMetadataJson.decode(
                """{"version":1,"source_locale":"en","ids_frozen":"yes"}""",
            ) as LocalizationMetadataResult.Invalid).error,
        )
    }

    @Test
    fun invalidVersionsAndSourcesAreDiagnosed() {
        assertEquals(
            LocalizationMetadataError.INVALID_VERSION,
            (LocalizationMetadataJson.decode(
                """{"version":"1","source_locale":"en"}""",
            ) as LocalizationMetadataResult.Invalid).error,
        )
        assertEquals(
            LocalizationMetadataError.INVALID_VERSION,
            (LocalizationMetadataJson.decode(
                """{"version":1.5,"source_locale":"en"}""",
            ) as LocalizationMetadataResult.Invalid).error,
        )
        assertEquals(
            LocalizationMetadataError.INVALID_SOURCE,
            (LocalizationMetadataJson.decode(
                """{"version":1,"source_locale":"en/US"}""",
            ) as LocalizationMetadataResult.Invalid).error,
        )
        assertEquals(
            LocalizationMetadataResult.UnsupportedVersion(2),
            LocalizationMetadataJson.decode(
                """{"version":2,"source_locale":"en"}""",
            ),
        )
    }

    @Test
    fun localeTagsAreCanonicalAndPathSafe() {
        assertEquals("en", LocalizationLocale.canonicalize("EN"))
        assertEquals("pt-BR", LocalizationLocale.canonicalize("pt-br"))
        assertTrue(LocalizationLocale.isValid("zh-Hant-TW"))

        for (invalid in listOf("", " en", "en/US", "en_US", "..", "en US", "und")) {
            assertNull(invalid, LocalizationLocale.canonicalize(invalid))
        }
    }

    @Test
    fun sourceCanBeChangedWithoutLosingFreezeState() {
        val metadata = requireNotNull(LocalizationMetadata.create("en", idsFrozen = true))

        val changed = requireNotNull(metadata.withSourceLocale("de-DE"))

        assertEquals("de-DE", changed.sourceLocale)
        assertTrue(changed.idsFrozen)
        assertNull(metadata.withSourceLocale("../de"))
    }

    @Test
    fun sourceLabelIsHumanReadable() {
        val metadata = requireNotNull(LocalizationMetadata.create("ru"))

        val label = metadata.sourceLabel(Locale.ENGLISH)

        assertTrue(label.isNotBlank())
        assertTrue(label != "ru")
    }
}

