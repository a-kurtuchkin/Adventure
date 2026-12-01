package com.myapp.adventure.ui.list

import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.engine.ir.SceneId
import com.myapp.adventure.localization.ContentLanguageOptionStatus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdventureLanguageBadgesTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsSourceAndSelectedCatalogStatus() {
        rule.setContent {
            MaterialTheme {
                AdventureLanguageBadges(
                    item = item(
                        sourceLocale = "ru",
                        contentLanguageTag = "en",
                        status = ContentLanguageOptionStatus.INCOMPLETE,
                        translated = 2,
                        total = 4,
                    )
                )
            }
        }

        rule.onNodeWithText("RU").assertIsDisplayed()
        rule.onNodeWithText("EN · 2/4").assertIsDisplayed()
    }

    @Test
    fun keepsUnknownSourceVisible() {
        rule.setContent {
            MaterialTheme {
                AdventureLanguageBadges(
                    item = item(
                        sourceLocale = null,
                        contentLanguageTag = null,
                        status = ContentLanguageOptionStatus.SOURCE,
                    )
                )
            }
        }

        rule.onNodeWithText("Language unknown").assertIsDisplayed()
    }

    @Test
    fun marksInvalidSelectedCatalog() {
        rule.setContent {
            MaterialTheme {
                AdventureLanguageBadges(
                    item = item(
                        sourceLocale = "ru",
                        contentLanguageTag = "en",
                        status = ContentLanguageOptionStatus.INVALID,
                    )
                )
            }
        }

        rule.onNodeWithText("EN · invalid catalog").assertIsDisplayed()
    }

    private fun item(
        sourceLocale: String?,
        contentLanguageTag: String?,
        status: ContentLanguageOptionStatus,
        translated: Int = 0,
        total: Int = 0,
    ) = AdventureListItem(
        adventure = Adventure(
            title = "Title",
            startScene = SceneId("s1"),
            chapters = emptyList(),
        ),
        uri = Uri.EMPTY,
        questId = "quest",
        folderUri = Uri.EMPTY,
        displayTitle = "Title",
        displayDescription = "Description",
        sourceLocale = sourceLocale,
        contentLanguageTag = contentLanguageTag,
        catalogStatus = status,
        translatedCount = translated,
        totalCount = total,
    )
}
