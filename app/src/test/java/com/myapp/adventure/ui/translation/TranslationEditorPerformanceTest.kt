package com.myapp.adventure.ui.translation

import com.myapp.adventure.localization.CatalogEntryStatus
import com.myapp.adventure.localization.CatalogState
import com.myapp.adventure.localization.TranslationProgress
import com.myapp.adventure.localization.TranslationSession
import com.myapp.adventure.localization.TranslationUnit
import com.myapp.adventure.localization.TranslationUnitContext
import com.myapp.adventure.localization.TranslationUnitKind
import kotlin.system.measureTimeMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationEditorPerformanceTest {

    @Test
    fun largeCatalogFilteringStaysResponsive() {
        val context = TranslationUnitContext(TranslationUnitKind.SCENE)
        val units = (1..10_000).map { index ->
            TranslationUnit(
                id = "scene.scene_$index.text",
                sourceText = "Source line $index",
                translationText = if (index % 2 == 0) "Translated $index" else null,
                status = if (index % 2 == 0) {
                    CatalogEntryStatus.CURRENT
                } else {
                    CatalogEntryStatus.MISSING
                },
                context = context,
            )
        }
        val state = TranslationEditorUiState(
            isLoading = false,
            session = TranslationSession(
                sourceLocale = "ru",
                targetLocale = "en",
                units = units,
                progress = TranslationProgress(
                    total = units.size,
                    current = 5_000,
                    missing = 5_000,
                    stale = 0,
                    empty = 0,
                    unverified = 0,
                    orphan = 0,
                ),
                catalogState = CatalogState.AVAILABLE,
            ),
            filter = TranslationUnitFilter.UNTRANSLATED,
        )

        val duration = measureTimeMillis {
            assertEquals(5_000, state.visibleUnits.size)
        }
        assertTrue("filtering took ${duration}ms", duration < 1_500)

        val searched = state.copy(query = "scene_9999")
        assertEquals(1, searched.visibleUnits.size)
        assertEquals("scene.scene_9999.text", searched.selectedUnit?.id)
    }
}
