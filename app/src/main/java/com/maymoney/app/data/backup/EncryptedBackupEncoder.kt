package com.maymoney.app.data.backup

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * N20: نوشتن پشتیبان رمزگذاری‌شده با **همان قالب** اسکریپت 203 که [EncryptedBackupDecoder] می‌خواند: `{format: "hesabno-encrypted-backup",
 * version: 1, kdf: {PBKDF2, SHA-256, 310000, salt ۱۶ بایت}, cipher: {AES-GCM, iv ۱۲ بایت}, ciphertext}` (برچسب ۱۲۸ بیتی چسبیده به انتها،
 * مثل WebCrypto) و متن ساده `JSON.stringify(payload)`. [random] فقط در آزمون عوض می‌شود.
 */
@OptIn(ExperimentalEncodingApi::class)
object EncryptedBackupEncoder {
    fun encode(payload: JsonObject, passphrase: String, random: SecureRandom = SecureRandom()): String {
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val key = EncryptedBackupDecoder.pbkdf2(passphrase.toByteArray(Charsets.UTF_8), salt, EncryptedBackupDecoder.ITERATIONS, 32)
        val body = Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            doFinal(payload.toString().toByteArray(Charsets.UTF_8))
        }
        val b64 = Base64.Default
        return buildJsonObject {
            put("format", EncryptedBackupDecoder.FORMAT)
            put("version", 1)
            put("kdf", buildJsonObject {
                put("name", "PBKDF2")
                put("hash", "SHA-256")
                put("iterations", EncryptedBackupDecoder.ITERATIONS)
                put("salt", b64.encode(salt))
            })
            put("cipher", buildJsonObject {
                put("name", "AES-GCM")
                put("iv", b64.encode(iv))
            })
            put("ciphertext", JsonPrimitive(b64.encode(body)))
        }.toString()
    }
}
