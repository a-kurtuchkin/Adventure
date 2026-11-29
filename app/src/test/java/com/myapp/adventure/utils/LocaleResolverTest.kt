package com.myapp.adventure.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class LocaleResolverTest {

    private val supported = listOf("en", "ru")

    @Test
    fun systemRussianResolvesToRussian() {
        assertEquals("ru", LocaleResolver.resolve(null, listOf("ru-RU"), supported))
    }

    @Test
    fun unsupportedSystemFallsBackToEnglish() {
        assertEquals("en", LocaleResolver.resolve(null, listOf("de-DE"), supported))
        assertEquals("en", LocaleResolver.resolve("de", listOf("de-DE"), supported))
    }

    @Test
    fun invalidOverrideFallsThroughToSystem() {
        assertEquals("ru", LocaleResolver.resolve("de", listOf("ru-RU"), supported))
    }

    @Test
    fun explicitLanguageWinsOverSystem() {
        assertEquals("en", LocaleResolver.resolve("en", listOf("ru-RU"), supported))
        assertEquals("ru", LocaleResolver.resolve("ru", listOf("en-US"), supported))
    }

    @Test
    fun regionTagsUseLanguageFallback() {
        assertEquals("en", LocaleResolver.resolve("en-GB", emptyList(), supported))
        assertEquals("ru", LocaleResolver.resolve("ru-RU", emptyList(), supported))
    }

    @Test
    fun systemListPicksFirstSupportedLanguage() {
        assertEquals(
            "ru",
            LocaleResolver.resolve(null, listOf("de-DE", "ru-RU"), supported),
        )
    }

    @Test
    fun blankInputsUseEnglishFallback() {
        assertEquals("en", LocaleResolver.resolve("", emptyList(), supported))
        assertEquals("en", LocaleResolver.resolve(null, listOf(""), supported))
    }
}
