package com.myapp.adventure.localization

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.myapp.adventure.utils.FakeSafProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class XliffSafExportTest {

    @Test
    fun writesValidXliffAndRejectsInvalidXml() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val provider = Robolectric.buildContentProvider(FakeSafProvider::class.java)
            .create(FakeSafProvider.AUTHORITY)
            .get()
        val uri = provider.createFile("out.xliff")
        val xml = XliffExporter.export(
            TranslationSession(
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
                ),
                progress = TranslationProgress(
                    total = 1,
                    current = 1,
                    missing = 0,
                    stale = 0,
                    empty = 0,
                    unverified = 0,
                    orphan = 0,
                ),
                catalogState = CatalogState.AVAILABLE,
            ),
        )

        assertEquals(XliffExportResult.WRITTEN, XliffSafExport.write(context, uri, xml))
        assertEquals(
            xml,
            context.contentResolver.openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() },
        )

        assertEquals(
            XliffExportResult.INVALID_XML,
            XliffSafExport.write(context, uri, "<xliff>"),
        )
        assertEquals(
            xml,
            context.contentResolver.openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() },
        )
    }
}
