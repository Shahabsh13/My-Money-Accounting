package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.repository.CloudBackupCipher
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import java.security.MessageDigest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * N20: رمزگذاری پشتیبان ابری با قالب 203 ([EncryptedBackupEncoder]/[EncryptedBackupDecoder]). `entries` = همهٔ رشته‌های `storageData` و
 * `settingsData` پاکت «دانلود فایل پشتیبان» (کلیدهای `hesabno:`؛ هرگز `hesabno:currency`)، یعنی همان نگاشتی که پاکت از آن ساخته می‌شود؛ پس
 * رمزگشایی با [BackupEnvelopeWriter.manual] همان پاکت را از نو می‌سازد و بازیابی موجود آن را می‌خواند. لحظهٔ ساخت پاکت (`exportDate`،
 * `shamsiDate`، `timestamp`) در فیلد افزودهٔ `myMoney` درون متن رمزشده می‌ماند (203 فیلدهای دیگر را نادیده می‌گیرد).
 */
class CloudBackupCipherImpl : CloudBackupCipher {
    override fun isEncrypted(text: String): Boolean {
        if (!text.contains(EncryptedBackupDecoder.FORMAT)) return false
        val root = runCatching { LegacyJson.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return false
        return (root["format"] as? JsonPrimitive)?.content == EncryptedBackupDecoder.FORMAT
    }

    override fun encrypt(backupText: String, passphrase: String): String {
        val root = LegacyJson.parseToJsonElement(backupText) as JsonObject
        val entries = LinkedHashMap<String, String>()
        for (section in listOf("storageData", "settingsData")) {
            (root[section] as? JsonObject)?.forEach { (k, v) ->
                if (k.startsWith("hesabno:") && k != BackupStorageKeys.CURRENCY && v is JsonPrimitive && v.isString) entries[k] = v.content
            }
        }
        require(entries.isNotEmpty()) { "nothing to encrypt" }
        val timestamp = (root["timestamp"] as? JsonPrimitive)?.longOrNull ?: System.currentTimeMillis()
        val payload = buildJsonObject {
            put("version", 1)
            put("createdAt", iso(timestamp))
            put("entries", buildJsonArray { entries.forEach { (k, v) -> add(buildJsonArray { add(JsonPrimitive(k)); add(JsonPrimitive(v)) }) } })
            put("myMoney", buildJsonObject {
                put("exportDate", (root["exportDate"] as? JsonPrimitive)?.content.orEmpty())
                put("shamsiDate", (root["shamsiDate"] as? JsonPrimitive)?.content.orEmpty())
                put("timestamp", timestamp)
            })
        }
        return EncryptedBackupEncoder.encode(payload, passphrase)
    }

    override fun decrypt(encryptedText: String, passphrase: String): String {
        val payload = try {
            EncryptedBackupDecoder.decodePayload(encryptedText, passphrase)
        } catch (e: EncryptedBackupDecoder.DecodeException) {
            throw CloudBackupCipher.WrongPassphrase()
        }
        val entries = try {
            EncryptedBackupDecoder.entriesOf(payload)
        } catch (e: EncryptedBackupDecoder.DecodeException) {
            throw CloudBackupCipher.WrongPassphrase()
        }
        val storage = LinkedHashMap<String, String>().apply { entries.forEach { (k, v) -> if (k != BackupStorageKeys.CURRENCY) put(k, v) } }
        val meta = payload["myMoney"] as? JsonObject
        val timestamp = (meta?.get("timestamp") as? JsonPrimitive)?.longOrNull ?: 0L
        val stamp = BackupStamp(
            timestamp,
            (meta?.get("exportDate") as? JsonPrimitive)?.content.orEmpty(),
            (meta?.get("shamsiDate") as? JsonPrimitive)?.content.orEmpty(),
            "",
        )
        return BackupEnvelopeWriter.manual(storage, stamp)
    }

    override fun fingerprint(backupText: String): String {
        val root = LegacyJson.parseToJsonElement(backupText) as JsonObject
        val data = JsonObject(root.filterKeys { it !in STAMP_FIELDS })
        val digest = MessageDigest.getInstance("SHA-256").digest(data.toString().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        val STAMP_FIELDS = setOf("exportDate", "shamsiDate", "timestamp")

        fun iso(millis: Long): String = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(millis))
    }
}
