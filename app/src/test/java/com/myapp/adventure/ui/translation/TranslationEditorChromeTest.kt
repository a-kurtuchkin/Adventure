package com.myapp.adventure.ui.translation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.myapp.adventure.ui.AppSection
import com.myapp.adventure.ui.GlobalMenuController
import com.myapp.adventure.ui.LocalGlobalMenu
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranslationEditorChromeTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun narrowTopBarKeepsTitleAndUsesActionsMenu() {
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalGlobalMenu provides GlobalMenuController(
                        current = AppSection.Editor,
                        canOpenReader = false,
                        onNavigate = {},
                    ),
                ) {
                    Box(modifier = Modifier.width(320.dp)) {
                        TranslationEditorTopBar(
                            onBack = {},
                            exportEnabled = true,
                            importEnabled = true,
                            onLanguages = {},
                            onExport = {},
                            onImport = {},
                            onHelp = {},
                        )
                    }
                }
            }
        }

        rule.onNodeWithText("Translations").assertIsDisplayed()
        rule.onNodeWithContentDescription("App menu").assertIsDisplayed()
        rule.onNodeWithText("Actions").performClick()
        rule.onNodeWithText("Languages").assertIsDisplayed()
        rule.onNodeWithText("Export XLIFF").assertIsDisplayed()
        rule.onNodeWithText("Import XLIFF").assertIsDisplayed()
    }

    @Test
    fun languagesSheetExposesFreezeConsentEntryPoint() {
        var freezeClicked = false
        val state = TranslationEditorUiState(
            isLoading = false,
            sourceLocale = "ru",
            idsFrozen = false,
        )

        rule.setContent {
            MaterialTheme {
                TranslationLanguagesSheet(
                    state = state,
                    isUpdating = false,
                    onSelectTarget = {},
                    onAddLanguage = {},
                    onRemoveLanguage = {},
                    onFreeze = { freezeClicked = true },
                    onChooseSource = {},
                    onDismiss = {},
                )
            }
        }

        rule.onNodeWithText("Freeze IDs").performClick()
        rule.runOnIdle { assertTrue(freezeClicked) }
    }

    @Test
    fun languagesSheetShowsSourceTargetAndActions() {
        var addClicked = false
        val state = TranslationEditorUiState(
            isLoading = false,
            sourceLocale = "ru",
            idsFrozen = true,
            targets = listOf("en"),
            selectedTarget = "en",
        )

        rule.setContent {
            MaterialTheme {
                TranslationLanguagesSheet(
                    state = state,
                    isUpdating = false,
                    onSelectTarget = {},
                    onAddLanguage = { addClicked = true },
                    onRemoveLanguage = {},
                    onFreeze = {},
                    onChooseSource = {},
                    onDismiss = {},
                )
            }
        }

        rule.onNodeWithText("Languages").assertIsDisplayed()
        rule.onNodeWithText("Source: Russian").assertIsDisplayed()
        rule.onNodeWithText("English").assertIsDisplayed()
        rule.onNodeWithText("Add language").performClick()
        rule.onNodeWithText("Remove language").assertIsDisplayed()
        rule.runOnIdle { assertTrue(addClicked) }
    }
}
