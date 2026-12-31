package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.json.LegacyJson
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * رمزگشایی فقط-خواندنی پشتیبان رمزگذاری‌شدهٔ اسکریپت 203 (`format: hesabno-encrypted-backup`، نسخهٔ ۱): PBKDF2-HMAC-SHA256 با
 * ۳۱۰٬۰۰۰ دور و AES-256-GCM (برچسب ۱۲۸ بیتی چسبیده به انتهای متن رمز، مثل WebCrypto). PBKDF2 با `Mac` و base64 با `kotlin.io.encoding` پیاده شده چون
 * `PBKDF2WithHmacSHA256` و `java.util.Base64` پیش از API 26 در اندروید نیستند (minSdk 24). همان بررسی‌های 203 روی قالب و `entries` اعمال می‌شود.
 * خروجی فقط در حافظه است؛ هیچ چیزی نوشته نمی‌شود.
 */
@OptIn(ExperimentalEncodingApi::class)
object EncryptedBackupDecoder {
    const val FORMAT = "hesabno-encrypted-backup"
    const val ITERATIONS = 310_000

    class DecodeException(message: String) : Exception(message)

    fun decode(text: String, passphrase: String): List<Pair<String, String>> = entriesOf(decodePayload(text, passphrase))

    /** N20: شیء رمزگشایی‌شده (`{version, createdAt, entries, …}`) تا فیلدهای افزودهٔ پشتیبان ابری (`myMoney`) هم خوانده شوند. */
    fun decodePayload(text: String, passphrase: String): JsonObject {
        val root = runCatching { LegacyJson.parseToJsonElement(text) as JsonObject }.getOrNull() ?: throw DecodeException("not-json")
        val kdf = root["kdf"] as? JsonObject
        val cipher = root["cipher"] as? JsonObject
        fun str(o: JsonObject?, k: String) = (o?.get(k) as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (str(root, "format") != FORMAT || (root["version"] as? JsonPrimitive)?.intOrNull != 1 ||
            str(cipher, "name") != "AES-GCM" || str(kdf, "name") != "PBKDF2" || str(kdf, "hash") != "SHA-256" ||
            (kdf?.get("iterations") as? JsonPrimitive)?.intOrNull != ITERATIONS
        ) {
            throw DecodeException("unsupported-format")
        }
        val decoder = Base64.Default
        val salt = decoder.decode(str(kdf, "salt") ?: throw DecodeException("salt"))
        val iv = decoder.decode(str(cipher, "iv") ?: throw DecodeException("iv"))
        val body = decoder.decode(str(root, "ciphertext") ?: throw DecodeException("ciphertext"))
        val key = pbkdf2(passphrase.toByteArray(Charsets.UTF_8), salt, ITERATIONS, 32)
        val plain = try {
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
                doFinal(body)
            }
        } catch (e: Exception) {
            throw DecodeException("decrypt")
        }
        return runCatching { LegacyJson.parseToJsonElement(plain.toString(Charsets.UTF_8)) as JsonObject }.getOrNull()
            ?: throw DecodeException("payload")
    }

    /** بررسی‌های 203 روی `entries`. */
    fun entriesOf(snapshot: JsonObject): List<Pair<String, String>> {
        val entries = snapshot["entries"] as? JsonArray
        if ((snapshot["version"] as? JsonPrimitive)?.intOrNull != 1 || entries == null || entries.size > 10_000) throw DecodeException("payload")
        return entries.map { entry ->
            val pair = entry as? JsonArray
            val k = (pair?.getOrNull(0) as? JsonPrimitive)?.takeIf { it.isString }?.content
            val v = (pair?.getOrNull(1) as? JsonPrimitive)?.takeIf { it.isString }?.content
            if (pair == null || pair.size != 2 || k == null || v == null || !k.startsWith("hesabno:")) throw DecodeException("payload")
            k to v
        }
    }

    /** PBKDF2 با HMAC-SHA256 (RFC 8018). */
    fun pbkdf2(password: ByteArray, salt: ByteArray, iterations: Int, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        val out = ByteArray(length)
        var block = 1
        var offset = 0
        while (offset < length) {
            mac.update(salt)
            mac.update(byteArrayOf((block ushr 24).toByte(), (block ushr 16).toByte(), (block ushr 8).toByte(), block.toByte()))
            var u = mac.doFinal()
            val t = u.copyOf()
            for (i in 1 until iterations) {
                u = mac.doFinal(u)
                for (j in t.indices) t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
            }
            val n = minOf(t.size, length - offset)
            System.arraycopy(t, 0, out, offset, n)
            offset += n
            block++
        }
        return out
    }
}
