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
    fun fileNameUsesTheTehranJalaliDate() {
        assertEquals("mymoney-auto-1405-10-10.json", AutoBackupRules.fileName("1405/10/10"))
        assertEquals("mymoney-auto-1405-01-02.json", AutoBackupRules.fileName(" 1405/01/02 "))
        assertTrue(AutoBackupRules.isAutoBackupName("mymoney-auto-1405-10-10.json"))
        assertFalse(AutoBackupRules.isAutoBackupName("mymoney-auto-1405-10-10.json.tmp"))
        assertFalse(AutoBackupRules.isAutoBackupName("MyMoney_Backup_1405-10-10_12-00-00.json"))
        assertEquals("1405/10/10", AutoBackupRules.dateOf("mymoney-auto-1405-10-10.json"))
        assertNull(AutoBackupRules.dateOf("other.json"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun fileNameRejectsANonJalaliStamp() {
        AutoBackupRules.fileName("1405-10-10")
    }

    @Test
    fun retentionKeepsTheSevenNewestByDateAndIgnoresOtherFiles() {
        val names = (1..10).map { AutoBackupRules.fileName("1405/09/${it.toString().padStart(2, '0')}") }.shuffled() + "notes.txt" + "x.json.tmp"
        val victims = AutoBackupRules.retentionVictims(names)
        assertEquals(listOf("mymoney-auto-1405-09-03.json", "mymoney-auto-1405-09-02.json", "mymoney-auto-1405-09-01.json"), victims)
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
