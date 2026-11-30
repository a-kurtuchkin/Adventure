package com.myapp.adventure.data

import kotlin.random.Random

private val SCENE_ID_REGEX = Regex("[a-z][a-z0-9_-]{0,63}")
private val CHOICE_ID_REGEX = Regex("c[a-z0-9]{4}")
private val NON_SLUG_CHARS = Regex("[^a-z0-9_-]")
private const val MAX_SCENE_ID_LENGTH = 64
private const val CHOICE_ID_BODY_LENGTH = 4
private const val CHOICE_ID_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"

fun isValidSceneId(id: String): Boolean = SCENE_ID_REGEX.matches(id)

fun isValidChoiceId(id: String): Boolean = CHOICE_ID_REGEX.matches(id)

fun safeSceneIdBase(raw: String): String {
    val normalized = raw
        .lowercase()
        .replace(NON_SLUG_CHARS, "_")
        .trim('_', '-')
        .ifEmpty { "scene" }
    val prefixed = if (normalized.first() in 'a'..'z') {
        normalized
    } else {
        "scene_$normalized"
    }
    return prefixed
        .take(MAX_SCENE_ID_LENGTH)
        .trimEnd('_', '-')
        .ifEmpty { "scene" }
}

fun uniqueSceneId(base: String, usedIds: Set<String>): String {
    val safeBase = safeSceneIdBase(base)
    if (safeBase !in usedIds) return safeBase

    var suffixNumber = 2
    while (true) {
        val suffix = "_$suffixNumber"
        val prefix = safeBase
            .take(MAX_SCENE_ID_LENGTH - suffix.length)
            .trimEnd('_', '-')
            .ifEmpty { "scene" }
        val candidate = prefix + suffix
        if (candidate !in usedIds) return candidate
        suffixNumber++
    }
}

fun uniqueChoiceId(
    usedIds: Set<String>,
    random: Random = Random.Default,
): String {
    while (true) {
        val id = buildString(CHOICE_ID_BODY_LENGTH + 1) {
            append('c')
            repeat(CHOICE_ID_BODY_LENGTH) {
                append(CHOICE_ID_ALPHABET[random.nextInt(CHOICE_ID_ALPHABET.length)])
            }
        }
        if (id !in usedIds) return id
    }
}

fun ensureStableChoiceIds(scene: EditorScene): Boolean {
    val usedIds = mutableSetOf<String>()
    var changed = false
    for (choice in scene.choices) {
        val id = choice.id
        if (isValidChoiceId(id) && id !in usedIds) {
            usedIds += id
        } else {
            choice.id = uniqueChoiceId(usedIds)
            usedIds += choice.id
            changed = true
        }
    }
    return changed
}

fun applySceneIdRenames(
    scenes: List<EditorScene>,
    templates: List<EditorTemplate>,
    renamed: Map<String, String>,
): Int {
    if (renamed.isEmpty()) return 0
    var updated = 0
    for (scene in scenes) {
        for (choice in scene.choices) {
            val replacement = renamed[choice.nextSceneId] ?: continue
            choice.nextSceneId = replacement
            updated++
        }
        scene.mergeSources = scene.mergeSources.map { source ->
            val replacement = renamed[source] ?: return@map source
            updated++
            replacement
        }
    }
    for (template in templates) {
        val replacement = renamed[template.nextSceneId] ?: continue
        template.nextSceneId = replacement
        updated++
    }
    return updated
}

fun migrateSceneIds(
    scenes: List<EditorScene>,
    templates: List<EditorTemplate> = emptyList(),
): Map<String, String> {
    val usedIds = mutableSetOf<String>()
    val renamed = linkedMapOf<String, String>()
    for (scene in scenes) {
        val oldId = scene.id
        val newId = if (isValidSceneId(oldId) && oldId !in usedIds) {
            oldId
        } else {
            uniqueSceneId(safeSceneIdBase(oldId.ifBlank { "scene" }), usedIds)
        }
        if (newId != oldId) {
            scene.id = newId
            if (scene.title == oldId) {
                scene.title = newId
            }
            if (oldId.isNotEmpty() && oldId !in renamed) {
                renamed[oldId] = newId
            }
        }
        usedIds += newId
    }

    applySceneIdRenames(scenes, templates, renamed)
    return renamed
}
