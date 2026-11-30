package com.myapp.adventure.localization

import java.security.MessageDigest

object LocalizationHash {

    private val HASH_REGEX = Regex("^sha256:[0-9a-f]{64}$")
    private val HEX = "0123456789abcdef".toCharArray()

    fun normalizeSourceText(text: String): String =
        text.replace("\r\n", "\n").replace('\r', '\n').trim()

    fun sourceHash(text: String): String {
        val normalized = normalizeSourceText(text)
        return hashBytes(normalized.toByteArray(Charsets.UTF_8))
    }

    fun contentHash(json: String): String =
        hashBytes(json.toByteArray(Charsets.UTF_8))

    fun isValidHash(value: String): Boolean = HASH_REGEX.matches(value)

    private fun hashBytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = CharArray(digest.size * 2)
        for ((index, byte) in digest.withIndex()) {
            val value = byte.toInt() and 0xFF
            hex[index * 2] = HEX[value ushr 4]
            hex[index * 2 + 1] = HEX[value and 0x0F]
        }
        return "sha256:" + String(hex)
    }
}
