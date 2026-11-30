package com.myapp.adventure.localization

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource

enum class XliffExportResult {
    WRITTEN,
    INVALID_XML,
    STORAGE_ERROR,
}

object XliffSafExport {

    fun write(context: Context, uri: Uri, xml: String): XliffExportResult {
        if (!isWellFormed(xml)) return XliffExportResult.INVALID_XML
        return try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: return XliffExportResult.STORAGE_ERROR
            stream.use { it.write(xml.toByteArray(Charsets.UTF_8)) }
            XliffExportResult.WRITTEN
        } catch (_: Exception) {
            runCatching {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }
            XliffExportResult.STORAGE_ERROR
        }
    }

    fun isWellFormed(xml: String): Boolean = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
        true
    }.getOrDefault(false)
}
