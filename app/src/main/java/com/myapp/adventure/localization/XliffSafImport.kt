package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri

object XliffSafImport {

    fun read(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
    }.getOrNull()
}
