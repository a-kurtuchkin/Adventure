package com.myapp.adventure.data

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorIdRulesTest {

    @Test
    fun sceneSlugEnforcesGrammarAndLength() {
        assertEquals("hello_world", safeSceneIdBase("Hello World"))
        assertEquals("scene_123_start", safeSceneIdBase("123 Start!"))
        assertEquals("scene", safeSceneIdBase("---"))

        val long = safeSceneIdBase("a".repeat(100))
        assertEquals(64, long.length)
        assertTrue(isValidSceneId(long))
    }

    @Test
    fun sceneIdCollisionsGetSuffixesWithinLimit() {
        assertEquals("start_2", uniqueSceneId("start", setOf("start")))
        assertEquals(
            "start_3",
            uniqueSceneId("start", setOf("start", "start_2")),
        )

        val base = "a".repeat(64)
        val collision = uniqueSceneId(base, setOf(base))
        assertEquals(64, collision.length)
        assertTrue(isValidSceneId(collision))
        assertNotEquals(base, collision)
    }

    @Test
    fun choiceIdsHaveCanonicalShapeAndAvoidCollisions() {
        val first = uniqueChoiceId(emptySet(), Random(0))
        val second = uniqueChoiceId(setOf(first), Random(0))

        assertTrue(isValidChoiceId(first))
        assertTrue(isValidChoiceId(second))
        assertNotEquals(first, second)
        assertFalse(isValidChoiceId("c7f3"))
        assertFalse(isValidChoiceId("7f3kk"))
    }

    @Test
    fun legacySceneIdsAreMigratedWithAllReferences() {
        val start = EditorScene(
            id = "Bad Id",
            title = "Bad Id",
            choices = mutableListOf(EditorChoice(nextSceneId = "Target Scene")),
        )
        val target = EditorScene(
            id = "Target Scene",
            title = "Target Scene",
            mergeSources = listOf("Bad Id"),
        )
        val template = EditorTemplate(id = "tpl", nextSceneId = "Target Scene")

        val renamed = migrateSceneIds(listOf(start, target), listOf(template))

        assertEquals("bad_id", start.id)
        assertEquals("bad_id", start.title)
        assertEquals("target_scene", target.id)
        assertEquals("bad_id", renamed["Bad Id"])
        assertEquals("target_scene", renamed["Target Scene"])
        assertEquals("target_scene", start.choices.single().nextSceneId)
        assertEquals(listOf("bad_id"), target.mergeSources)
        assertEquals("target_scene", template.nextSceneId)
        assertTrue(isValidSceneId(start.id))
        assertTrue(isValidSceneId(target.id))
    }

    @Test
    fun sceneRenamesAreAppliedSimultaneously() {
        val first = EditorScene(
            id = "Bad Id",
            title = "Bad Id",
            choices = mutableListOf(EditorChoice(nextSceneId = "Bad Id")),
        )
        val second = EditorScene(
            id = "bad_id",
            title = "bad_id",
            choices = mutableListOf(EditorChoice(nextSceneId = "bad_id")),
        )

        migrateSceneIds(listOf(first, second))

        assertEquals("bad_id", first.id)
        assertEquals("bad_id_2", second.id)
        assertEquals("bad_id", first.choices.single().nextSceneId)
        assertEquals("bad_id_2", second.choices.single().nextSceneId)
    }

    @Test
    fun stableChoiceIdsPreserveValidAndMigrateInvalidDuplicates() {
        val scene = EditorScene(
            choices = mutableListOf(
                EditorChoice(id = "c7f3k"),
                EditorChoice(id = ""),
                EditorChoice(id = "legacy"),
                EditorChoice(id = "c7f3k"),
            ),
        )

        assertTrue(ensureStableChoiceIds(scene))

        val ids = scene.choices.map { it.id }
        assertEquals("c7f3k", ids[0])
        assertTrue(ids.all(::isValidChoiceId))
        assertEquals(ids.size, ids.toSet().size)
    }
}
