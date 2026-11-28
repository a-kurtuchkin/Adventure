package com.myapp.adventure.data.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderThemeResolverTest {

    @Test
    fun `no author theme uses user colours and typography`() {
        val plan = ReaderThemeResolver.resolve(
            hasAuthorTheme = false,
            mode = ReaderThemeMode.AUTHOR,
        )

        assertFalse(plan.useAuthorColors)
        assertFalse(plan.useAuthorTypography)
        assertTrue(plan.useUserTypography)
    }

    @Test
    fun `author mode uses author colours and typography`() {
        val plan = ReaderThemeResolver.resolve(
            hasAuthorTheme = true,
            mode = ReaderThemeMode.AUTHOR,
        )

        assertTrue(plan.useAuthorColors)
        assertTrue(plan.useAuthorTypography)
        assertFalse(plan.useUserTypography)
    }

    @Test
    fun `adaptive mode uses author colours and user typography`() {
        val plan = ReaderThemeResolver.resolve(
            hasAuthorTheme = true,
            mode = ReaderThemeMode.ADAPTIVE,
        )

        assertTrue(plan.useAuthorColors)
        assertFalse(plan.useAuthorTypography)
        assertTrue(plan.useUserTypography)
    }

    @Test
    fun `override ignores author theme even when present`() {
        val plan = ReaderThemeResolver.resolve(
            hasAuthorTheme = true,
            mode = ReaderThemeMode.OVERRIDE,
        )

        assertFalse(plan.useAuthorColors)
        assertFalse(plan.useAuthorTypography)
        assertTrue(plan.useUserTypography)
    }
}
