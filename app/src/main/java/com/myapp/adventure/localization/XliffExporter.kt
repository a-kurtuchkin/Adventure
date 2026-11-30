package com.myapp.adventure.localization

object XliffExporter {

    const val NAMESPACE = "urn:oasis:names:tc:xliff:document:2.0"
    const val XLIFF_VERSION = "2.2"

    fun fileName(session: TranslationSession): String =
        "quest-${session.targetLocale}.xliff"

    fun export(session: TranslationSession): String {
        val out = StringBuilder()
        out.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        out.append(
            "<xliff xmlns=\"$NAMESPACE\" version=\"$XLIFF_VERSION\" " +
                "srcLang=\"${escapeAttribute(session.sourceLocale)}\" " +
                "trgLang=\"${escapeAttribute(session.targetLocale)}\">\n",
        )
        out.append("  <file id=\"quest\" original=\"quest.json\">\n")
        for (unit in session.units) {
            appendUnit(out, unit)
        }
        out.append("  </file>\n")
        out.append("</xliff>\n")
        return out.toString()
    }

    private fun appendUnit(out: StringBuilder, unit: TranslationUnit) {
        val label = contextLabel(unit)
        out.append(
            "    <unit id=\"${escapeAttribute(unit.id)}\" " +
                "name=\"${escapeAttribute(label)}\">\n",
        )
        out.append("      <notes>\n")
        note(out, "context", label)
        unit.sourceText
            ?.takeIf { it.isNotBlank() }
            ?.let { note(out, "source-hash", LocalizationHash.sourceHash(it)) }
        when (unit.status) {
            CatalogEntryStatus.STALE ->
                note(out, "stale", "Source text changed since this translation.")
            CatalogEntryStatus.UNVERIFIED ->
                note(out, "unverified", "Translation has no source hash.")
            CatalogEntryStatus.ORPHAN ->
                note(out, "orphan", "Orphan catalog entry has no source unit.")
            else -> Unit
        }
        out.append("      </notes>\n")

        val target = unit.translationText
        val translated = target != null &&
            target.isNotBlank() &&
            unit.status != CatalogEntryStatus.MISSING &&
            unit.status != CatalogEntryStatus.EMPTY &&
            unit.status != CatalogEntryStatus.INVALID
        out.append(
            "      <segment state=\"${if (translated) "translated" else "initial"}\">\n",
        )
        out.append(
            "        <source>${escapeText(unit.sourceText.orEmpty())}</source>\n",
        )
        if (translated) {
            out.append("        <target>${escapeText(target.orEmpty())}</target>\n")
        }
        out.append("      </segment>\n")
        out.append("    </unit>\n")
    }

    private fun note(out: StringBuilder, category: String, text: String) {
        out.append(
            "        <note category=\"${escapeAttribute(category)}\">" +
                "${escapeText(text)}</note>\n",
        )
    }

    private fun contextLabel(unit: TranslationUnit): String = when (unit.context.kind) {
        TranslationUnitKind.ADVENTURE -> "Adventure text"
        TranslationUnitKind.CHAPTER ->
            "Chapter: ${unit.context.chapterTitle ?: unit.context.chapterId.orEmpty()}"
        TranslationUnitKind.SCENE ->
            "Scene: ${unit.context.sceneId.orEmpty()}"
        TranslationUnitKind.CHOICE ->
            "Scene: ${unit.context.sceneId.orEmpty()}; " +
                "choice: ${unit.context.choiceId.orEmpty()}"
        TranslationUnitKind.DEATH ->
            "Death scene: ${unit.context.deathSceneId.orEmpty()}"
        TranslationUnitKind.TAG -> "Tag: ${unit.context.tagName.orEmpty()}"
        TranslationUnitKind.ORPHAN -> "Orphan catalog entry"
    }

    private fun escapeText(value: String): String =
        buildString(value.length) {
            for (char in value) {
                when (char) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    else -> append(char)
                }
            }
        }

    private fun escapeAttribute(value: String): String =
        buildString(value.length) {
            for (char in value) {
                when (char) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(char)
                }
            }
        }
}
