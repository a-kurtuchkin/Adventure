package com.myapp.adventure.ui.translation

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.myapp.adventure.localization.CatalogEntryStatus
import com.myapp.adventure.localization.TranslationProgress
import com.myapp.adventure.localization.TranslationSession
import com.myapp.adventure.localization.TranslationUnit
import com.myapp.adventure.localization.TranslationUnitContext
import com.myapp.adventure.localization.TranslationUnitKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranslationUnitBrowserTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsProgressAndRemovesSelectedOrphan() {
        var removed: String? = null
        val units = listOf(
            TranslationUnit(
                id = "adventure.title",
                sourceText = "Title",
                translationText = "Title",
                status = CatalogEntryStatus.CURRENT,
                context = TranslationUnitContext(TranslationUnitKind.ADVENTURE),
            ),
            TranslationUnit(
                id = "scene.start.text",
                sourceText = "Scene",
                translationText = null,
                status = CatalogEntryStatus.MISSING,
                context = TranslationUnitContext(TranslationUnitKind.SCENE),
            ),
            TranslationUnit(
                id = "tag.old.display_name",
                sourceText = null,
                translationText = "Old",
                status = CatalogEntryStatus.ORPHAN,
                context = TranslationUnitContext(TranslationUnitKind.ORPHAN),
            ),
        )
        val session = TranslationSession(
            sourceLocale = "ru",
            targetLocale = "en",
            units = units,
            progress = TranslationProgress(
                total = 2,
                current = 1,
                missing = 1,
                stale = 0,
                empty = 0,
                unverified = 0,
                orphan = 1,
            ),
            catalogState = com.myapp.adventure.localization.CatalogState.AVAILABLE,
        )
        val state = TranslationEditorUiState(
            isLoading = false,
            sourceLocale = "ru",
            idsFrozen = true,
            targets = listOf("en"),
            selectedTarget = "en",
            session = session,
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

        rule.onNodeWithContentDescription("Copy source").assertIsDisplayed()
        rule.onNodeWithContentDescription("Copy translation").assertIsDisplayed()
        rule.onNodeWithTag(TranslationUnitTestTags.REMOVE_ORPHAN)
            .performScrollTo()
            .performClick()
        rule.onNodeWithTag(TranslationUnitTestTags.CONFIRM_REMOVE_ORPHAN).performClick()

        rule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Translated: 1/2"))
        rule.onNodeWithText("Translated: 1/2").assertIsDisplayed()
        rule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Search units"))
        rule.onNodeWithText("Search units").assertIsDisplayed()

        rule.runOnIdle {
            assertEquals("tag.old.display_name", removed)
        }
    }
}
