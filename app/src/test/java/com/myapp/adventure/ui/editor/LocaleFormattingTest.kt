package com.myapp.adventure.ui.editor

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class LocaleFormattingTest {

    @Test
    fun formatIntUsesProvidedLocale() {
        assertEquals("1,234", formatInt(1234, Locale.ENGLISH))

        val ru = formatInt(1234, Locale.forLanguageTag("ru-RU"))
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
        assertEquals("1 234", ru)

        assertEquals("999", formatInt(999, Locale.ENGLISH))
        assertEquals("999", formatInt(999, Locale.forLanguageTag("ru-RU")))
    }
}
