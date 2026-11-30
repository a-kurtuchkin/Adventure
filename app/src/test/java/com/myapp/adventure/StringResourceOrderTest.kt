package com.myapp.adventure

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the hard order of `values/strings.xml`.
 *
 * The file is intentionally sectioned by feature and alphabetized inside
 * each section. Translation order depends on it: `values-ru` and future
 * locales should follow the same structure.
 */
class StringResourceOrderTest {

    private val stringsFile: File =
        listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml"),
        ).firstOrNull { it.isFile }
            ?: error("strings.xml not found from ${File(".").absolutePath}")

    private val sectionOrder = listOf(
        "SHARED",
        "DIALOGS",
        "MENU",
        "LIBRARY",
        "READER",
        "STATISTICS",
        "SETTINGS",
        "THEME",
        "EDITOR",
        "SETUP",
        "LOGS",
        "SERVICES",
        "TECHNICAL",
        "PLURALS",
    )

    private val sectionMarker = Regex("""^\s*<!--\s*(\d{2})\.\s*(.+?)\s*-->\s*$""")
    private val stringLine = Regex("""^\s*<string\s+name="([^"]+)"([^>]*)>""")
    private val pluralLine = Regex("""^\s*<plurals\s+name="([^"]+)"""")

    @Test
    fun stringsFollowHardSectionAndAlphabeticalOrder() {
        var currentSection: String? = null
        var lastKey = ""
        val seenSections = mutableListOf<String>()
        val seenKeys = mutableSetOf<String>()

        stringsFile.readLines().forEachIndexed { index, line ->
            val marker = sectionMarker.find(line)
            if (marker != null) {
                val number = marker.groupValues[1].toInt()
                assertTrue(
                    "section number $number at line ${index + 1} is out of range",
                    number in 1..sectionOrder.size,
                )
                val section = sectionOrder[number - 1]
                currentSection = section
                lastKey = ""
                seenSections += section
                return@forEachIndexed
            }

            val stringMatch = stringLine.find(line)
            if (stringMatch != null) {
                val key = stringMatch.groupValues[1]
                val attrs = stringMatch.groupValues[2]
                val nonTranslatable = attrs.contains("translatable=\"false\"")
                val expected = sectionFor(key, nonTranslatable)
                assertNotNull("key '$key' outside a section", currentSection)
                assertEquals(
                    "key '$key' is in '${currentSection}' but belongs to '$expected' (line ${index + 1})",
                    expected,
                    currentSection,
                )
                assertTrue(
                    "key '$key' is not alphabetical after '$lastKey' (line ${index + 1})",
                    lastKey.isEmpty() || key > lastKey,
                )
                assertTrue("duplicate string key '$key'", seenKeys.add(key))
                lastKey = key
            }

            val pluralMatch = pluralLine.find(line)
            if (pluralMatch != null) {
                val key = pluralMatch.groupValues[1]
                assertEquals(
                    "plurals must be the last section (line ${index + 1})",
                    "PLURALS",
                    currentSection,
                )
                assertTrue(
                    "plural '$key' is not alphabetical after '$lastKey'",
                    lastKey.isEmpty() || key > lastKey,
                )
                lastKey = key
            }
        }

        assertEquals(
            "all sections must be present exactly once",
            sectionOrder,
            seenSections,
        )
        assertTrue("no string resources found", seenKeys.isNotEmpty())
    }

    private fun sectionFor(key: String, nonTranslatable: Boolean): String {
        if (nonTranslatable) return "TECHNICAL"
        return when (key.substringBefore('_')) {
            "app", "action", "icon", "label", "language" -> "SHARED"
            "dialog" -> "DIALOGS"
            "menu" -> "MENU"
            "library", "projects", "project", "details" -> "LIBRARY"
            "reader", "debug" -> "READER"
            "stats" -> "STATISTICS"
            "settings" -> "SETTINGS"
            "theme" -> "THEME"
            "editor",
            "item",
            "scene",
            "initial",
            "variables",
            "variable",
            "var",
            "validation",
            "help",
            "subroutine",
            "template",
            "search",
            "translation",
            -> "EDITOR"
            "setup" -> "SETUP"
            "logs" -> "LOGS"
            "step", "import" -> "SERVICES"
            "symbol" -> "TECHNICAL"
            else -> error("unmapped prefix for '$key'")
        }
    }
}
