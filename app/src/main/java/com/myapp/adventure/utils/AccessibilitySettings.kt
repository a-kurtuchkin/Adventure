package com.myapp.adventure.utils

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AccessibilitySettings(
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
)

object AccessibilitySettingsManager {

    private const val PREFS_NAME = "accessibility_prefs"
    private const val KEY_HIGH_CONTRAST = "high_contrast"
    private const val KEY_REDUCE_MOTION = "reduce_motion"

    private val _settings = MutableStateFlow(AccessibilitySettings())
    val settings: StateFlow<AccessibilitySettings> = _settings.asStateFlow()

    @Volatile
    private var initialized = false

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        val prefs = prefs(context.applicationContext)
        _settings.value = AccessibilitySettings(
            highContrast = prefs.getBoolean(KEY_HIGH_CONTRAST, false),
            reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, false),
        )
        initialized = true
    }

    fun getSettings(context: Context): AccessibilitySettings {
        initialize(context.applicationContext)
        return _settings.value
    }

    fun setHighContrast(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        initialize(appContext)
        prefs(appContext).edit {
            putBoolean(KEY_HIGH_CONTRAST, enabled)
        }
        _settings.value = _settings.value.copy(highContrast = enabled)
    }

    fun setReduceMotion(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        initialize(appContext)
        prefs(appContext).edit {
            putBoolean(KEY_REDUCE_MOTION, enabled)
        }
        _settings.value = _settings.value.copy(reduceMotion = enabled)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
