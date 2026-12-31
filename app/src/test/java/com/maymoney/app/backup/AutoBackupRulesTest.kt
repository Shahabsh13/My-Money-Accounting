package com.maymoney.app.backup

import com.maymoney.app.domain.model.AutoBackupTrigger
import com.maymoney.app.domain.usecase.backup.AutoBackupRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** B199 پشتیبان خودکار روزانه: نام فایل، نگه‌داری ۷ فایل و تصمیم زمان اجرا. */
class AutoBackupRulesTest {
    private val h = AutoBackupRules.HOUR_MS

    @Test
    fun legacyFileNameUsesTheTehranJalaliDateAndIsStillRecognised() {
        // نام B199 فایل‌های پیشین گوشی؛ از N20 فقط شناخته می‌شود (نوشتن تازه با `MyMoney_…`).
        assertEquals("mymoney-auto-1405-10-10.json", AutoBackupRules.legacyFileName("1405/10/10"))
        assertEquals("mymoney-auto-1405-01-02.json", AutoBackupRules.legacyFileName(" 1405/01/02 "))
        assertTrue(AutoBackupRules.isAutoBackupName("mymoney-auto-1405-10-10.json"))
        assertFalse(AutoBackupRules.isAutoBackupName("mymoney-auto-1405-10-10.json.tmp"))
        assertFalse(AutoBackupRules.isAutoBackupName("MyMoney_Backup_1405-10-10_12-00-00.json"))
        assertEquals("1405/10/10", AutoBackupRules.dateOf("mymoney-auto-1405-10-10.json"))
        assertNull(AutoBackupRules.dateOf("other.json"))
        // N20: نام تازه.
        assertTrue(AutoBackupRules.isAutoBackupName("MyMoney_1405-10-10_17-53.json"))
        assertTrue(AutoBackupRules.isAutoBackupName("MyMoney_1405-10-10_17-53-07.json"))
        assertFalse(AutoBackupRules.isAutoBackupName("MyMoney_1405-10-10_17-53.json.tmp"))
        assertEquals("1405/10/10", AutoBackupRules.dateOf("MyMoney_1405-10-10_17-53.json"))
        assertEquals("17:53", AutoBackupRules.timeOf("MyMoney_1405-10-10_17-53.json"))
        assertNull(AutoBackupRules.timeOf("mymoney-auto-1405-10-10.json"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun legacyFileNameRejectsANonJalaliStamp() {
        AutoBackupRules.legacyFileName("1405-10-10")
    }

    @Test
    fun retentionKeepsTheSevenNewestAcrossLegacyAndNewNames() {
        val legacy = (1..5).map { AutoBackupRules.legacyFileName("1405/09/${it.toString().padStart(2, '0')}") }
        val fresh = (6..10).map { "MyMoney_1405-09-${it.toString().padStart(2, '0')}_08-30.json" }
        val names = (legacy + fresh).shuffled() + "notes.txt" + "x.json.tmp"
        val victims = AutoBackupRules.retentionVictims(names)
        assertEquals(listOf("mymoney-auto-1405-09-03.json", "mymoney-auto-1405-09-02.json", "mymoney-auto-1405-09-01.json"), victims)
        // همان روز: نام تازه (۰۸:۳۰) پس از نام قدیمی (نیمه‌شب) و ثانیه‌دار پس از بی‌ثانیه.
        assertEquals(
            listOf("MyMoney_1405-09-04_08-30-05.json", "MyMoney_1405-09-04_08-30.json", "mymoney-auto-1405-09-04.json"),
            AutoBackupRules.newestFirst(listOf("mymoney-auto-1405-09-04.json", "MyMoney_1405-09-04_08-30.json", "MyMoney_1405-09-04_08-30-05.json")),
        )
        // تازه‌ترین اول؛ مرز سال: ۱۴۰۵/۰۱/۰۱ پس از ۱۴۰۴/۱۲/۲۹.
        assertEquals(
            listOf("mymoney-auto-1405-01-01.json", "mymoney-auto-1404-12-29.json"),
            AutoBackupRules.newestFirst(listOf("mymoney-auto-1404-12-29.json", "mymoney-auto-1405-01-01.json")),
        )
        assertEquals(emptyList<String>(), AutoBackupRules.retentionVictims(names.take(3)))
        assertEquals(7, AutoBackupRules.KEEP)
    }

    @Test
    fun dailyWorkRunsAfterTwentyHoursAndAppOpenOnlyAfterTwentyFour() {
        val now = 1_000_000_000_000L
        val daily = AutoBackupTrigger.DAILY_WORK
        val open = AutoBackupTrigger.APP_OPEN
        assertTrue(AutoBackupRules.isDue(daily, true, true, null, now))
        assertTrue(AutoBackupRules.isDue(open, true, true, null, now))
        assertTrue(AutoBackupRules.isDue(daily, true, true, now - 20 * h, now))
        assertFalse(AutoBackupRules.isDue(daily, true, true, now - 19 * h, now))
        assertFalse(AutoBackupRules.isDue(open, true, true, now - 23 * h, now))
        assertTrue(AutoBackupRules.isDue(open, true, true, now - 24 * h, now))
        // ساعت گوشی عقب رفته ⇒ اجرا.
        assertTrue(AutoBackupRules.isDue(open, true, true, now + h, now))
        // خاموش یا اجرای اول ناتمام ⇒ هرگز.
        assertFalse(AutoBackupRules.isDue(daily, false, true, null, now))
        assertFalse(AutoBackupRules.isDue(open, true, false, null, now))
    }

    @Test
    fun switchDefaultsOnAndEmptyDatabaseIsSkipped() {
        assertTrue(AutoBackupRules.enabledFrom(null))
        assertTrue(AutoBackupRules.enabledFrom("1"))
        assertFalse(AutoBackupRules.enabledFrom("0"))
        assertEquals("0", AutoBackupRules.enabledValue(false))
        assertTrue(AutoBackupRules.isEmpty(0, 0))
        assertFalse(AutoBackupRules.isEmpty(198, 0))
        assertFalse(AutoBackupRules.isEmpty(0, 1))
    }
}
