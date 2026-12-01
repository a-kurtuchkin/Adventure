package com.myapp.adventure.ui.list

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myapp.adventure.localization.ContentLanguageOption
import com.myapp.adventure.localization.ContentLanguageOptionKind
import com.myapp.adventure.localization.ContentLanguageOptionStatus
import com.myapp.adventure.localization.ContentLanguageOptions
import com.myapp.adventure.localization.ContentLanguageSelection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContentLanguageSectionTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsProgressAndInvalidCatalogAndSelectsOption() {
        var selected: ContentLanguageSelection? = null
        val options = ContentLanguageOptions(
            questId = "quest",
            sourceLocale = "ru",
            appLocale = "en",
            total = 4,
            selection = ContentLanguageSelection.SameAsApp,
            resolvedTag = "en",
            options = listOf(
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.SAME_AS_APP,
                    selection = ContentLanguageSelection.SameAsApp,
                    localeTag = "en",
                    current = 2,
                    total = 4,
                    status = ContentLanguageOptionStatus.INCOMPLETE,
                ),
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.ORIGINAL,
                    selection = ContentLanguageSelection.Original,
                    localeTag = "ru",
                    current = 0,
                    total = 4,
                    status = ContentLanguageOptionStatus.SOURCE,
                ),
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.CATALOG,
                    selection = ContentLanguageSelection.Locale("de"),
                    localeTag = "de",
                    current = 0,
                    total = 4,
                    status = ContentLanguageOptionStatus.INVALID,
                ),
            ),
        )

        rule.setContent {
            MaterialTheme {
                ContentLanguageSection(
                    options = options,
                    isUpdating = false,
                    onSelect = { selected = it },
                )
            }
        }

        rule.onNodeWithText("Same as app (English)").assertIsDisplayed()
        rule.onNodeWithText("Translated: 2/4").assertIsDisplayed()
        rule.onNodeWithTag(ContentLanguageTestTags.PICKER).performClick()
        rule.onNodeWithText("Invalid catalog; source text is used.").assertIsDisplayed()
        rule.onNodeWithText("Original (Russian)").assertIsDisplayed().performClick()

        rule.runOnIdle {
            assertEquals(ContentLanguageSelection.Original, selected)
        }
    }

    @Test
    fun defaultOptionFollowsGlobalAndIsDistinctFromSameAsApp() {
        var selected: ContentLanguageSelection? = null
        val options = ContentLanguageOptions(
            questId = "quest",
            sourceLocale = "ru",
            appLocale = "en",
            total = 4,
            selection = ContentLanguageSelection.Default,
            resolvedTag = "en",
            globalSelection = ContentLanguageSelection.Locale("en"),
            globalResolvedTag = "en",
            options = listOf(
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.DEFAULT,
                    selection = ContentLanguageSelection.Default,
                    localeTag = "en",
                    current = 2,
                    total = 4,
                    status = ContentLanguageOptionStatus.INCOMPLETE,
                ),
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.SAME_AS_APP,
                    selection = ContentLanguageSelection.SameAsApp,
                    localeTag = "en",
                    current = 2,
                    total = 4,
                    status = ContentLanguageOptionStatus.INCOMPLETE,
                ),
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.ORIGINAL,
                    selection = ContentLanguageSelection.Original,
                    localeTag = "ru",
                    current = 0,
                    total = 4,
                    status = ContentLanguageOptionStatus.SOURCE,
                ),
            ),
        )

        rule.setContent {
            MaterialTheme {
                ContentLanguageSection(
                    options = options,
                    isUpdating = false,
                    onSelect = { selected = it },
                )
            }
        }

        rule.onNodeWithText("Default (English)").assertIsDisplayed()
        rule.onNodeWithText("Translated: 2/4").assertIsDisplayed()
        rule.onNodeWithTag(ContentLanguageTestTags.PICKER).performClick()
        rule.onNodeWithText("Same as app (English)").performClick()

        rule.runOnIdle {
            assertEquals(ContentLanguageSelection.SameAsApp, selected)
        }
    }

    @Test
    fun sameAsAppIsDisabledWithoutAppCatalog() {
        val options = ContentLanguageOptions(
            questId = "quest",
            sourceLocale = "ru",
            appLocale = "en",
            total = 2,
            selection = ContentLanguageSelection.Original,
            resolvedTag = "ru",
            sameAsAppAvailable = false,
            options = listOf(
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.SAME_AS_APP,
                    selection = ContentLanguageSelection.SameAsApp,
                    localeTag = "ru",
                    current = 0,
                    total = 2,
                    status = ContentLanguageOptionStatus.SOURCE,
                ),
                ContentLanguageOption(
                    kind = ContentLanguageOptionKind.ORIGINAL,
                    selection = ContentLanguageSelection.Original,
                    localeTag = "ru",
                    current = 0,
                    total = 2,
                    status = ContentLanguageOptionStatus.SOURCE,
                ),
            ),
        )

        rule.setContent {
            MaterialTheme {
                ContentLanguageSection(
                    options = options,
                    isUpdating = false,
                    onSelect = {},
                )
            }
        }

        rule.onNodeWithText("Original (Russian)").assertIsDisplayed()
        rule.onNodeWithTag(ContentLanguageTestTags.PICKER).performClick()
        rule.onNodeWithText("Same as app (English)").assertIsNotEnabled()
    }
}
