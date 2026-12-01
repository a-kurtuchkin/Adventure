package com.myapp.adventure.localization

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myapp.adventure.engine.i18n.ExtractedString
import com.myapp.adventure.engine.i18n.StringId
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class XliffImporterInstrumentedTest {

    @Test
    fun androidParserAcceptsMinimalXliff() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <xliff xmlns="urn:oasis:names:tc:xliff:document:2.0"
                   version="2.2" srcLang="ru" trgLang="en">
              <file id="quest" original="quest.json">
                <unit id="adventure.title" name="Adventure text">
                  <segment state="translated">
                    <source>Заголовок</source>
                    <target>Title</target>
                  </segment>
                </unit>
              </file>
            </xliff>
        """.trimIndent()

        val result = XliffImporter.preview(
            xml = xml,
            expectedSourceLocale = "ru",
            expectedTargetLocale = "en",
            source = listOf(
                ExtractedString(StringId.adventureTitle(), "Заголовок"),
            ),
        )

        assertTrue(result is XliffImportResult.Ready)
    }
}
