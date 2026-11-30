package com.myapp.adventure.localization

import com.myapp.adventure.engine.i18n.ExtractedString
import com.myapp.adventure.engine.i18n.StringId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XliffImporterTest {

    private val source = listOf(
        ExtractedString(StringId.adventureTitle(), "Title"),
        ExtractedString(StringId.sceneText("start"), "Scene"),
        ExtractedString(StringId.choiceText("start", "c7f3k"), "Choice"),
    )

    @Test
    fun previewsCountsStatusesAndProposedCatalog() {
        val session = TranslationSession(
            sourceLocale = "ru",
            targetLocale = "en",
            units = listOf(
                TranslationUnit(
                    id = "adventure.title",
                    sourceText = "Title",
                    translationText = "Titre",
                    status = CatalogEntryStatus.CURRENT,
                    context = TranslationUnitContext(TranslationUnitKind.ADVENTURE),
                ),
                TranslationUnit(
                    id = "scene.start.text",
                    sourceText = "Old scene",
                    translationText = "Scène",
                    status = CatalogEntryStatus.STALE,
                    context = TranslationUnitContext(TranslationUnitKind.SCENE),
                ),
                TranslationUnit(
                    id = "scene.start.choice.c7f3k.text",
                    sourceText = "Choice",
                    translationText = null,
                    status = CatalogEntryStatus.EMPTY,
                    context = TranslationUnitContext(TranslationUnitKind.CHOICE),
                ),
                TranslationUnit(
                    id = "tag.old.display_name",
                    sourceText = null,
                    translationText = "Ancien",
                    status = CatalogEntryStatus.ORPHAN,
                    context = TranslationUnitContext(TranslationUnitKind.ORPHAN),
                ),
            ),
            progress = TranslationProgress(4, 1, 0, 1, 1, 0, 1),
            catalogState = CatalogState.AVAILABLE,
        )
        val xml = XliffExporter.export(session)
        val existing = LocalizationCatalog(
            locale = "en",
            entries = mapOf(
                "adventure.title" to CatalogEntry("Old", null),
            ),
        )

        val result = XliffImporter.preview(
            xml = xml,
            expectedSourceLocale = "ru",
            expectedTargetLocale = "en",
            source = source,
            existingCatalog = existing,
        )

        assertTrue(result is XliffImportResult.Ready)
        val preview = (result as XliffImportResult.Ready).preview
        assertEquals(1, preview.counts.changes)
        assertEquals(3, preview.counts.additions)
        assertEquals(1, preview.counts.stale)
        assertEquals(1, preview.counts.empty)
        assertEquals(1, preview.counts.orphan)
        assertEquals("Titre", preview.proposedCatalog.entries.getValue("adventure.title").text)
        assertEquals(
            CatalogEntryStatus.STALE,
            preview.units.first { it.id == "scene.start.text" }.status,
        )
        assertEquals(
            CatalogEntryStatus.EMPTY,
            preview.units.first {
                it.id == "scene.start.choice.c7f3k.text"
            }.status,
        )
        assertEquals(
            CatalogEntryStatus.ORPHAN,
            preview.units.first { it.id == "tag.old.display_name" }.status,
        )
    }

    @Test
    fun rejectsWrongLanguagesNamespaceVersionAndPgs() {
        val valid = minimalXliff()

        assertEquals(
            XliffImportError.WRONG_SOURCE_LANGUAGE,
            invalid(valid.replace("srcLang=\"ru\"", "srcLang=\"de\"")),
        )
        assertEquals(
            XliffImportError.WRONG_TARGET_LANGUAGE,
            invalid(valid.replace("trgLang=\"en\"", "trgLang=\"de\"")),
        )
        assertEquals(
            XliffImportError.WRONG_NAMESPACE,
            invalid(valid.replace(XliffExporter.NAMESPACE, "urn:wrong")),
        )
        assertEquals(
            XliffImportError.WRONG_VERSION,
            invalid(valid.replace("version=\"2.2\"", "version=\"2.1\"")),
        )
        assertEquals(
            XliffImportError.UNSUPPORTED_PGS,
            invalid(valid.replace("</file>", "<pgs/></file>")),
        )
        assertEquals(
            XliffImportError.MALFORMED_XML,
            invalid("<xliff>"),
        )
    }

    @Test
    fun rejectsDuplicateMissingAndInvalidUnitIds() {
        val valid = minimalXliff()
        val duplicate = valid.replace(
            "</file>",
            """
                <unit id="adventure.title" name="dup">
                  <segment state="initial"><source>x</source></segment>
                </unit>
            </file>
            """.trimIndent(),
        )
        assertEquals(XliffImportError.DUPLICATE_UNIT_ID, invalid(duplicate))

        assertEquals(
            XliffImportError.INVALID_UNIT_ID,
            invalid(valid.replace("adventure.title", "not.a.key")),
        )
        assertEquals(
            XliffImportError.MISSING_UNIT_ID,
            invalid(valid.replace(" id=\"adventure.title\"", "")),
        )
    }

    private fun invalid(xml: String): XliffImportError {
        val result = XliffImporter.preview(
            xml,
            expectedSourceLocale = "ru",
            expectedTargetLocale = "en",
            source = source,
        )
        assertTrue(result is XliffImportResult.Invalid)
        return (result as XliffImportResult.Invalid).error
    }

    private fun minimalXliff(): String =
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <xliff xmlns="urn:oasis:names:tc:xliff:document:2.0" version="2.2" srcLang="ru" trgLang="en">
          <file id="quest" original="quest.json">
            <unit id="adventure.title" name="Adventure text">
              <segment state="initial"><source>Title</source></segment>
            </unit>
          </file>
        </xliff>
        """.trimIndent()
}
