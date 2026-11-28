package com.myapp.adventure.data.theme

/** How a quest theme is combined with the user's reading preferences. */
enum class ReaderThemeMode {
    /** Author colours, typography, shapes and spacing. */
    AUTHOR,
    /** Author styling, but the user's reader font family and size. */
    ADAPTIVE,
    /** Ignore the author theme; use the user's reader theme. */
    OVERRIDE;

    companion object {
        val Default = ADAPTIVE

        fun fromStorage(value: String?): ReaderThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: Default
    }
}
