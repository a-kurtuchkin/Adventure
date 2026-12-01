package com.myapp.adventure.localization

import com.myapp.adventure.engine.i18n.ExtractedString
import com.myapp.adventure.engine.i18n.StringId
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource

enum class XliffImportError {
    MALFORMED_XML,
    WRONG_NAMESPACE,
    WRONG_VERSION,
    INVALID_SOURCE_LANGUAGE,
    MISSING_SOURCE_LANGUAGE,
    WRONG_SOURCE_LANGUAGE,
    INVALID_TARGET_LANGUAGE,
    MISSING_TARGET_LANGUAGE,
    WRONG_TARGET_LANGUAGE,
    MISSING_FILE,
    MULTIPLE_FILES,
    MISSING_UNIT_ID,
    INVALID_UNIT_ID,
    DUPLICATE_UNIT_ID,
    MISSING_SEGMENT,
    MULTIPLE_SEGMENTS,
    UNSUPPORTED_STATE,
    MISSING_SOURCE,
    UNSUPPORTED_PGS,
}

data class XliffImportCounts(
    val additions: Int,
    val changes: Int,
    val stale: Int,
    val empty: Int,
    val orphan: Int,
    val unchanged: Int,
)

data class XliffImportedUnit(
    val id: String,
    val sourceText: String?,
    val targetText: String,
    val status: CatalogEntryStatus,
    val sourceMismatch: Boolean,
)

data class XliffImportPreview(
    val sourceLocale: String,
    val targetLocale: String,
    val units: List<XliffImportedUnit>,
    val counts: XliffImportCounts,
    val proposedCatalog: LocalizationCatalog,
)

sealed interface XliffImportResult {
    data class Ready(val preview: XliffImportPreview) : XliffImportResult

    data class Invalid(val error: XliffImportError) : XliffImportResult
}

object XliffImporter {

    fun preview(
        xml: String,
        expectedSourceLocale: String,
        expectedTargetLocale: String,
        source: List<ExtractedString>,
        existingCatalog: LocalizationCatalog? = null,
    ): XliffImportResult {
        val expectedSource = LocalizationLocale.canonicalize(expectedSourceLocale)
            ?: return invalid(XliffImportError.INVALID_SOURCE_LANGUAGE)
        val expectedTarget = LocalizationLocale.canonicalize(expectedTargetLocale)
            ?: return invalid(XliffImportError.INVALID_TARGET_LANGUAGE)
        val document = parse(xml)
            ?: return invalid(XliffImportError.MALFORMED_XML)
        val root = document.documentElement
        if (root.localName != "xliff" ||
            root.namespaceURI != XliffExporter.NAMESPACE
        ) {
            return invalid(XliffImportError.WRONG_NAMESPACE)
        }
        if (root.getAttribute("version") != XliffExporter.XLIFF_VERSION) {
            return invalid(XliffImportError.WRONG_VERSION)
        }

        val sourceLang = LocalizationLocale.canonicalize(
            root.getAttribute("srcLang"),
        ) ?: return invalid(XliffImportError.MISSING_SOURCE_LANGUAGE)
        if (sourceLang != expectedSource) {
            return invalid(XliffImportError.WRONG_SOURCE_LANGUAGE)
        }
        val targetLang = LocalizationLocale.canonicalize(
            root.getAttribute("trgLang"),
        ) ?: return invalid(XliffImportError.MISSING_TARGET_LANGUAGE)
        if (targetLang != expectedTarget) {
            return invalid(XliffImportError.WRONG_TARGET_LANGUAGE)
        }

        if (containsPgs(document)) {
            return invalid(XliffImportError.UNSUPPORTED_PGS)
        }

        val files = document.getElementsByTagNameNS(XliffExporter.NAMESPACE, "file")
        if (files.length == 0) return invalid(XliffImportError.MISSING_FILE)
        if (files.length > 1) return invalid(XliffImportError.MULTIPLE_FILES)
        val file = files.item(0) as Element
        val units = file.getElementsByTagNameNS(XliffExporter.NAMESPACE, "unit")
        val sourceMap = source.associate { it.id.value to it.text }
        val existing = existingCatalog?.entries.orEmpty()
        val proposedEntries = existing.toMutableMap()
        val seenIds = mutableSetOf<String>()
        val imported = mutableListOf<XliffImportedUnit>()
        var additions = 0
        var changes = 0
        var stale = 0
        var empty = 0
        var orphan = 0
        var unchanged = 0

        for (index in 0 until units.length) {
            val unit = units.item(index) as Element
            val id = unit.getAttribute("id")
            if (id.isBlank()) return invalid(XliffImportError.MISSING_UNIT_ID)
            if (!StringId.isValidKey(id)) {
                return invalid(XliffImportError.INVALID_UNIT_ID)
            }
            if (!seenIds.add(id)) {
                return invalid(XliffImportError.DUPLICATE_UNIT_ID)
            }
            val segments = unit.getElementsByTagNameNS(
                XliffExporter.NAMESPACE,
                "segment",
            )
            if (segments.length == 0) {
                return invalid(XliffImportError.MISSING_SEGMENT)
            }
            if (segments.length > 1) {
                return invalid(XliffImportError.MULTIPLE_SEGMENTS)
            }
            val segment = segments.item(0) as Element
            val state = segment.getAttribute("state")
            if (state.isNotBlank() && state != "initial" && state != "translated") {
                return invalid(XliffImportError.UNSUPPORTED_STATE)
            }
            val sourceElement = segment.getElementsByTagNameNS(
                XliffExporter.NAMESPACE,
                "source",
            ).item(0) as? Element
                ?: return invalid(XliffImportError.MISSING_SOURCE)
            val sourceText = sourceElement.textContent.orEmpty()
            val targetElement = segment.getElementsByTagNameNS(
                XliffExporter.NAMESPACE,
                "target",
            ).item(0) as? Element
            val targetText = targetElement?.textContent.orEmpty()

            val currentSource = sourceMap[id]
            val isOrphan = currentSource == null
            val sourceMismatch = !isOrphan &&
                targetText.isNotBlank() &&
                sourceText != currentSource
            val status = when {
                isOrphan -> CatalogEntryStatus.ORPHAN
                targetText.isBlank() -> CatalogEntryStatus.EMPTY
                sourceMismatch -> CatalogEntryStatus.STALE
                else -> CatalogEntryStatus.CURRENT
            }
            val entry = CatalogEntry(
                text = targetText,
                sourceHash = if (isOrphan) null else LocalizationHash.sourceHash(sourceText),
            )
            val previous = proposedEntries[id]
            proposedEntries[id] = entry
            if (previous == null) {
                additions++
            } else if (previous.text != targetText) {
                changes++
            } else {
                unchanged++
            }
            if (sourceMismatch) stale++
            if (status == CatalogEntryStatus.EMPTY) empty++
            if (status == CatalogEntryStatus.ORPHAN) orphan++
            imported += XliffImportedUnit(
                id = id,
                sourceText = sourceText.takeIf { !isOrphan },
                targetText = targetText,
                status = status,
                sourceMismatch = sourceMismatch,
            )
        }

        val proposedCatalog = existingCatalog?.copy(
            locale = targetLang,
            entries = proposedEntries,
        ) ?: LocalizationCatalog(
            locale = targetLang,
            entries = proposedEntries,
        )
        return XliffImportResult.Ready(
            XliffImportPreview(
                sourceLocale = sourceLang,
                targetLocale = targetLang,
                units = imported,
                counts = XliffImportCounts(
                    additions = additions,
                    changes = changes,
                    stale = stale,
                    empty = empty,
                    orphan = orphan,
                    unchanged = unchanged,
                ),
                proposedCatalog = proposedCatalog,
            ),
        )
    }

    private fun parse(xml: String): Document? = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { isXIncludeAware = false }
            isExpandEntityReferences = false
            runCatching {
                setFeature(
                    "http://apache.org/xml/features/disallow-doctype-decl",
                    true,
                )
            }
            runCatching {
                setFeature(
                    "http://xml.org/sax/features/external-general-entities",
                    false,
                )
            }
            runCatching {
                setFeature(
                    "http://xml.org/sax/features/external-parameter-entities",
                    false,
                )
            }
        }
        factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
    }.getOrNull()

    private fun containsPgs(document: Document): Boolean {
        val all = document.getElementsByTagName("*")
        for (index in 0 until all.length) {
            val node: Node = all.item(index)
            if (node.localName == "pgs") return true
        }
        return false
    }

    private fun invalid(error: XliffImportError): XliffImportResult =
        XliffImportResult.Invalid(error)
}
