package com.myapp.adventure.data.theme

/** What the reader host should take from the author vs the user theme. */
data class ReaderThemePlan(
    val useAuthorColors: Boolean,
    val useAuthorTypography: Boolean,
    val useUserTypography: Boolean,
)

object ReaderThemeResolver {

    fun resolve(
        hasAuthorTheme: Boolean,
        mode: ReaderThemeMode,
    ): ReaderThemePlan = when {
        !hasAuthorTheme || mode == ReaderThemeMode.OVERRIDE ->
            ReaderThemePlan(
                useAuthorColors = false,
                useAuthorTypography = false,
                useUserTypography = true,
            )
        mode == ReaderThemeMode.AUTHOR ->
            ReaderThemePlan(
                useAuthorColors = true,
                useAuthorTypography = true,
                useUserTypography = false,
            )
        else -> ReaderThemePlan(
            useAuthorColors = true,
            useAuthorTypography = false,
            useUserTypography = true,
        )
    }
}
