package com.myapp.adventure.data.theme

data class QuestThemePreset(
    val key: String,
    val name: String,
    val light: ReaderColors,
    val dark: ReaderColors,
)

object QuestThemePresets {

    private fun colors(
        background: Long,
        text: Long,
        muted: Long,
        accent: Long,
        choiceBackground: Long,
        choiceText: Long,
        choiceBorder: Long,
        hudBackground: Long,
        hudText: Long,
        divider: Long,
        selection: Long,
        warning: Long,
    ) = ReaderColors(
        background = background,
        text = text,
        muted = muted,
        accent = accent,
        choiceBackground = choiceBackground,
        choiceText = choiceText,
        choiceBorder = choiceBorder,
        hudBackground = hudBackground,
        hudText = hudText,
        divider = divider,
        selection = selection,
        warning = warning,
    )

    val Paper = QuestThemePreset(
        key = "paper",
        name = "Бумага",
        light = colors(
            0xFFFAF5EAL, 0xFF1C1410L, 0xFF5D4037L, 0xFF5D4037L,
            0xFFEFE5D5L, 0xFF1C1410L, 0xFFA1887FL, 0xFFEFE5D5L,
            0xFF1C1410L, 0xFFD7CCC8L, 0xFF5D4037L, 0xFF8F5000L,
        ),
        dark = colors(
            0xFF000000L, 0xFFE8DBC8L, 0xFFB0A398L, 0xFFD4B896L,
            0xFF1C1815L, 0xFFE8DBC8L, 0xFF8A7D70L, 0xFF1C1815L,
            0xFFE8DBC8L, 0xFF3A342EL, 0xFFD4B896L, 0xFFF0B060L,
        ),
    )

    val Blue = QuestThemePreset(
        key = "blue",
        name = "Синий",
        light = colors(
            0xFFE8F2FFL, 0xFF0B2545L, 0xFF2F5D8AL, 0xFF0B6E4FL,
            0xFFCFE5FFL, 0xFF0B2545L, 0xFF4A7DB5L, 0xFFB7D6F5L,
            0xFF06203DL, 0xFF9DBBDAL, 0xFF0B6E4FL, 0xFFB35C00L,
        ),
        dark = colors(
            0xFF071326L, 0xFFE6F1FFL, 0xFFA8C4E0L, 0xFF6FE3B0L,
            0xFF10233FL, 0xFFE6F1FFL, 0xFF3F6A99L, 0xFF10233FL,
            0xFFE6F1FFL, 0xFF233A58L, 0xFF6FE3B0L, 0xFFFFB86BL,
        ),
    )

    val Night = QuestThemePreset(
        key = "night",
        name = "Ночь",
        light = colors(
            0xFFF3F0FFL, 0xFF201A3DL, 0xFF62558AL, 0xFF6D4AC7L,
            0xFFE4DEFFL, 0xFF201A3DL, 0xFF9A8BC4L, 0xFFE4DEFFL,
            0xFF201A3DL, 0xFFCFC7E8L, 0xFF6D4AC7L, 0xFF9A4F00L,
        ),
        dark = colors(
            0xFF0D0A1AL, 0xFFEDE8FFL, 0xFFB7A8E0L, 0xFFB69CFFL,
            0xFF1C1535L, 0xFFEDE8FFL, 0xFF64518FL, 0xFF1C1535L,
            0xFFEDE8FFL, 0xFF352B56L, 0xFFB69CFFL, 0xFFFFB86BL,
        ),
    )

    val all = listOf(Paper, Blue, Night)

    fun defaultFor(project: String): QuestThemeConfig = QuestThemeConfig(
        schemaVersion = QuestThemeLoader.CURRENT_SCHEMA_VERSION,
        id = "author_" + project.hashCode().toUInt().toString(16),
        displayName = "Тема: $project",
        light = Paper.light,
        dark = Paper.dark,
        typography = ReaderTypography(fontFamilyId = "serif"),
        shapes = ThemeShapes.Default,
        spacing = ThemeSpacing.Default,
        assets = ReaderAssets.Default,
    )
}
