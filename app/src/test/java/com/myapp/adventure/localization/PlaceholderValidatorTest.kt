package com.myapp.adventure.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceholderValidatorTest {

    @Test
    fun matchingPlaceholdersAreValid() {
        val result = PlaceholderValidator.validate(
            "Use {item} on {target}.",
            "Usez {item} sur {target}.",
        )

        assertTrue(result.isValid)
    }

    @Test
    fun missingAndExtraPlaceholdersAreReported() {
        val result = PlaceholderValidator.validate(
            "Use {item} on {target}.",
            "Use {item} and {other}.",
        )

        assertEquals(mapOf("target" to 1), result.missing)
        assertEquals(mapOf("other" to 1), result.extra)
        assertFalse(result.isValid)
    }

    @Test
    fun duplicateCountsMatter() {
        val result = PlaceholderValidator.validate(
            "{item} and {item}",
            "{item}",
        )

        assertEquals(mapOf("item" to 1), result.missing)
    }

    @Test
    fun literalBracesAreIgnored() {
        assertTrue(
            PlaceholderValidator.validate(
                "Plain {not a variable} text",
                "Texte {not a variable}",
            ).isValid,
        )
    }
}
