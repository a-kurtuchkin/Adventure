package com.myapp.adventure.localization

data class PlaceholderValidation(
    val missing: Map<String, Int>,
    val extra: Map<String, Int>,
) {
    val isValid: Boolean
        get() = missing.isEmpty() && extra.isEmpty()
}

object PlaceholderValidator {

    private val PLACEHOLDER = Regex("\\{([A-Za-z_][A-Za-z0-9_]*)\\}")

    fun validate(source: String, target: String): PlaceholderValidation {
        val sourceCounts = counts(source)
        val targetCounts = counts(target)
        val missing = sourceCounts
            .mapValues { (name, count) -> count - (targetCounts[name] ?: 0) }
            .filterValues { it > 0 }
        val extra = targetCounts
            .mapValues { (name, count) -> count - (sourceCounts[name] ?: 0) }
            .filterValues { it > 0 }
        return PlaceholderValidation(missing, extra)
    }

    private fun counts(text: String): Map<String, Int> {
        return PLACEHOLDER.findAll(text)
            .groupingBy { it.groupValues[1] }
            .eachCount()
    }
}
