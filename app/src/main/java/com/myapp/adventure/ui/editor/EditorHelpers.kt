package com.myapp.adventure.ui.editor

import com.myapp.adventure.R

/**
 * Locale-aware integer formatting. The caller supplies the active app
 * locale; grouping and digits follow that locale.
 *
 * `pluralWithNumber` passes the locale from the current Android
 * configuration so the number and the plural suffix stay in sync.
 */
fun formatInt(n: Int, locale: java.util.Locale): String =
    java.text.NumberFormat.getIntegerInstance(locale).format(n)

/**
 * Ф4-infra (3b-6a): combines locale-aware number grouping ([formatInt])
 * with a plural suffix resolved by the active Android locale.
 *
 * **The `removePrefix` trick.** `getQuantityString` returns
 * `"<N> <word>"` (e.g. `"1234 шага"` or `"1234 steps"`). We want just
 * `<word>` so we can prepend a locale-grouped `<N>`.
 * `removePrefix(n.toString())` strips the raw `<N>` (Kotlin's
 * `Int.toString()` — no grouping), leaving the suffix; `.trim()` removes
 * the separator. The grouping is then applied via [formatInt]. Two `N`
 * forms in play — raw (`1234`, used by `removePrefix`) and grouped
 * (`1 234`, used in the result) — do not collide.
 *
 * **`Context` parameter.** This function is top-level, so any Compose
 * screen can pass its own context; no Fragment reference is stored.
 */
fun pluralWithNumber(context: android.content.Context, pluralsResId: Int, n: Int): String {
    val locale = context.resources.configuration.locales[0]
    val formattedNumber = formatInt(n, locale)
    val pluralText = context.resources.getQuantityString(pluralsResId, n, n)
    val suffix = pluralText.removePrefix(n.toString()).trim()
    return "$formattedNumber $suffix"
}

/**
 * Phase 3.1c-iii-b: "N шагов (≈ X минут) · повторяемый" display for a
 * scene's step gate, used by the Compose scene item.
 */
fun formatStepsDisplay(
    context: android.content.Context,
    steps: Int,
    repeatable: Boolean = false,
): String {
    if (steps <= 0) return context.getString(R.string.editor_steps_display_unset)
    val minutes = ((steps + 99) / 100).coerceAtLeast(1)
    val timeText = when {
        minutes < 60 -> context.getString(R.string.editor_steps_time_minutes_fmt, minutes)
        else -> {
            val hours = minutes / 60
            val mins = minutes % 60
            if (mins == 0) {
                context.getString(R.string.editor_steps_time_hours_fmt, hours)
            } else {
                context.getString(R.string.editor_steps_time_hours_minutes_fmt, hours, mins)
            }
        }
    }
    val stepsText = pluralWithNumber(context, R.plurals.steps, steps)
    val mode = if (repeatable) {
        context.getString(R.string.editor_steps_display_repeatable_suffix)
    } else ""
    return context.getString(R.string.editor_steps_display_fmt, stepsText, timeText, mode)
}
