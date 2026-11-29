package com.myapp.adventure.data.theme

const val WCAG_AA_TEXT_CONTRAST = 4.5

enum class ContrastRole(val logKey: String) {
    BODY("text"),
    CHOICE("choice_text"),
    HUD("hud_text"),
    PRIMARY("primary"),
    PRIMARY_CONTAINER("primary_container"),
    SURFACE("surface"),
    SURFACE_VARIANT("surface_variant"),
    ERROR("error"),
    ERROR_CONTAINER("error_container"),
}

data class ContrastCheck(
    val role: ContrastRole,
    val foreground: Long,
    val background: Long,
    val ratio: Double,
) {
    val passesAa: Boolean get() = ratio >= WCAG_AA_TEXT_CONTRAST
}

data class ContrastReport(
    val checks: List<ContrastCheck>,
) {
    val passesAa: Boolean get() = checks.all { it.passesAa }
    val worst: ContrastCheck? get() = checks.minByOrNull { it.ratio }
}

data class ThemeContrastSummary(
    val light: ContrastReport,
    val dark: ContrastReport,
) {
    val passesAa: Boolean get() = light.passesAa && dark.passesAa
    val worst: ContrastCheck? get() = listOfNotNull(light.worst, dark.worst).minByOrNull { it.ratio }
}

fun ReaderColors.toContrastReport(): ContrastReport = ContrastReport(
    listOf(
        check(ContrastRole.BODY, text, background),
        check(ContrastRole.CHOICE, choiceText, choiceBackground),
        check(ContrastRole.HUD, hudText, hudBackground),
    )
)

fun ThemeColors.toContrastReport(): ContrastReport = ContrastReport(
    listOf(
        check(ContrastRole.BODY, onBackground, background),
        check(ContrastRole.SURFACE, onSurface, surface),
        check(ContrastRole.SURFACE_VARIANT, onSurfaceVariant, surfaceVariant),
        check(ContrastRole.PRIMARY, onPrimary, primary),
        check(ContrastRole.PRIMARY_CONTAINER, onPrimaryContainer, primaryContainer),
        check(ContrastRole.ERROR, onError, error),
        check(ContrastRole.ERROR_CONTAINER, onErrorContainer, errorContainer),
    )
)

fun QuestThemeConfig.toContrastSummary(): ThemeContrastSummary = ThemeContrastSummary(
    light = light.toContrastReport(),
    dark = dark.toContrastReport(),
)

fun AppThemeConfig.toContrastSummary(): ThemeContrastSummary = ThemeContrastSummary(
    light = light.toContrastReport(),
    dark = dark.toContrastReport(),
)

private fun check(role: ContrastRole, foreground: Long, background: Long): ContrastCheck =
    ContrastCheck(
        role = role,
        foreground = foreground,
        background = background,
        ratio = contrastRatio(foreground, background),
    )

internal fun contrastRatio(a: Long, b: Long): Double {
    val lighter = maxOf(luminance(a), luminance(b))
    val darker = minOf(luminance(a), luminance(b))
    return (lighter + 0.05) / (darker + 0.05)
}

private fun luminance(color: Long): Double {
    fun channel(value: Int): Double {
        val v = value / 255.0
        return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    val r = channel(((color shr 16) and 0xFF).toInt())
    val g = channel(((color shr 8) and 0xFF).toInt())
    val b = channel((color and 0xFF).toInt())
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}
