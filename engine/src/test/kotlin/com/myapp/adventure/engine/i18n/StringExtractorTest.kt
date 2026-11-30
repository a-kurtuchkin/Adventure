package com.myapp.adventure.engine.i18n

import com.myapp.adventure.engine.ir.Adventure
import com.myapp.adventure.engine.ir.Chapter
import com.myapp.adventure.engine.ir.Choice
import com.myapp.adventure.engine.ir.ChoiceId
import com.myapp.adventure.engine.ir.ChoiceTemplate
import com.myapp.adventure.engine.ir.DeathScene
import com.myapp.adventure.engine.ir.Scene
import com.myapp.adventure.engine.ir.SceneId
import com.myapp.adventure.engine.ir.TagDefinition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StringExtractorTest {

    @Test
    fun `extracts translatable fields in structural order`() {
        val adventure = Adventure(
            title = "Adventure",
            author = "Author",
            description = "Description",
            choiceTemplates = listOf(
                ChoiceTemplate(
                    id = "tpl",
                    text = "Template text",
                    nextScene = SceneId("start"),
                ),
            ),
            tags = listOf(
                TagDefinition("sword", "Sword"),
                TagDefinition("hidden", " "),
            ),
            deathScene = DeathScene(SceneId("death_scene"), "You died"),
            startScene = SceneId("start"),
            chapters = listOf(
                Chapter(
                    id = "chapter_1",
                    title = "Chapter One",
                    scenes = listOf(
                        Scene(
                            id = SceneId("start"),
                            text = "Scene text",
                            choices = listOf(
                                Choice(
                                    id = ChoiceId("c7f3k"),
                                    text = "Choice one",
                                    nextScene = SceneId("start"),
                                ),
                                Choice(
                                    id = ChoiceId("c0000"),
                                    text = "   ",
                                    nextScene = SceneId("start"),
                                ),
                            ),
                        ),
                        Scene(
                            id = SceneId("empty"),
                            text = "",
                            choices = listOf(
                                Choice(
                                    id = ChoiceId("c0001"),
                                    text = "Choice two",
                                    nextScene = SceneId("empty"),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val extracted = extractStrings(adventure)

        assertEquals(
            listOf(
                "adventure.title",
                "adventure.description",
                "chapter.chapter_1.title",
                "scene.start.text",
                "scene.start.choice.c7f3k.text",
                "scene.empty.choice.c0001.text",
                "death.death_scene.text",
                "tag.sword.display_name",
            ),
            extracted.map { it.id.value },
        )
        assertEquals(
            listOf(
                "Adventure",
                "Description",
                "Chapter One",
                "Scene text",
                "Choice one",
                "Choice two",
                "You died",
                "Sword",
            ),
            extracted.map { it.text },
        )
        assertFalse(extracted.any { it.text == "Author" })
        assertFalse(extracted.any { it.text == "Template text" })
        assertFalse(extracted.any { it.text == "   " })
    }

    @Test
    fun `keys do not depend on source text`() {
        val first = singleSceneAdventure(
            title = "First title",
            sceneText = "First scene",
            choiceText = "First choice",
        )
        val second = singleSceneAdventure(
            title = "Second title",
            sceneText = "Second scene",
            choiceText = "Second choice",
        )

        assertEquals(
            extractStrings(first).map { it.id },
            extractStrings(second).map { it.id },
        )
        assertEquals(
            listOf("First title", "Chapter", "First scene", "First choice"),
            extractStrings(first).map { it.text },
        )
    }

    @Test
    fun `builds canonical keys from stable ids`() {
        assertEquals("adventure.title", StringId.adventureTitle().value)
        assertEquals("adventure.description", StringId.adventureDescription().value)
        assertEquals(
            "chapter.chapter_1.title",
            StringId.chapterTitle("chapter_1").value,
        )
        assertEquals("scene.forest.text", StringId.sceneText("forest").value)
        assertEquals(
            "scene.forest.choice.c7f3k.text",
            StringId.choiceText("forest", "c7f3k").value,
        )
        assertEquals(
            "death.death_scene.text",
            StringId.deathText("death_scene").value,
        )
        assertEquals(
            "tag.sword.display_name",
            StringId.tagDisplayName("sword").value,
        )
    }

    @Test
    fun `validates content keys only`() {
        assertTrue(StringId.isValidKey("adventure.title"))
        assertTrue(StringId.isValidKey("adventure.description"))
        assertTrue(StringId.isValidKey("chapter.chapter_1.title"))
        assertTrue(StringId.isValidKey("scene.forest.text"))
        assertTrue(StringId.isValidKey("scene.forest.choice.c7f3k.text"))
        assertTrue(StringId.isValidKey("death.death_scene.text"))
        assertTrue(StringId.isValidKey("tag.sword.display_name"))
        assertFalse(StringId.isValidKey("hud.health"))
        assertFalse(StringId.isValidKey("scene.forest.choice.text"))
        assertFalse(StringId.isValidKey("scene..text"))
    }

    @Test
    fun `blank source fields produce no units`() {
        val adventure = Adventure(
            title = " ",
            description = "",
            tags = listOf(TagDefinition("empty", " ")),
            deathScene = DeathScene(SceneId("death_scene"), ""),
            startScene = SceneId("start"),
            chapters = listOf(
                Chapter(
                    id = "chapter_1",
                    title = "",
                    scenes = listOf(
                        Scene(
                            id = SceneId("start"),
                            text = " ",
                            choices = listOf(
                                Choice(
                                    id = ChoiceId("c0000"),
                                    text = "",
                                    nextScene = SceneId("start"),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        assertTrue(extractStrings(adventure).isEmpty())
    }

    private fun singleSceneAdventure(
        title: String,
        sceneText: String,
        choiceText: String,
    ): Adventure = Adventure(
        title = title,
        startScene = SceneId("start"),
        chapters = listOf(
            Chapter(
                id = "chapter_1",
                title = "Chapter",
                scenes = listOf(
                    Scene(
                        id = SceneId("start"),
                        text = sceneText,
                        choices = listOf(
                            Choice(
                                id = ChoiceId("c7f3k"),
                                text = choiceText,
                                nextScene = SceneId("start"),
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )
}
