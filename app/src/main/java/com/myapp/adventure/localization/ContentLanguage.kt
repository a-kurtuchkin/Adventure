package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import com.myapp.adventure.utils.QuestStorage
import java.util.Locale

sealed interface ContentLanguageSelection {
    /** No per-quest override: follow the app-wide quest language setting. */
    data object Default : ContentLanguageSelection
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
    val globalSelection: ContentLanguageSelection,
    val globalResolvedTag: String?,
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
    val globalSelection = GlobalContentLanguagePreferenceStore.get(context)
    val resolved = resolveContentLanguage(
        selection = stored,
        appLocale = appLocale,
        sourceLocale = sourceLocale,
        catalogLocales = catalogLocales,
        globalSelection = globalSelection,
    )
    if (resolved.clearStoredSelection) {
        ContentLanguagePreferenceStore.clear(context, questId)
    }
    val globalResolved = resolveContentLanguage(
        selection = ContentLanguageSelection.Default,
        appLocale = appLocale,
        sourceLocale = sourceLocale,
        catalogLocales = catalogLocales,
        globalSelection = globalSelection,
    )
    return ResolvedContentLanguage(
        questId = questId,
        sourceLocale = sourceLocale,
        appLocale = appLocale,
        catalogLocales = catalogLocales,
        selection = if (resolved.clearStoredSelection) {
            ContentLanguageSelection.Default
        } else {
            stored
        },
        resolvedTag = resolved.resolvedTag,
        globalSelection = globalSelection,
        globalResolvedTag = globalResolved.resolvedTag,
    )
}

object ContentLanguagePreferenceStore {

    private const val PREFS = "content_language_prefs"
    private const val KEY_PREFIX = "quest:"

    fun get(context: Context, questId: String): ContentLanguageSelection {
        val raw = prefs(context).getString(key(questId), null)
            ?: return ContentLanguageSelection.Default
        return when {
            raw == "app" -> ContentLanguageSelection.SameAsApp
            raw == "source" -> ContentLanguageSelection.Original
            raw.startsWith("locale:") -> {
                val tag = LocalizationLocale.canonicalize(raw.removePrefix("locale:"))
                if (tag == null) ContentLanguageSelection.Default else ContentLanguageSelection.Locale(tag)
            }
            else -> ContentLanguageSelection.Default
        }
    }

    fun set(context: Context, questId: String, selection: ContentLanguageSelection) {
        prefs(context).edit {
            when (selection) {
                ContentLanguageSelection.Default -> remove(key(questId))
                ContentLanguageSelection.SameAsApp -> putString(key(questId), "app")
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

/** App-wide fallback used by quests without an explicit card selection. */
object GlobalContentLanguagePreferenceStore {

    const val PREFS_NAME = "content_language_prefs"
    const val SELECTION_KEY = "global_selection"

    fun get(context: Context): ContentLanguageSelection {
        val raw = prefs(context).getString(SELECTION_KEY, null)
            ?: return ContentLanguageSelection.SameAsApp
        return when {
            raw == "source" -> ContentLanguageSelection.Original
            raw.startsWith("locale:") -> {
                val tag = LocalizationLocale.canonicalize(raw.removePrefix("locale:"))
                if (tag == null) {
                    ContentLanguageSelection.SameAsApp
                } else {
                    ContentLanguageSelection.Locale(tag)
                }
            }
            else -> ContentLanguageSelection.SameAsApp
        }
    }

    fun set(context: Context, selection: ContentLanguageSelection) {
        prefs(context).edit {
            when (selection) {
                ContentLanguageSelection.Default,
                ContentLanguageSelection.SameAsApp -> remove(SELECTION_KEY)
                ContentLanguageSelection.Original -> putString(SELECTION_KEY, "source")
                is ContentLanguageSelection.Locale -> {
                    val tag = LocalizationLocale.canonicalize(selection.tag)
                    if (tag == null) {
                        remove(SELECTION_KEY)
                    } else {
                        putString(SELECTION_KEY, "locale:$tag")
                    }
                }
            }
        }
    }

    fun clear(context: Context) {
        prefs(context).edit { remove(SELECTION_KEY) }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

fun resolveContentLanguage(
    selection: ContentLanguageSelection,
    appLocale: String,
    sourceLocale: String?,
    catalogLocales: Collection<String>,
    globalSelection: ContentLanguageSelection = ContentLanguageSelection.SameAsApp,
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
    val globalTag = resolveGlobalTag(
        globalSelection = globalSelection,
        sameAsApp = sameAsApp,
        source = source,
        catalogs = catalogs,
    )

    return when (selection) {
        ContentLanguageSelection.Default -> ContentLanguageResolution(globalTag)
        ContentLanguageSelection.SameAsApp -> ContentLanguageResolution(sameAsApp)
        ContentLanguageSelection.Original -> ContentLanguageResolution(source)
        is ContentLanguageSelection.Locale -> {
            val requested = LocalizationLocale.canonicalize(selection.tag)
            when {
                source == null -> ContentLanguageResolution(
                    resolvedTag = null,
                    clearStoredSelection = true,
                )
                requested == null || requested !in catalogs ->
                    ContentLanguageResolution(
                        resolvedTag = globalTag,
                        clearStoredSelection = true,
                    )
                requested == source -> ContentLanguageResolution(source)
                else -> ContentLanguageResolution(requested)
            }
        }
    }
}

private fun resolveGlobalTag(
    globalSelection: ContentLanguageSelection,
    sameAsApp: String?,
    source: String?,
    catalogs: Set<String>,
): String? = when (globalSelection) {
    ContentLanguageSelection.Default,
    ContentLanguageSelection.SameAsApp -> sameAsApp
    ContentLanguageSelection.Original -> source
    is ContentLanguageSelection.Locale -> {
        val requested = LocalizationLocale.canonicalize(globalSelection.tag)
        when {
            source == null -> null
            requested == null || requested == source -> source
            requested in catalogs -> requested
            else -> sameAsApp
        }
    }
}

fun contentLanguageLabel(
    tag: String?,
    inLocale: Locale = Locale.getDefault(),
): String? = tag?.let { LocalizationLocale.displayName(it, inLocale) }
