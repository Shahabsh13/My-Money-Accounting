package com.maymoney.app.data.migration

import java.nio.ByteBuffer
import java.security.MessageDigest

/** هش SHA-256 قطعی از همهٔ کلید/مقدارهای منبع (مرتب بر اساس کلید، با پیشوند طول برای جلوگیری از ابهام). */
object LegacyContentHasher {
    /** هش هگز کوچک‌حرف. */
    fun sha256Hex(values: Map<String, String>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        for ((key, value) in values.toSortedMap()) {
            update(digest, key)
            update(digest, value)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun update(digest: MessageDigest, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        digest.update(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(bytes.size).array())
        digest.update(bytes)
    }
}
