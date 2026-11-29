package com.myapp.adventure.data.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    @Test
    fun contrastRatioMatchesWcagReferencePairs() {
        assertEquals(21.0, contrastRatio(0xFF000000L, 0xFFFFFFFFL), 0.01)
        assertTrue(contrastRatio(0xFF767676L, 0xFFFFFFFFL) >= WCAG_AA_TEXT_CONTRAST)
        assertFalse(contrastRatio(0xFF777777L, 0xFFFFFFFFL) >= WCAG_AA_TEXT_CONTRAST)
    }

    @Test
    fun readerReportChecksBodyChoiceAndHudPairs() {
        val report = QuestThemePresets.Paper.light.toContrastReport()

        assertEquals(
            listOf(ContrastRole.BODY, ContrastRole.CHOICE, ContrastRole.HUD),
            report.checks.map { it.role },
        )
        assertTrue(report.passesAa)
    }

    @Test
    fun readerReportFailsWhenBodyTextMatchesBackground() {
        val colors = QuestThemePresets.Paper.light.copy(
            text = QuestThemePresets.Paper.light.background,
        )

        assertFalse(colors.toContrastReport().passesAa)
    }

    @Test
    fun appReportChecksTextPairs() {
        val report = BuiltInThemes.DEFAULT.light.toContrastReport()

        assertTrue(report.checks.any { it.role == ContrastRole.BODY })
        assertTrue(report.checks.any { it.role == ContrastRole.PRIMARY })
        assertEquals(7, report.checks.size)
    }

    @Test
    fun summaryChecksLightAndDarkModes() {
        val summary = BuiltInThemes.DEFAULT.toContrastSummary()

        assertEquals(2, listOf(summary.light, summary.dark).size)
        assertTrue(summary.light.checks.isNotEmpty())
        assertTrue(summary.dark.checks.isNotEmpty())
    }
}
