package com.myapp.adventure

import com.myapp.adventure.utils.SupportedLanguage
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class LocaleConfigTest {

    private val configFile: File =
        listOf(
            File("src/main/res/xml/locales_config.xml"),
            File("app/src/main/res/xml/locales_config.xml"),
        ).firstOrNull { it.isFile }
            ?: error("locales_config.xml not found from ${File(".").absolutePath}")

    @Test
    fun localeConfigMatchesSupportedLanguages() {
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(configFile)
        val locales = document.getElementsByTagName("locale")
        val configured = buildList {
            for (i in 0 until locales.length) {
                val element = locales.item(i) as Element
                val name = element.getAttributeNS(ANDROID_NS, "name")
                    .ifBlank { element.getAttribute("android:name") }
                add(name)
            }
        }

        assertEquals(SupportedLanguage.tags, configured)
        assertTrue(configured.all { it.isNotBlank() })
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
