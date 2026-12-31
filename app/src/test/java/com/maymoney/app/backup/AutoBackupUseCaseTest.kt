package com.maymoney.app.backup

import com.maymoney.app.data.repository.AutoBackupFileRepositoryImpl
import com.maymoney.app.domain.model.AutoBackupRunResult
import com.maymoney.app.domain.model.AutoBackupTrigger
import com.maymoney.app.domain.model.BackupFilePreview
import com.maymoney.app.domain.model.BackupJsonExport
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.BackupWriteResult
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.OnboardingSource
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.BackupWriteRepository
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.repository.OnboardingRepository
import com.maymoney.app.domain.usecase.backup.AutoBackupRules
import com.maymoney.app.domain.usecase.backup.AutoBackupUseCase
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** B199: پشتیبان خودکار همان JSON دستی را می‌نویسد، ۷ فایل نگه می‌دارد و از اجرای اول/پایگاه خالی/خاموش می‌گذرد. */
class AutoBackupUseCaseTest {
    private val day = 24L * AutoBackupRules.HOUR_MS
    private val start = 1_780_000_000_000L

    private class Prefs : DevicePreferenceRepository {
        val map = mutableMapOf<String, String>()
        override fun get(key: String): String? = map[key]
        override fun put(values: Map<String, String>) { map.putAll(values) }
        override fun remove(keys: Collection<String>) { keys.forEach(map::remove) }
    }

    private class Onboarding(var done: Boolean) : OnboardingRepository {
        override suspend fun source() = OnboardingSource(if (done) "1" else null, null, null, null, null, null, null)
        override suspend fun write(values: List<Pair<String, String>>) = error("auto backup never writes onboarding keys")
        override suspend fun remove(key: String) = error("auto backup never writes onboarding keys")
        override suspend fun profile(): UserProfile? = null
        override suspend fun saveProfile(profile: UserProfile) = error("never")
    }

    private class Backups(var accounts: Int = 198, var documents: Int = 3) : BackupWriteRepository {
        var calls = 0
        override suspend fun manualBackup(stamp: BackupStamp): BackupJsonExport {
            calls++
            return BackupJsonExport("{\"backup\":\"${stamp.shamsiDate}\"}", "MyMoney_Backup_${stamp.fileStamp}.json", accounts, documents)
        }
        override suspend fun recordManualBackup(stamp: BackupStamp, savedName: String, bytes: Int, accounts: Int, documents: Int) = error("auto backup must not touch the exported-files archive")
        override suspend fun markBackupDate(createdAt: String) = error("auto backup must not change hesabno:last_backup_date")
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
        override suspend fun counts(): Pair<Int, Int> = accounts to documents
    }

    private fun stamp(dayIndex: Int, hourOffset: Long = 0): BackupStamp {
        val d = (dayIndex + 1).toString().padStart(2, '0')
        return BackupStamp(start + dayIndex * day + hourOffset * AutoBackupRules.HOUR_MS, "$d دی ۱۴۰۵، ۱۰:۰۰", "1405/10/$d", "1405-10-${d}_10-00-${(dayIndex % 60).toString().padStart(2, '0')}")
    }

    private fun fixture(done: Boolean = true): Triple<AutoBackupUseCase, Prefs, Backups> {
        val dir = Files.createTempDirectory("auto-backups").toFile()
        val prefs = Prefs()
        val backups = Backups()
        return Triple(AutoBackupUseCase(backups, AutoBackupFileRepositoryImpl(dir), prefs, Onboarding(done)), prefs, backups)
    }

    @Test
    fun writesTheManualBackupTextOncePerDayAndKeepsSeven() = runBlocking {
        val (use, prefs, backups) = fixture()
        assertEquals(AutoBackupRunResult.WRITTEN, use.runIfDue(AutoBackupTrigger.DAILY_WORK, stamp(0)))
        assertEquals("{\"backup\":\"1405/10/01\"}", use.read("MyMoney_1405-10-01_10-00.json"))
        assertEquals(stamp(0).timestamp.toString(), prefs.map[DevicePreferenceKey.AUTO_BACKUP_LAST_TS])
        // باز شدن برنامه ۲ ساعت بعد ⇒ موعد نیست.
        assertEquals(AutoBackupRunResult.NOT_DUE, use.runIfDue(AutoBackupTrigger.APP_OPEN, stamp(0, 2)))
        for (i in 1 until 10) assertEquals(AutoBackupRunResult.WRITTEN, use.runIfDue(AutoBackupTrigger.DAILY_WORK, stamp(i)))
        val status = use.status()
        assertEquals(7, status.files.size)
        assertEquals("MyMoney_1405-10-10_10-00.json", status.files.first().name)
        assertEquals("MyMoney_1405-10-04_10-00.json", status.files.last().name)
        assertNull(use.read("MyMoney_1405-10-03_10-00.json"))
        assertEquals(stamp(9).createdAt, status.lastCreatedAt)
        assertTrue(status.enabled)
        assertEquals(10, backups.calls)
    }

    @Test
    fun aSecondBackupInTheSameMinuteGetsSecondsAndLegacyFilesStayListed() = runBlocking {
        val dir = Files.createTempDirectory("auto-backups").toFile()
        java.io.File(dir, "mymoney-auto-1405-09-30.json").writeText("{\"old\":1}")
        val prefs = Prefs()
        val use = AutoBackupUseCase(Backups(), AutoBackupFileRepositoryImpl(dir), prefs, Onboarding(true))
        val first = BackupStamp(start, "۱ دی ۱۴۰۵، ۱۷:۵۳", "1405/10/01", "1405-10-01_17-53-07")
        assertEquals(AutoBackupRunResult.WRITTEN, use.runIfDue(AutoBackupTrigger.DAILY_WORK, first))
        prefs.map.remove(DevicePreferenceKey.AUTO_BACKUP_LAST_TS)
        assertEquals(AutoBackupRunResult.WRITTEN, use.runIfDue(AutoBackupTrigger.DAILY_WORK, first.copy(timestamp = start + 1)))
        assertEquals(
            listOf("MyMoney_1405-10-01_17-53-07.json", "MyMoney_1405-10-01_17-53.json", "mymoney-auto-1405-09-30.json"),
            use.status().files.map { it.name },
        )
        assertEquals("{\"old\":1}", use.read("mymoney-auto-1405-09-30.json"))
    }

    @Test
    fun skipsWhenSwitchedOffFirstRunPendingOrDatabaseEmpty() = runBlocking {
        val (off, prefs, _) = fixture()
        off.setEnabled(false)
        assertEquals("0", prefs.map[DevicePreferenceKey.AUTO_BACKUP_ENABLED])
        assertEquals(AutoBackupRunResult.DISABLED, off.runIfDue(AutoBackupTrigger.DAILY_WORK, stamp(0)))
        assertFalse(off.status().enabled)

        val (pending, _, pendingBackups) = fixture(done = false)
        assertEquals(AutoBackupRunResult.FIRST_RUN_PENDING, pending.runIfDue(AutoBackupTrigger.APP_OPEN, stamp(0)))
        assertEquals(0, pendingBackups.calls)

        val (empty, emptyPrefs, emptyBackups) = fixture()
        emptyBackups.accounts = 0
        emptyBackups.documents = 0
        assertEquals(AutoBackupRunResult.EMPTY_DATABASE, empty.runIfDue(AutoBackupTrigger.DAILY_WORK, stamp(0)))
        assertTrue(empty.status().files.isEmpty())
        assertNull(emptyPrefs.map[DevicePreferenceKey.AUTO_BACKUP_LAST_TS])
    }

    @Test
    fun onlyAutoBackupNamesAreReadOrWritten() = runBlocking {
        val dir = Files.createTempDirectory("auto-backups").toFile()
        val files = AutoBackupFileRepositoryImpl(dir)
        assertFalse(files.write("../evil.json", "x"))
        assertTrue(files.write("mymoney-auto-1405-10-10.json", "{}"))
        java.io.File(dir, "keep.txt").writeText("not ours")
        assertEquals(listOf("mymoney-auto-1405-10-10.json"), files.list().map { it.name })
        assertNull(files.read("keep.txt"))
        files.delete("keep.txt")
        assertTrue(java.io.File(dir, "keep.txt").exists())
        assertFalse(java.io.File(dir, "mymoney-auto-1405-10-10.json.tmp").exists())
    }
}
