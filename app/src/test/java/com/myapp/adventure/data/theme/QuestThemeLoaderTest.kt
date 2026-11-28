package com.myapp.adventure.data.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestThemeLoaderTest {

    @Test
    fun `valid theme parses and reports no structural error`() {
        val result = QuestThemeLoader.parse(validTheme())

        assertNull(result.error)
        assertNotNull(result.theme)
        assertEquals("Старая книга", result.theme?.displayName)
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun `unknown schema is rejected`() {
        val result = QuestThemeLoader.parse(validTheme(schema = 99))

        assertNull(result.theme)
        assertTrue(result.error.orEmpty().contains("schema_version"))
    }

    @Test
    fun `invalid id is rejected`() {
        val result = QuestThemeLoader.parse(validTheme(id = "Bad Id"))

        assertNull(result.theme)
        assertTrue(result.error.orEmpty().contains("invalid id"))
    }

    @Test
    fun `unsafe asset path is removed with warning`() {
        val result = QuestThemeLoader.parse(validTheme(asset = "../outside.png"))

        assertNotNull(result.theme)
        assertNull(result.theme?.assets?.backgroundImage)
        assertTrue(result.warnings.any { it.contains("unsafe background_image") })
    }

    @Test
    fun `low contrast is a warning, not a crash`() {
        val result = QuestThemeLoader.parse(
            validTheme().replace("#1C1410", "#FAF5EA")
        )

        assertNotNull(result.theme)
        assertTrue(result.warnings.any { it.contains("contrast") })
    }

    private fun validTheme(
        schema: Int = 1,
        id: String = "author_old_book",
        asset: String = "assets/paper.png",
    ): String = """
        {
          "schema_version": $schema,
          "id": "$id",
          "display_name": "Старая книга",
          "light": {
            "background": "#FAF5EA",
            "text": "#1C1410",
            "muted": "#5D4037",
            "accent": "#5D4037",
            "choice_background": "#EFE5D5",
            "choice_text": "#1C1410",
            "choice_border": "#A1887F",
            "hud_background": "#EFE5D5",
            "hud_text": "#1C1410",
            "divider": "#D7CCC8",
            "selection": "#5D4037",
            "warning": "#8F5000"
          },
          "dark": {
            "background": "#000000",
            "text": "#E8DBC8",
            "muted": "#B0A398",
            "accent": "#D4B896",
            "choice_background": "#1C1815",
            "choice_text": "#E8DBC8",
            "choice_border": "#8A7D70",
            "hud_background": "#1C1815",
            "hud_text": "#E8DBC8",
            "divider": "#3A342E",
            "selection": "#D4B896",
            "warning": "#F0B060"
          },
          "typography": {
            "font_family_id": "serif",
            "base_scale": 1.05,
            "line_height_scale": 1.10
          },
          "shapes": {
            "cornerSmall": 3,
            "cornerMedium": 6,
            "cornerLarge": 12
          },
          "spacing": {
            "xs": 4,
            "sm": 8,
            "md": 16,
            "lg": 24,
            "xl": 32
          },
          "assets": {
            "background_image": "$asset"
          }
        }
    """
}
