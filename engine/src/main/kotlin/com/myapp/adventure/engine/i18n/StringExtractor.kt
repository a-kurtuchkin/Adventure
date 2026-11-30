package com.myapp.adventure.engine.i18n

import com.myapp.adventure.engine.ir.Adventure

public data class ExtractedString(
    public val id: StringId,
    public val text: String,
)

public fun extractStrings(adventure: Adventure): List<ExtractedString> {
    val result = mutableListOf<ExtractedString>()
    fun add(id: StringId, text: String) {
        if (text.isNotBlank()) result += ExtractedString(id, text)
    }

    add(StringId.adventureTitle(), adventure.title)
    add(StringId.adventureDescription(), adventure.description)

    for (chapter in adventure.chapters) {
        add(StringId.chapterTitle(chapter.id), chapter.title)
        for (scene in chapter.scenes) {
            add(StringId.sceneText(scene.id.value), scene.text)
            for (choice in scene.choices) {
                add(
                    StringId.choiceText(scene.id.value, choice.id.value),
                    choice.text,
                )
            }
        }
    }

    adventure.deathScene?.let { death ->
        add(StringId.deathText(death.id.value), death.text)
    }

    for (tag in adventure.tags) {
        add(StringId.tagDisplayName(tag.name), tag.displayName)
    }

    return result
}
