package com.myapp.adventure.utils

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myapp.adventure.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PluralResourcesInstrumentedTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun englishPluralRules() {
        val resources = resources(Locale.ENGLISH)
        assertEquals("1 step", resources.getQuantityString(R.plurals.steps, 1, 1))
        assertEquals("2 steps", resources.getQuantityString(R.plurals.steps, 2, 2))
        assertEquals("5 steps", resources.getQuantityString(R.plurals.steps, 5, 5))
        assertEquals("21 steps", resources.getQuantityString(R.plurals.steps, 21, 21))
        assertEquals("1 scene", resources.getQuantityString(R.plurals.word_scenes, 1, 1))
        assertEquals("2 scenes", resources.getQuantityString(R.plurals.word_scenes, 2, 2))
    }

    @Test
    fun russianPluralRules() {
        val resources = resources(Locale.forLanguageTag("ru-RU"))
        assertEquals("1 шаг", resources.getQuantityString(R.plurals.steps, 1, 1))
        assertEquals("2 шага", resources.getQuantityString(R.plurals.steps, 2, 2))
        assertEquals("5 шагов", resources.getQuantityString(R.plurals.steps, 5, 5))
        assertEquals("21 шаг", resources.getQuantityString(R.plurals.steps, 21, 21))
        assertEquals("1 сцена", resources.getQuantityString(R.plurals.word_scenes, 1, 1))
        assertEquals("2 сцены", resources.getQuantityString(R.plurals.word_scenes, 2, 2))
    }

    private fun resources(locale: Locale): Resources {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration).resources
    }
}
