package com.myapp.adventure

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Compose hardcoded-text guard. XML lint does not inspect Kotlin
 * composables, so this test scans the runtime UI sources.
 *
 * Preview-only theme labels and dynamic interpolated labels are allowed.
 */
class ComposeHardcodedStringTest {

    private val sourceRoot: File = listOf(
        File("src/main/java"),
        File("app/src/main/java"),
    ).firstOrNull { it.isDirectory }
        ?: error("main source directory not found from ${File(".").absolutePath}")

    private val literalUi = listOf(
        Regex("""(?<![A-Za-z])Text\(\s*"(?!\$\{)""""),
        Regex("""(?<![A-Za-z])Text\(\s*text\s*=\s*"(?!\$\{)""""),
        Regex("""SectionTitle\(\s*"(?!\$\{)""""),
        Regex("""EmptyHint\(\s*"(?!\$\{)""""),
        Regex("""contentDescription\s*=\s*"(?!\$\{)""""),
        Regex("""label\s*=\s*"(?!\$\{)""""),
        Regex("""title\s*=\s*"(?!\$\{)""""),
        Regex("""placeholder\s*=\s*"(?!\$\{)""""),
    )

    @Test
    fun runtimeComposablesHaveNoHardcodedUserText() {
        val violations = mutableListOf<String>()

        sourceRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filterNot { it.name == "AdventureTheme.kt" }
            .forEach { file ->
                file.readLines().forEachIndexed { index, line ->
                    if (literalUi.any { it.containsMatchIn(line) }) {
                        violations += "${file.path}:${index + 1}: ${line.trim()}"
                    }
                }
            }

        assertTrue(
            "Hardcoded Compose UI strings found:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }
}
