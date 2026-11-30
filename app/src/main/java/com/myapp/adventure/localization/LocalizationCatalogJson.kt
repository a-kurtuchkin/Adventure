package com.myapp.adventure.localization

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.myapp.adventure.engine.i18n.StringId
import java.io.StringReader

object LocalizationCatalogJson {

    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun encode(catalog: LocalizationCatalog): String {
        val entries = JsonObject()
        for (key in catalog.entries.keys.sorted()) {
            val entry = catalog.entries.getValue(key)
            entries.add(
                key,
                JsonObject().apply {
                    addProperty("text", entry.text)
                    entry.sourceHash?.let { addProperty("source_hash", it) }
                },
            )
        }
        val root = JsonObject().apply {
            addProperty("version", catalog.version)
            addProperty("locale", catalog.locale)
            add("entries", entries)
        }
        return gson.toJson(root)
    }

    fun decode(
        json: String,
        expectedLocale: String,
        sourceLocale: String,
    ): CatalogLoadResult {
        val expected = LocalizationLocale.canonicalize(expectedLocale)
            ?: return CatalogLoadResult.Invalid(CatalogError.INVALID_LOCALE)
        val source = LocalizationLocale.canonicalize(sourceLocale)
            ?: return CatalogLoadResult.Invalid(CatalogError.INVALID_LOCALE)

        val root = runCatching {
            JsonParser.parseString(json).asJsonObject
        }.getOrNull() ?: return CatalogLoadResult.Invalid(CatalogError.MALFORMED_JSON)

        val versionElement = root.get("version")
            ?: return CatalogLoadResult.Invalid(CatalogError.MISSING_VERSION)
        val version = readVersion(versionElement)
            ?: return CatalogLoadResult.Invalid(CatalogError.INVALID_VERSION)
        if (version <= 0) {
            return CatalogLoadResult.Invalid(CatalogError.INVALID_VERSION)
        }
        if (version != LocalizationCatalog.CURRENT_VERSION) {
            return CatalogLoadResult.UnsupportedVersion(version)
        }

        val localeElement = root.get("locale")
            ?: return CatalogLoadResult.Invalid(CatalogError.MISSING_LOCALE)
        if (!localeElement.isJsonPrimitive || !localeElement.asJsonPrimitive.isString) {
            return CatalogLoadResult.Invalid(CatalogError.INVALID_LOCALE)
        }
        val locale = LocalizationLocale.canonicalize(localeElement.asString)
            ?: return CatalogLoadResult.Invalid(CatalogError.INVALID_LOCALE)
        if (locale != expected) {
            return CatalogLoadResult.Invalid(CatalogError.LOCALE_MISMATCH)
        }
        if (locale == source) {
            return CatalogLoadResult.Invalid(CatalogError.SOURCE_LOCALE)
        }

        if (hasDuplicateKeys(json)) {
            return CatalogLoadResult.Invalid(CatalogError.DUPLICATE_KEY)
        }

        val entriesElement = root.get("entries")
            ?: return CatalogLoadResult.Invalid(CatalogError.MISSING_ENTRIES)
        if (!entriesElement.isJsonObject) {
            return CatalogLoadResult.Invalid(CatalogError.INVALID_ENTRIES)
        }

        val entries = linkedMapOf<String, CatalogEntry>()
        for ((key, value) in entriesElement.asJsonObject.entrySet()) {
            if (!StringId.isValidKey(key)) {
                return CatalogLoadResult.Invalid(CatalogError.INVALID_KEY)
            }
            if (!value.isJsonObject) {
                return CatalogLoadResult.Invalid(CatalogError.INVALID_ENTRY)
            }
            val entryJson = value.asJsonObject
            val textElement = entryJson.get("text")
                ?: return CatalogLoadResult.Invalid(CatalogError.MISSING_TEXT)
            if (!textElement.isJsonPrimitive || !textElement.asJsonPrimitive.isString) {
                return CatalogLoadResult.Invalid(CatalogError.INVALID_TEXT)
            }
            val hashElement = entryJson.get("source_hash")
            val sourceHash = when {
                hashElement == null -> null
                !hashElement.isJsonPrimitive ||
                    !hashElement.asJsonPrimitive.isString ||
                    !LocalizationHash.isValidHash(hashElement.asString) ->
                    return CatalogLoadResult.Invalid(CatalogError.INVALID_HASH)
                else -> hashElement.asString
            }
            entries[key] = CatalogEntry(textElement.asString, sourceHash)
        }

        return CatalogLoadResult.Loaded(
            LocalizationCatalog(
                version = version,
                locale = locale,
                entries = entries,
            ),
        )
    }

    private fun readVersion(element: com.google.gson.JsonElement): Int? {
        if (!element.isJsonPrimitive || !element.asJsonPrimitive.isNumber) return null
        val number = element.asDouble
        if (!number.isFinite() || number % 1.0 != 0.0) return null
        if (number < Int.MIN_VALUE || number > Int.MAX_VALUE) return null
        return number.toInt()
    }

    private fun hasDuplicateKeys(json: String): Boolean = runCatching {
        val reader = JsonReader(StringReader(json))
        if (reader.peek() != JsonToken.BEGIN_OBJECT) return false

        fun readObject(): Boolean {
            val names = mutableSetOf<String>()
            reader.beginObject()
            while (reader.hasNext()) {
                if (!names.add(reader.nextName())) return true
                when (reader.peek()) {
                    JsonToken.BEGIN_OBJECT -> if (readObject()) return true
                    JsonToken.BEGIN_ARRAY, JsonToken.END_ARRAY -> reader.skipValue()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            return false
        }

        readObject()
    }.getOrDefault(false)
}
