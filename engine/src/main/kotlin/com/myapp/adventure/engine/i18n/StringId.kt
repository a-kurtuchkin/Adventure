package com.myapp.adventure.engine.i18n

import kotlin.jvm.JvmInline

@JvmInline
public value class StringId(public val value: String) {
    public companion object {
        private val CHAPTER_TITLE = Regex("^chapter\\.[^.]+\\.title$")
        private val SCENE_TEXT = Regex("^scene\\.[^.]+\\.text$")
        private val CHOICE_TEXT = Regex("^scene\\.[^.]+\\.choice\\.[^.]+\\.text$")
        private val DEATH_TEXT = Regex("^death\\.[^.]+\\.text$")
        private val TAG_DISPLAY_NAME = Regex("^tag\\.[^.]+\\.display_name$")

        public fun isValidKey(value: String): Boolean =
            value == "adventure.title" ||
                value == "adventure.description" ||
                CHAPTER_TITLE.matches(value) ||
                SCENE_TEXT.matches(value) ||
                CHOICE_TEXT.matches(value) ||
                DEATH_TEXT.matches(value) ||
                TAG_DISPLAY_NAME.matches(value)

        public fun adventureTitle(): StringId = StringId("adventure.title")

        public fun adventureDescription(): StringId = StringId("adventure.description")

        public fun chapterTitle(chapterId: String): StringId =
            StringId("chapter.$chapterId.title")

        public fun sceneText(sceneId: String): StringId = StringId("scene.$sceneId.text")

        public fun choiceText(sceneId: String, choiceId: String): StringId =
            StringId("scene.$sceneId.choice.$choiceId.text")

        public fun deathText(deathSceneId: String): StringId =
            StringId("death.$deathSceneId.text")

        public fun tagDisplayName(tagName: String): StringId =
            StringId("tag.$tagName.display_name")
    }
}
