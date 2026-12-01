package com.myapp.adventure.ui.projects

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myapp.adventure.projects.ProjectRef
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProjectRowTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun translateButtonOpensTranslationWithoutOpeningEditor() {
        var translated = false
        var opened = false
        rule.setContent {
            MaterialTheme {
                ProjectRow(
                    project = ProjectRef(
                        id = "project",
                        fileUri = "content://project/quest.json",
                        fileName = "quest.json",
                        title = "Test",
                        author = "Author",
                        modifiedAt = 0L,
                    ),
                    onOpen = { opened = true },
                    onTranslate = { translated = true },
                    onDuplicate = {},
                    onDelete = {},
                )
            }
        }

        rule.onNodeWithText("Translate").performClick()

        rule.runOnIdle {
            assertTrue(translated)
            assertFalse(opened)
        }
    }
}
