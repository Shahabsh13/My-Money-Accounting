package com.maymoney.app.cloud

import com.maymoney.app.data.backup.CloudBackupCipherImpl
import com.maymoney.app.domain.model.BackupFilePreview
import com.maymoney.app.domain.model.BackupJsonExport
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.BackupWriteResult
import com.maymoney.app.domain.model.CloudAuthResult
import com.maymoney.app.domain.model.CloudBackupFile
import com.maymoney.app.domain.model.CloudDriveException
import com.maymoney.app.domain.model.CloudRestoreText
import com.maymoney.app.domain.model.CloudSyncOutcome
import com.maymoney.app.domain.model.CloudTokenResult
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.OnboardingSource
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.BackupWriteRepository
import com.maymoney.app.domain.repository.CloudDriveRepository
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.repository.GoogleAccountGateway
import com.maymoney.app.domain.repository.OnboardingRepository
import com.maymoney.app.domain.usecase.cloud.CloudSyncUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** N20: بارگذاری، صف آفلاین، نگه‌داری ۱۰ نسخه، رمزگذاری، ۴۰۱ و بازیابی آخرین پشتیبان — با درایو و گوگل ساختگی. */
class CloudSyncUseCaseTest {
    private class Prefs : DevicePreferenceRepository {
        val map = mutableMapOf<String, String>()
        override fun get(key: String): String? = map[key]
        override fun put(values: Map<String, String>) { map.putAll(values) }
        override fun remove(keys: Collection<String>) { keys.forEach(map::remove) }
    }

    private class Onboarding(var done: Boolean = true) : OnboardingRepository {
        override suspend fun source() = OnboardingSource(if (done) "1" else null, null, null, null, null, null, null)
        override suspend fun write(values: List<Pair<String, String>>) = error("never")
        override suspend fun remove(key: String) = error("never")
        override suspend fun profile(): UserProfile? = null
        override suspend fun saveProfile(profile: UserProfile) = error("never")
    }

    private class Backups(var data: String = "1", var accounts: Int = 198) : BackupWriteRepository {
        override suspend fun manualBackup(stamp: BackupStamp) = BackupJsonExport(
            """{"version":"5.1","exportDate":"${stamp.createdAt}","shamsiDate":"${stamp.shamsiDate}","timestamp":${stamp.timestamp},"currency":"rial","storageData":{"hesabno:transactions":"[$data]"},"settingsData":{"hesabno:theme":"dark","hesabno:currency":null}}""",
            "n", accounts, 3,
        )
        override suspend fun recordManualBackup(stamp: BackupStamp, savedName: String, bytes: Int, accounts: Int, documents: Int) = error("cloud sync must not write user data")
        override suspend fun markBackupDate(createdAt: String) = error("cloud sync must not write hesabno:last_backup_date (it would re-trigger itself)")
        override suspend fun excelBackup(stamp: BackupStamp): ExportFile = error("never")
        override suspend fun beforeResetBackup(timestamp: Long, isoDate: String): Pair<String, String> = error("never")
        override suspend fun preview(text: String, today: String): BackupFilePreview? = error("never")
        override suspend fun restore(text: String, choice: BackupRestoreChoice, stamp: BackupStamp): BackupWriteResult = error("never")
        override suspend fun onboardingRestore(text: String): BackupWriteResult = error("never")
        override suspend fun reset(): BackupWriteResult = error("never")
        override suspend fun hasResetSafety(): Boolean = false
        override suspend fun restoreResetSafety(): BackupWriteResult = error("never")
        override suspend fun lockState(): Pair<String?, String?> = null to null
        override suspend fun safeRepair(key: String): String? = error("never")
        override suspend fun counts(): Pair<Int, Int> = accounts to 3
    }

    private class Drive : CloudDriveRepository {
        val files = linkedMapOf<String, Pair<CloudBackupFile, String>>()
        var offline = false
        var rejectToken: String? = null
        var next = 0
        var clock = 1_000L
        private fun guard(token: String) {
            if (offline) throw CloudDriveException(CloudDriveException.Kind.NETWORK, "offline")
            if (token == rejectToken) throw CloudDriveException(CloudDriveException.Kind.AUTH, "401")
        }
        override suspend fun list(token: String): List<CloudBackupFile> { guard(token); return files.values.map { it.first } }
        override suspend fun upload(token: String, name: String, text: String): CloudBackupFile {
            guard(token)
            val f = CloudBackupFile("f${next++}", name, clock++, text.length.toLong())
            files[f.id] = f to text
            return f
        }
        override suspend fun download(token: String, id: String): String { guard(token); return files.getValue(id).second }
        override suspend fun delete(token: String, id: String) { guard(token); files.remove(id) }
    }

    private class Google : GoogleAccountGateway {
        var tokens = ArrayDeque(listOf("t1"))
        var result: CloudTokenResult? = null
        val invalidated = mutableListOf<String>()
        var signedOut = false
        override suspend fun signIn() = CloudAuthResult.Linked("me@gmail.com")
        override suspend fun accessToken(email: String, interactive: Boolean): CloudTokenResult =
            result ?: CloudTokenResult.Token(if (tokens.size > 1) tokens.removeFirst() else tokens.first())
        override suspend fun invalidate(token: String) { invalidated += token }
        override suspend fun signOut() { signedOut = true }
    }

    private var now = 1_780_000_000_000L
    private fun stamp(minute: Int) = BackupStamp(now + minute * 60_000L, "۱۰ دی ۱۴۰۵، ۱۷:${minute.toString().padStart(2, '0')}", "1405/10/10", "1405-10-10_17-${minute.toString().padStart(2, '0')}-00")

    private class Fx(val use: CloudSyncUseCase, val prefs: Prefs, val drive: Drive, val google: Google, val backups: Backups, val onboarding: Onboarding)

    private fun fx(linked: Boolean = true): Fx {
        val prefs = Prefs()
        val drive = Drive()
        val google = Google()
        val backups = Backups()
        val onboarding = Onboarding()
        val use = CloudSyncUseCase(backups, drive, google, prefs, CloudBackupCipherImpl(), onboarding) { now }
        if (linked) use.link("me@gmail.com")
        return Fx(use, prefs, drive, google, backups, onboarding)
    }

    @Test
    fun uploadsOnlyQueuedChangesAndSkipsIdenticalData() = runBlocking {
        val f = fx()
        assertEquals(CloudSyncOutcome.UNCHANGED, f.use.sync(stamp(1), force = false)) // صف خالی
        assertTrue(f.use.markChanged())
        assertTrue(f.use.hasPending())
        assertEquals(CloudSyncOutcome.UPLOADED, f.use.sync(stamp(2), force = false))
        assertFalse(f.use.hasPending())
        assertEquals(listOf("MyMoney_1405-10-10_17-02.json"), f.drive.files.values.map { it.first.name })
        assertEquals(now.toString(), f.prefs.map[DevicePreferenceKey.CLOUD_LAST_SYNC_TS])
        // تغییری که دادهٔ پشتیبان را عوض نمی‌کند ⇒ بی بارگذاری، صف خالی می‌شود.
        f.use.markChanged()
        assertEquals(CloudSyncOutcome.UNCHANGED, f.use.sync(stamp(3), force = false))
        assertFalse(f.use.hasPending())
        assertEquals(1, f.drive.files.size)
        // «همگام‌سازی الان» همیشه یک نسخه می‌فرستد؛ همان دقیقه ⇒ نام ثانیه‌دار.
        assertEquals(CloudSyncOutcome.UPLOADED, f.use.sync(stamp(2), force = true))
        assertEquals(setOf("MyMoney_1405-10-10_17-02.json", "MyMoney_1405-10-10_17-02-00.json"), f.drive.files.values.map { it.first.name }.toSet())
    }

    @Test
    fun cloudKeepsTenAfterEachUpload() = runBlocking {
        val f = fx()
        for (i in 0 until 13) {
            f.backups.data = "$i"
            f.use.markChanged()
            assertEquals(CloudSyncOutcome.UPLOADED, f.use.sync(stamp(i + 10), force = false))
        }
        assertEquals(10, f.drive.files.size)
        assertEquals("MyMoney_1405-10-10_17-13.json", f.drive.files.values.minByOrNull { it.first.modifiedMillis }!!.first.name)
    }

    @Test
    fun offlineChangesStayQueuedAndAreSoftErrors() = runBlocking {
        val f = fx()
        f.use.markChanged()
        f.drive.offline = true
        assertEquals(CloudSyncOutcome.NETWORK_ERROR, f.use.sync(stamp(1), force = false))
        assertTrue(f.use.hasPending())
        assertEquals(CloudSyncOutcome.NETWORK_ERROR, f.use.status().lastOutcome)
        f.google.result = CloudTokenResult.NetworkError("vpn")
        assertEquals(CloudSyncOutcome.NETWORK_ERROR, f.use.sync(stamp(2), force = false))
        f.google.result = null
        f.drive.offline = false
        assertEquals(CloudSyncOutcome.UPLOADED, f.use.sync(stamp(3), force = false))
        assertFalse(f.use.hasPending())
        assertNull(f.use.status().lastOutcome)
    }

    @Test
    fun aRejectedTokenIsClearedAndRetriedOnceThenAsksForSignIn() = runBlocking {
        val f = fx()
        f.drive.rejectToken = "t1"
        f.google.tokens = ArrayDeque(listOf("t1", "t2"))
        assertEquals(CloudSyncOutcome.UPLOADED, f.use.sync(stamp(1), force = true))
        assertEquals(listOf("t1"), f.google.invalidated)
        f.google.tokens = ArrayDeque(listOf("t1"))
        assertEquals(CloudSyncOutcome.NEEDS_SIGN_IN, f.use.sync(stamp(2), force = true))
        f.google.result = CloudTokenResult.NeedsSignIn
        assertEquals(CloudSyncOutcome.NEEDS_SIGN_IN, f.use.sync(stamp(3), force = true))
        assertEquals(CloudSyncOutcome.NEEDS_SIGN_IN, f.use.status().lastOutcome)
    }

    @Test
    fun nothingHappensUnlinkedDuringFirstRunOrWithAnEmptyDatabase() = runBlocking {
        val un = fx(linked = false)
        assertFalse(un.use.markChanged())
        assertEquals(CloudSyncOutcome.NOT_LINKED, un.use.sync(stamp(1), force = true))
        val first = fx()
        first.onboarding.done = false
        assertEquals(CloudSyncOutcome.FIRST_RUN_PENDING, first.use.sync(stamp(1), force = true))
        val empty = fx()
        empty.backups.accounts = 0
        empty.use.markChanged()
        // پایگاه خالی شمرده نمی‌شود فقط وقتی سندی هم نیست؛ این‌جا ۳ سند ⇒ بارگذاری می‌شود.
        assertEquals(CloudSyncOutcome.UPLOADED, empty.use.sync(stamp(1), force = false))
        assertTrue(first.drive.files.isEmpty() && un.drive.files.isEmpty())
    }

    @Test
    fun unlinkClearsOnlyDevicePrefsAndSignsOut() = runBlocking {
        val f = fx()
        f.use.setPassphrase("a-long-passphrase")
        f.use.markChanged()
        f.use.sync(stamp(1), force = false)
        f.use.unlink()
        assertTrue(f.google.signedOut)
        assertTrue(DevicePreferenceKey.CLOUD_KEYS.none { it in f.prefs.map })
        assertFalse(f.use.status().linked)
        assertEquals(1, f.drive.files.size) // پشتیبان‌های ابر دست نمی‌خورند
    }

    @Test
    fun encryptedUploadsRestoreWithThePassphrase() = runBlocking {
        val f = fx()
        assertEquals(com.maymoney.app.domain.usecase.cloud.CloudSyncRules.PASSPHRASE_SHORT, f.use.setPassphrase("short"))
        assertNull(f.use.setPassphrase("a-long-passphrase"))
        assertTrue(f.use.status().encrypted)
        assertEquals(CloudSyncOutcome.UPLOADED, f.use.sync(stamp(5), force = true))
        val stored = f.drive.files.values.single().second
        assertTrue(stored.contains("hesabno-encrypted-backup"))
        assertFalse(stored.contains("hesabno:transactions"))
        // همین دستگاه: گذرواژهٔ ذخیره‌شده.
        val ready = f.use.latestText() as CloudRestoreText.Ready
        assertTrue(ready.text.contains("\"hesabno:transactions\": \"[1]\""))
        assertEquals("MyMoney_1405-10-10_17-05.json", ready.name)
        // گوشی تازه: بی گذرواژه ⇒ پرسش؛ نادرست ⇒ دوباره؛ درست ⇒ متن و رمزگذاری روشن با همان گذرواژه.
        f.prefs.map.remove(DevicePreferenceKey.CLOUD_PASSPHRASE)
        assertEquals(CloudRestoreText.NeedsPassword("MyMoney_1405-10-10_17-05.json", wrong = false), f.use.latestText())
        assertEquals(CloudRestoreText.NeedsPassword("MyMoney_1405-10-10_17-05.json", wrong = true), f.use.latestText("wrong-passphrase!"))
        assertTrue(f.use.latestText("a-long-passphrase") is CloudRestoreText.Ready)
        assertEquals("a-long-passphrase", f.prefs.map[DevicePreferenceKey.CLOUD_PASSPHRASE])
    }

    @Test
    fun latestTextPicksTheNewestPlainBackupOrReportsNone() = runBlocking {
        val f = fx()
        assertEquals(CloudRestoreText.NoBackups, f.use.latestText())
        f.backups.data = "old"
        f.use.sync(stamp(1), force = true)
        f.backups.data = "new"
        f.use.sync(stamp(2), force = true)
        val (files, failure) = f.use.listBackups()
        assertNull(failure)
        assertEquals(listOf("MyMoney_1405-10-10_17-02.json", "MyMoney_1405-10-10_17-01.json"), files.map { it.name })
        val ready = f.use.latestText() as CloudRestoreText.Ready
        assertTrue(ready.text.contains("[new]"))
        f.drive.offline = true
        assertEquals(CloudSyncOutcome.NETWORK_ERROR, (f.use.latestText() as CloudRestoreText.Failed).outcome)
    }
}
