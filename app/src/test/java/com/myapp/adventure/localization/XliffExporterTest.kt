package com.myapp.adventure.localization

import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.xml.sax.InputSource

class XliffExporterTest {

    @Test
    fun exportsCoreXliffWithStatesNotesAndEscaping() {
        val special = "<scene> & \"quoted\" 'apos' مرحبا 🚀\nline two"
        val session = TranslationSession(
            sourceLocale = "ru",
            targetLocale = "en",
            units = listOf(
                unit("adventure.title", "Title", "Titre", CatalogEntryStatus.CURRENT),
                unit("scene.start.text", special, "Texte", CatalogEntryStatus.STALE),
                unit("scene.start.choice.c7f3k.text", "Choice", null, CatalogEntryStatus.MISSING),
                unit("death.death.text", "Death", "Mort", CatalogEntryStatus.UNVERIFIED),
                unit("tag.old.display_name", null, "Ancien", CatalogEntryStatus.ORPHAN),
            ),
            progress = TranslationProgress(
                total = 4,
                current = 1,
                missing = 1,
                stale = 1,
                empty = 0,
                unverified = 1,
                orphan = 1,
            ),
            catalogState = CatalogState.AVAILABLE,
        )

        val xml = XliffExporter.export(session)
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"))

        val document = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }.newDocumentBuilder().parse(InputSource(StringReader(xml)))
        val root = document.documentElement
        assertEquals("xliff", root.localName)
        assertEquals(XliffExporter.NAMESPACE, root.namespaceURI)
        assertEquals(XliffExporter.XLIFF_VERSION, root.getAttribute("version"))
        assertEquals("ru", root.getAttribute("srcLang"))
        assertEquals("en", root.getAttribute("trgLang"))

        val units = document.getElementsByTagNameNS(XliffExporter.NAMESPACE, "unit")
        assertEquals(5, units.length)
        assertEquals(
            "quest.json",
            (document.getElementsByTagNameNS(XliffExporter.NAMESPACE, "file")
                .item(0) as Element).getAttribute("original"),
        )

        val title = units.item(0) as Element
        assertEquals("adventure.title", title.getAttribute("id"))
        assertEquals("translated", child(title, "segment").getAttribute("state"))
        assertEquals(
            "Titre",
            child(child(title, "segment"), "target").textContent,
        )

        val specialUnit = units.item(1) as Element
        assertEquals(
            special,
            child(child(specialUnit, "segment"), "source").textContent,
        )
        assertEquals(
            "translated",
            child(specialUnit, "segment").getAttribute("state"),
        )
        val notes = child(specialUnit, "notes")
        assertTrue(notes.textContent.contains("Source text changed"))

        val missing = units.item(2) as Element
        assertEquals("initial", child(missing, "segment").getAttribute("state"))
        assertEquals(
            0,
            child(missing, "segment")
                .getElementsByTagNameNS(XliffExporter.NAMESPACE, "target")
                .length,
        )

        assertTrue(
            child(units.item(3) as Element, "notes").textContent
                .contains("Translation has no source hash."),
        )

        val orphan = units.item(4) as Element
        assertEquals("translated", child(orphan, "segment").getAttribute("state"))
        assertEquals(
            "Ancien",
            child(child(orphan, "segment"), "target").textContent,
        )
        assertTrue(child(orphan, "notes").textContent.contains("Orphan catalog entry"))

        assertEquals("quest-en.xliff", XliffExporter.fileName(session))
    }

    private fun child(element: Element, localName: String): Element =
        element.getElementsByTagNameNS(XliffExporter.NAMESPACE, localName)
            .item(0) as Element

    private fun unit(
        id: String,
        source: String?,
        target: String?,
        status: CatalogEntryStatus,
    ): TranslationUnit = TranslationUnit(
        id = id,
        sourceText = source,
        translationText = target,
        status = status,
        context = TranslationUnitContext(TranslationUnitKind.SCENE),
    )
}
