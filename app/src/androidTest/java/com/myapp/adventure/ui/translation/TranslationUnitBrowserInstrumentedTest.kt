package com.myapp.adventure.ui.translation

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myapp.adventure.localization.CatalogEntryStatus
import com.myapp.adventure.localization.CatalogState
import com.myapp.adventure.localization.TranslationProgress
import com.myapp.adventure.localization.TranslationSession
import com.myapp.adventure.localization.TranslationUnit
import com.myapp.adventure.localization.TranslationUnitContext
import com.myapp.adventure.localization.TranslationUnitKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TranslationUnitBrowserInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun rendersUnitsAndConfirmsOrphanRemoval() {
        var removed: String? = null
        val units = listOf(
            TranslationUnit(
                id = "adventure.title",
                sourceText = "Title",
                translationText = "Titre",
                status = CatalogEntryStatus.CURRENT,
                context = TranslationUnitContext(TranslationUnitKind.ADVENTURE),
            ),
            TranslationUnit(
                id = "tag.old.display_name",
                sourceText = null,
                translationText = "Old",
                status = CatalogEntryStatus.ORPHAN,
                context = TranslationUnitContext(TranslationUnitKind.ORPHAN),
            ),
        )
        val state = TranslationEditorUiState(
            isLoading = false,
            sourceLocale = "ru",
            idsFrozen = true,
            targets = listOf("en"),
            selectedTarget = "en",
            session = TranslationSession(
                sourceLocale = "ru",
                targetLocale = "en",
                units = units,
                progress = TranslationProgress(
                    total = 1,
                    current = 1,
                    missing = 0,
                    stale = 0,
                    empty = 0,
                    unverified = 0,
                    orphan = 1,
                ),
                catalogState = CatalogState.AVAILABLE,
            ),
            selectedUnitId = "tag.old.display_name",
        )

        rule.setContent {
            MaterialTheme {
                TranslationUnitBrowser(
                    state = state,
                    isUpdating = false,
                    onQueryChange = {},
                    onFilterChange = {},
                    onNextUntranslated = {},
                    onSelectUnit = {},
                    onRemoveOrphan = { removed = it },
                )
            }
        }

        rule.onNodeWithText("Title").assertIsDisplayed()
        rule.onNodeWithTag(TranslationUnitTestTags.REMOVE_ORPHAN)
            .performScrollTo()
            .performClick()
        rule.onNodeWithTag(TranslationUnitTestTags.CONFIRM_REMOVE_ORPHAN).performClick()

        rule.runOnIdle {
            assertEquals("tag.old.display_name", removed)
        }
    }
}
