package com.myapp.adventure.localization

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser

object LocalizationMetadataJson {

    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun encode(metadata: LocalizationMetadata): String {
        val json = JsonObject().apply {
            addProperty("version", metadata.version)
            addProperty("source_locale", metadata.sourceLocale)
            if (metadata.idsFrozen) addProperty("ids_frozen", true)
        }
        return gson.toJson(json)
    }

    fun decode(json: String): LocalizationMetadataResult {
        val objectJson = runCatching {
            JsonParser.parseString(json).asJsonObject
        }.getOrNull() ?: return LocalizationMetadataResult.Invalid(
            LocalizationMetadataError.MALFORMED_JSON,
        )

        val versionElement = objectJson.get("version")
            ?: return LocalizationMetadataResult.Invalid(
                LocalizationMetadataError.MISSING_VERSION,
            )
        val version = readVersion(versionElement)
            ?: return LocalizationMetadataResult.Invalid(
                LocalizationMetadataError.INVALID_VERSION,
            )
        if (version <= 0) {
            return LocalizationMetadataResult.Invalid(
                LocalizationMetadataError.INVALID_VERSION,
            )
        }
        if (version != LocalizationMetadata.CURRENT_VERSION) {
            return LocalizationMetadataResult.UnsupportedVersion(version)
        }

        val sourceElement = objectJson.get("source_locale")
            ?: return LocalizationMetadataResult.Invalid(
                LocalizationMetadataError.MISSING_SOURCE,
            )
        if (!sourceElement.isJsonPrimitive || !sourceElement.asJsonPrimitive.isString) {
            return LocalizationMetadataResult.Invalid(
                LocalizationMetadataError.INVALID_SOURCE,
            )
        }
        val sourceLocale = LocalizationLocale.canonicalize(sourceElement.asString)
            ?: return LocalizationMetadataResult.Invalid(
                LocalizationMetadataError.INVALID_SOURCE,
            )

        val idsFrozenElement = objectJson.get("ids_frozen")
        val idsFrozen = when {
            idsFrozenElement == null -> false
            !idsFrozenElement.isJsonPrimitive ||
                !idsFrozenElement.asJsonPrimitive.isBoolean ->
                return LocalizationMetadataResult.Invalid(
                    LocalizationMetadataError.INVALID_IDS_FROZEN,
                )
            else -> idsFrozenElement.asBoolean
        }

        return LocalizationMetadataResult.Loaded(
            LocalizationMetadata(
                version = version,
                sourceLocale = sourceLocale,
                idsFrozen = idsFrozen,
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
}
