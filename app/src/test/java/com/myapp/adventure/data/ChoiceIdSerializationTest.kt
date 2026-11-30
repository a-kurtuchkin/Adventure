package com.myapp.adventure.data

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoiceIdSerializationTest {

    private val gson = Gson()

    @Test
    fun choiceIdRoundTripsThroughAdventureJson() {
        val choice = Choice(
            id = "c7f3k",
            text = "Open the gate",
            nextScene = "gate",
        )

        val json = gson.toJson(choice)

        assertTrue(json.contains("\"id\":\"c7f3k\""))
        assertEquals("c7f3k", gson.fromJson(json, Choice::class.java).id)
    }

    @Test
    fun legacyChoiceWithoutIdLoadsAsNull() {
        val json = """{"text":"Open the gate","next_scene":"gate"}"""

        assertNull(gson.fromJson(json, Choice::class.java).id)
    }

    @Test
    fun absentChoiceIdIsNotWritten() {
        val json = gson.toJson(Choice(text = "Open the gate", nextScene = "gate"))

        assertFalse(json.contains("\"id\""))
    }

    @Test
    fun idStateFlagsSurviveDraftRoundTrip() {
        val draft = EditorDraft(idsFrozen = true, idsNeedSave = true)

        val restored = gson.fromJson(gson.toJson(draft), EditorDraft::class.java)

        assertTrue(restored.idsFrozen)
        assertTrue(restored.idsNeedSave)
    }

    @Test
    fun choiceIdSurvivesEditorDraftRoundTripAndDeepCopy() {
        val scene = EditorScene(
            uid = "scene-uid",
            id = "gate",
            title = "Gate",
            choices = mutableListOf(
                EditorChoice(
                    uid = "choice-uid",
                    id = "c7f3k",
                    text = "Open the gate",
                    nextSceneId = "yard",
                ),
            ),
        )
        val draft = EditorDraft(title = "T", scenes = listOf(scene))

        val restored = gson.fromJson(gson.toJson(draft), EditorDraft::class.java)

        assertEquals("c7f3k", restored.scenes.single().choices.single().id)
        assertEquals("c7f3k", scene.deepCopy().choices.single().id)
    }
}
