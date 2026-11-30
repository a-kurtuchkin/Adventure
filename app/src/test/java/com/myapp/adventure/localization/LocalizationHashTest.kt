package com.myapp.adventure.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationHashTest {

    @Test
    fun sourceHashNormalizesLineEndingsAndOuterWhitespaceOnly() {
        val normalized = LocalizationHash.sourceHash("line one\nline two")

        assertEquals(
            normalized,
            LocalizationHash.sourceHash("  line one\r\nline two  "),
        )
        assertNotEquals(
            normalized,
            LocalizationHash.sourceHash("line  one\nline two"),
        )
    }

    @Test
    fun unicodeRtlAndEmojiAreStable() {
        val text = "مرحبا 🚀\nПривет"
        val hash = LocalizationHash.sourceHash(text)

        assertEquals(hash, LocalizationHash.sourceHash(text))
        assertTrue(hash.startsWith("sha256:"))
        assertEquals(71, hash.length)
        assertTrue(LocalizationHash.isValidHash(hash))
    }

    @Test
    fun contentHashUsesExactBytes() {
        assertNotEquals(
            LocalizationHash.contentHash("""{"a":1}"""),
            LocalizationHash.contentHash("""{"a": 1}"""),
        )
        assertEquals(
            LocalizationHash.contentHash("""{"a":1}"""),
            LocalizationHash.contentHash("""{"a":1}"""),
        )
    }
}
