package com.maymoney.app.backup

import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.usecase.backup.BackupNameRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** N20: نام یکسان همهٔ پشتیبان‌ها `MyMoney_<yyyy-MM-dd>_<HH-mm>.json`؛ ثانیه/شماره فقط برای نام تکراری. */
class BackupNameRulesTest {
    private val stamp = BackupStamp(1L, "۱۰ دی ۱۴۰۵، ۱۷:۵۳", "1405/10/10", "1405-10-10_17-53-07")

    @Test
    fun baseNameIsJalaliDateAndMinute() {
        assertEquals("MyMoney_1405-10-10_17-53.json", BackupNameRules.fileName(stamp))
        assertEquals("MyMoney_1405-01-02_00-05.json", BackupNameRules.fileName(stamp.copy(fileStamp = "1405-01-02_00-05-59")))
    }

    @Test
    fun collisionsAddSecondsThenACounter() {
        assertEquals("MyMoney_1405-10-10_17-53.json", BackupNameRules.uniqueName(stamp, listOf("MyMoney_1405-10-10_17-52.json")))
        assertEquals("MyMoney_1405-10-10_17-53-07.json", BackupNameRules.uniqueName(stamp, listOf("MyMoney_1405-10-10_17-53.json")))
        assertEquals(
            "MyMoney_1405-10-10_17-53-07_2.json",
            BackupNameRules.uniqueName(stamp, listOf("MyMoney_1405-10-10_17-53.json", "MyMoney_1405-10-10_17-53-07.json")),
        )
        assertEquals(
            "MyMoney_1405-10-10_17-53-07_3.json",
            BackupNameRules.uniqueName(
                stamp, listOf("MyMoney_1405-10-10_17-53.json", "MyMoney_1405-10-10_17-53-07.json", "MyMoney_1405-10-10_17-53-07_2.json"),
            ),
        )
    }

    @Test
    fun recognisesOnlyItsOwnNamesAndSortsChronologically() {
        for (n in listOf("MyMoney_1405-10-10_17-53.json", "MyMoney_1405-10-10_17-53-07.json", "MyMoney_1405-10-10_17-53-07_2.json")) {
            assertTrue(n, BackupNameRules.isBackupName(n))
        }
        for (n in listOf("My-Money-Backup-1405-10-10_17-53-07.json", "MyMoney_1405-10-10.json", "MyMoney_1405-10-10_17-53.json.tmp", "x.json")) {
            assertFalse(n, BackupNameRules.isBackupName(n))
        }
        assertEquals("1405/10/10", BackupNameRules.dateOf("MyMoney_1405-10-10_17-53.json"))
        assertEquals("17:53", BackupNameRules.timeOf("MyMoney_1405-10-10_17-53-07_2.json"))
        assertNull(BackupNameRules.sortKey("other.json"))
        val names = listOf(
            "MyMoney_1405-10-10_17-53-07_2.json", "MyMoney_1404-12-29_23-59.json", "MyMoney_1405-10-10_17-53.json",
            "MyMoney_1405-10-10_17-53-07.json", "MyMoney_1405-01-01_00-00.json",
        )
        assertEquals(
            listOf(
                "MyMoney_1404-12-29_23-59.json", "MyMoney_1405-01-01_00-00.json", "MyMoney_1405-10-10_17-53.json",
                "MyMoney_1405-10-10_17-53-07.json", "MyMoney_1405-10-10_17-53-07_2.json",
            ),
            names.sortedBy { BackupNameRules.sortKey(it) },
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAMalformedStamp() {
        BackupNameRules.fileName(stamp.copy(fileStamp = "1405/10/10 17:53"))
    }
}
