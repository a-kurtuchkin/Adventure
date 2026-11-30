package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import com.myapp.adventure.utils.QuestStorage
import java.util.Locale

sealed interface ContentLanguageSelection {
    data object SameAsApp : ContentLanguageSelection
    data object Original : ContentLanguageSelection
    data class Locale(val tag: String) : ContentLanguageSelection
}

data class ContentLanguageResolution(
    val resolvedTag: String?,
    val clearStoredSelection: Boolean = false,
)

data class ResolvedContentLanguage(
    val questId: String,
    val sourceLocale: String?,
    val appLocale: String,
    val catalogLocales: List<String>,
    val selection: ContentLanguageSelection,
    val resolvedTag: String?,
)

fun resolveStoredContentLanguage(
    context: Context,
    questFileUri: Uri,
    appLocale: String,
): ResolvedContentLanguage {
    val metadata = LocalizationMetadataStore.load(context, questFileUri)
    val sourceLocale = (metadata as? LocalizationMetadataResult.Loaded)
        ?.metadata
        ?.sourceLocale
    val catalogLocales = LocalizationCatalogStore.listLocales(context, questFileUri)
    val questId = QuestStorage.questIdForFile(context, questFileUri)
        ?: questFileUri.toString()
    val stored = ContentLanguagePreferenceStore.get(context, questId)
    val resolved = resolveContentLanguage(
        selection = stored,
        appLocale = appLocale,
        sourceLocale = sourceLocale,
        catalogLocales = catalogLocales,
    )
    if (resolved.clearStoredSelection) {
        ContentLanguagePreferenceStore.clear(context, questId)
    }
    return ResolvedContentLanguage(
        questId = questId,
        sourceLocale = sourceLocale,
        appLocale = appLocale,
        catalogLocales = catalogLocales,
        selection = if (resolved.clearStoredSelection) {
            ContentLanguageSelection.SameAsApp
        } else {
            stored
        },
        resolvedTag = resolved.resolvedTag,
    )
}

object ContentLanguagePreferenceStore {

    private const val PREFS = "content_language_prefs"
    private const val KEY_PREFIX = "quest:"

    fun get(context: Context, questId: String): ContentLanguageSelection {
        val raw = prefs(context).getString(key(questId), null) ?: return ContentLanguageSelection.SameAsApp
        return when {
            raw == "source" -> ContentLanguageSelection.Original
            raw.startsWith("locale:") -> {
                val tag = LocalizationLocale.canonicalize(raw.removePrefix("locale:"))
                if (tag == null) ContentLanguageSelection.SameAsApp else ContentLanguageSelection.Locale(tag)
            }
            else -> ContentLanguageSelection.SameAsApp
        }
    }

    fun set(context: Context, questId: String, selection: ContentLanguageSelection) {
        prefs(context).edit {
            when (selection) {
                ContentLanguageSelection.SameAsApp -> remove(key(questId))
                ContentLanguageSelection.Original -> putString(key(questId), "source")
                is ContentLanguageSelection.Locale -> {
                    val tag = LocalizationLocale.canonicalize(selection.tag)
                    if (tag == null) {
                        remove(key(questId))
                    } else {
                        putString(key(questId), "locale:$tag")
                    }
                }
            }
        }
    }

    fun clear(context: Context, questId: String) {
        prefs(context).edit { remove(key(questId)) }
    }

    private fun key(questId: String): String = KEY_PREFIX + questId

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

fun resolveContentLanguage(
    selection: ContentLanguageSelection,
    appLocale: String,
    sourceLocale: String?,
    catalogLocales: Collection<String>,
): ContentLanguageResolution {
    val app = LocalizationLocale.canonicalize(appLocale)
    val source = sourceLocale?.let(LocalizationLocale::canonicalize)
    val catalogs = catalogLocales.mapNotNull(LocalizationLocale::canonicalize).toSet()

    val sameAsApp = when {
        source == null -> null
        app == null -> source
        app == source -> source
        app in catalogs -> app
        else -> source
    }

    return when (selection) {
        ContentLanguageSelection.SameAsApp -> ContentLanguageResolution(sameAsApp)
        ContentLanguageSelection.Original -> ContentLanguageResolution(source)
        is ContentLanguageSelection.Locale -> {
            val requested = LocalizationLocale.canonicalize(selection.tag)
            when {
                source == null -> ContentLanguageResolution(
                    resolvedTag = null,
                    clearStoredSelection = true,
                )
                requested == null || requested == source || requested !in catalogs ->
                    ContentLanguageResolution(
                        resolvedTag = sameAsApp,
                        clearStoredSelection = true,
                    )
                else -> ContentLanguageResolution(requested)
            }
        }
    }
}

fun contentLanguageLabel(
    tag: String?,
    inLocale: Locale = Locale.getDefault(),
): String? = tag?.let { LocalizationLocale.displayName(it, inLocale) }
