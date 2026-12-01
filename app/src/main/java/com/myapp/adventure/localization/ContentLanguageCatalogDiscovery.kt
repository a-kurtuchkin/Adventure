package com.myapp.adventure.localization

import android.content.Context
import com.myapp.adventure.utils.QuestStorage

/** Locale tags that have at least one catalog in the current library. */
object ContentLanguageCatalogDiscovery {

    fun discoverLocales(context: Context): List<String> {
        val locales = linkedSetOf<String>()
        for (base in listOf(QuestStorage.ADVENTURES_DIR, QuestStorage.NEW_ADVENTURES_DIR)) {
            for (folder in QuestStorage.listQuestFolders(context, base)) {
                locales += LocalizationCatalogStore.listLocales(context, folder.questFileUri)
            }
        }
        return locales.sorted()
    }
}
