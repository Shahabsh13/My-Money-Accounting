package com.maymoney.app.cloud

import com.maymoney.app.data.backup.BackupEnvelopeWriter
import com.maymoney.app.data.backup.BackupStorageExtractor
import com.maymoney.app.data.backup.CloudBackupCipherImpl
import com.maymoney.app.data.backup.EncryptedBackupDecoder
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.repository.CloudBackupCipher
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

/** N20: رمزگذاری پشتیبان ابری = همان قالب 203؛ رمزگشایی همان پاکت «دانلود فایل پشتیبان» را از نو می‌سازد. */
class CloudBackupCipherImplTest {
    private val root: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/backup/js-backup-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val storage: Map<String, String> = root.getValue("scenarios").jsonObject.getValue("envelope").jsonObject.getValue("storage").jsonObject
        .filterValues { it != JsonNull }.mapValues { it.value.jsonPrimitive.content }
    private val stamp = BackupStamp(1_780_000_000_000L, "۱۰ دی ۱۴۰۵، ۱۷:۵۳", "1405/10/10", "1405-10-10_17-53-07")
    private val cipher = CloudBackupCipherImpl()
    private val pass = "a-long-passphrase-۱۲۳"

    @Test
    fun roundTripRebuildsTheSameManualBackupAndStays203Compatible() {
        val text = BackupEnvelopeWriter.manual(storage, stamp)
        val sealed = cipher.encrypt(text, pass)
        assertTrue(cipher.isEncrypted(sealed))
        assertFalse(cipher.isEncrypted(text))
        assertFalse(sealed.contains("hesabno:transactions"))
        assertEquals(text, cipher.decrypt(sealed, pass))
        // همان قالب 203: رمزگشای موجود ورودی‌ها را می‌خواند و `BackupStorageExtractor` همان نگاشت را می‌سازد؛ هرگز ارز.
        val entries = EncryptedBackupDecoder.decode(sealed, pass)
        assertTrue(entries.all { it.first.startsWith("hesabno:") })
        assertFalse(entries.any { it.first == "hesabno:currency" })
        val snapshot = BackupStorageExtractor.fromEncryptedEntries(entries)
        assertEquals(storage["hesabno:transactions"], snapshot.values["hesabno:transactions"])
        val env = LegacyJson.parseToJsonElement(sealed).jsonObject
        assertEquals("hesabno-encrypted-backup", env.getValue("format").jsonPrimitive.content)
        assertEquals("310000", env.getValue("kdf").jsonObject.getValue("iterations").jsonPrimitive.content)
    }

    @Test
    fun wrongPassphraseIsReportedAndTwoEncryptionsDiffer() {
        val text = BackupEnvelopeWriter.manual(storage, stamp)
        val a = cipher.encrypt(text, pass)
        val b = cipher.encrypt(text, pass)
        assertNotEquals(a, b) // salt و iv تازه
        assertThrows(CloudBackupCipher.WrongPassphrase::class.java) { cipher.decrypt(a, "another-long-passphrase") }
        assertThrows(CloudBackupCipher.WrongPassphrase::class.java) { cipher.decrypt("{\"format\":\"x\"}", pass) }
    }

    @Test
    fun fingerprintIgnoresTheMomentButNotTheData() {
        val a = BackupEnvelopeWriter.manual(storage, stamp)
        val later = BackupEnvelopeWriter.manual(storage, stamp.copy(timestamp = stamp.timestamp + 60_000, createdAt = "۱۰ دی ۱۴۰۵، ۱۷:۵۴"))
        assertEquals(cipher.fingerprint(a), cipher.fingerprint(later))
        val changed = BackupEnvelopeWriter.manual(storage + ("hesabno:shortcuts" to "[]"), stamp)
        assertNotEquals(cipher.fingerprint(a), cipher.fingerprint(changed))
    }
}
