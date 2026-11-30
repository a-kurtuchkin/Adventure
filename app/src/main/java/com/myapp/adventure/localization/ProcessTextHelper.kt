package com.myapp.adventure.localization

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

object ProcessTextHelper {

    fun buildIntent(text: String): Intent =
        Intent(Intent.ACTION_PROCESS_TEXT)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_PROCESS_TEXT, text)
            .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false)

    fun isAvailable(context: Context): Boolean {
        val intent = buildIntent("")
        return context.packageManager
            .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .isNotEmpty()
    }

    fun extractResult(resultCode: Int, data: Intent?): String? {
        if (resultCode != Activity.RESULT_OK || data == null) return null
        val result = data.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            ?: data.getStringExtra(Intent.EXTRA_PROCESS_TEXT)
        return result?.takeIf { it.isNotBlank() }
    }
}
