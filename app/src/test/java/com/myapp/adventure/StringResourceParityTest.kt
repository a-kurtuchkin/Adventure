package com.myapp.adventure

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Guards EN/RU resource parity after the default language moved to English.
 */
class StringResourceParityTest {

    private val root: File = listOf(
        File("src/main/res"),
        File("app/src/main/res"),
    ).firstOrNull { it.isDirectory }
        ?: error("res directory not found from ${File(".").absolutePath}")

    private val english = parse(File(root, "values/strings.xml"))
    private val russian = parse(File(root, "values-ru/strings.xml"))

    @Test
    fun translatableKeysAndPlaceholdersMatch() {
        val enStrings = english.strings().associateBy { it.getAttribute("name") }
        val ruStrings = russian.strings().associateBy { it.getAttribute("name") }

        val enTranslatable = enStrings.filterValues {
            it.getAttribute("translatable") != "false"
        }.keys
        val ruKeys = ruStrings.keys

        assertEquals(
            "EN/RU translatable key sets differ",
            enTranslatable,
            ruKeys,
        )

        enTranslatable.forEach { key ->
            val enText = enStrings.getValue(key).textContent
            val ruText = ruStrings.getValue(key).textContent
            assertEquals(
                "placeholder mismatch for $key",
                placeholders(enText),
                placeholders(ruText),
            )
        }

        assertTrue(
            "values-ru must not contain translatable=false resources",
            ruStrings.values.none { it.getAttribute("translatable") == "false" },
        )
        val endonyms = setOf("language_english", "language_russian")
        assertFalse(
            "English default still contains Cyrillic translatable strings",
            enTranslatable.any { key ->
                key !in endonyms &&
                    enStrings.getValue(key).textContent.any { it in '\u0400'..'\u04FF' }
            },
        )
    }

    @Test
    fun pluralsExistInBothLocalesAndUseSamePlaceholders() {
        val enPlurals = english.plurals().associateBy { it.getAttribute("name") }
        val ruPlurals = russian.plurals().associateBy { it.getAttribute("name") }

        assertEquals(
            "EN/RU plural key sets differ",
            enPlurals.keys,
            ruPlurals.keys,
        )

        enPlurals.keys.forEach { key ->
            val enItemPlaceholders = enPlurals.getValue(key).items()
                .map { placeholders(it.textContent) }
                .distinct()
            val ruItemPlaceholders = ruPlurals.getValue(key).items()
                .map { placeholders(it.textContent) }
                .distinct()

            assertEquals(
                "plural '$key' uses different placeholder sets between items",
                1,
                enItemPlaceholders.size,
            )
            assertEquals(
                "plural '$key' uses different placeholder sets between items",
                1,
                ruItemPlaceholders.size,
            )
            assertEquals(
                "plural '$key' placeholder mismatch",
                enItemPlaceholders.single(),
                ruItemPlaceholders.single(),
            )
        }
    }

    private fun placeholders(text: String): List<String> =
        Regex("""%(?:\d+\$[sd]|\.\d+f|\d+\.\d+f|[sd])""")
            .findAll(text)
            .map { it.value }
            .sorted()
            .toList()

    private fun parse(file: File): Element {
        assertTrue("missing ${file.path}", file.isFile)
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
        return document.documentElement
    }

    private fun Element.strings(): List<Element> = children("string")

    private fun Element.plurals(): List<Element> = children("plurals")

    private fun Element.items(): List<Element> = children("item")

    private fun Element.children(tag: String): List<Element> =
        (0 until childNodes.length)
            .map { childNodes.item(it) }
            .filterIsInstance<Element>()
            .filter { it.tagName == tag }
}
