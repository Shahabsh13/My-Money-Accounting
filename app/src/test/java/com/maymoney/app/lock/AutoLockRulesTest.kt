package com.maymoney.app.lock

import com.maymoney.app.domain.usecase.lock.AutoLockRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** B212: قواعد خالص «قفل خودکار» — گزینه‌ها، پیش‌فرض = رفتار پیشین، و مرز «بیشتر از» مدت انتخابی. */
class AutoLockRulesTest {
    @Test
    fun choicesInTheApprovedOrderWithTheApprovedLabels() {
        assertEquals(listOf("close", "exit", "1m", "5m", "15m", "30m"), AutoLockRules.CHOICES.map { it.id })
        assertEquals(
            listOf("فقط با بستن کامل برنامه", "هر بار خروج از برنامه", "بعد از ۱ دقیقه", "بعد از ۵ دقیقه", "بعد از ۱۵ دقیقه", "بعد از ۳۰ دقیقه"),
            AutoLockRules.CHOICES.map { it.label },
        )
        assertEquals(listOf(null, 0L, 60_000L, 300_000L, 900_000L, 1_800_000L), AutoLockRules.CHOICES.map { it.afterMillis })
    }

    @Test
    fun defaultIsTheCurrentBehaviourAndUnknownValuesFallBack() {
        assertEquals("close", AutoLockRules.DEFAULT.id)
        assertNull(AutoLockRules.DEFAULT.afterMillis)
        assertEquals(AutoLockRules.DEFAULT, AutoLockRules.parse(null))
        assertEquals(AutoLockRules.DEFAULT, AutoLockRules.parse(""))
        assertEquals(AutoLockRules.DEFAULT, AutoLockRules.parse("2m"))
        assertEquals("5m", AutoLockRules.parse(" 5m ").id)
        assertNull(AutoLockRules.valid("7m"))
        // سازگاری: مقدار پیش‌فرض ذخیره‌شدهٔ نسخهٔ پیشین (`close`) همان گزینهٔ اول است.
        assertEquals(AutoLockRules.CHOICES.first(), AutoLockRules.parse("close"))
        assertEquals("exit", AutoLockRules.parse("exit").id)
    }

    @Test
    fun relocksOnlyAfterMoreThanTheChosenTimeWithTheLockOn() {
        val one = AutoLockRules.parse("1m")
        assertFalse(AutoLockRules.shouldRelock(one, lockOn = true, backgroundMillis = 59_999))
        assertFalse("exactly the chosen time is not more than it", AutoLockRules.shouldRelock(one, lockOn = true, backgroundMillis = 60_000))
        assertTrue(AutoLockRules.shouldRelock(one, lockOn = true, backgroundMillis = 60_001))
        assertFalse("no lock set", AutoLockRules.shouldRelock(one, lockOn = false, backgroundMillis = 3_600_000))
        assertFalse("negative elapsed (clock change)", AutoLockRules.shouldRelock(one, lockOn = true, backgroundMillis = -5))
        val thirty = AutoLockRules.parse("30m")
        assertFalse(AutoLockRules.shouldRelock(thirty, lockOn = true, backgroundMillis = 29 * 60_000L))
        assertTrue(AutoLockRules.shouldRelock(thirty, lockOn = true, backgroundMillis = 31 * 60_000L))
        // «فقط با بستن کامل برنامه»: برگشت از پس‌زمینه هرگز قفل نمی‌کند (فقط باز شدن تازهٔ برنامه، مثل پیش).
        assertFalse(AutoLockRules.shouldRelock(AutoLockRules.DEFAULT, lockOn = true, backgroundMillis = Long.MAX_VALUE))
    }

    @Test
    fun everyExitRelocksOnEveryReturnImmediately() {
        val exit = AutoLockRules.ON_EXIT
        assertTrue(AutoLockRules.shouldRelock(exit, lockOn = true, backgroundMillis = 0))
        assertTrue(AutoLockRules.shouldRelock(exit, lockOn = true, backgroundMillis = 1))
        assertTrue(AutoLockRules.shouldRelock(exit, lockOn = true, backgroundMillis = 3_600_000))
        assertTrue("even a clock change", AutoLockRules.shouldRelock(exit, lockOn = true, backgroundMillis = -5))
        assertFalse("no lock set", AutoLockRules.shouldRelock(exit, lockOn = false, backgroundMillis = 10_000))
    }

    /** B216: برگشت از صفحهٔ سیستمی‌ای که خود برنامه باز کرد (انتخابگر فایل، اشتراک، ورود گوگل، نصب‌کننده) در «هر بار خروج» قفل نمی‌کند. */
    @Test
    fun returningFromAnAppOpenedSystemScreenDoesNotRelockOnExit() {
        val exit = AutoLockRules.ON_EXIT
        assertFalse(AutoLockRules.shouldRelock(exit, lockOn = true, backgroundMillis = 20_000, appOpened = true))
        assertTrue(AutoLockRules.shouldRelock(exit, lockOn = true, backgroundMillis = 20_000, appOpened = false))
        // گزینهٔ زمان‌دار همچنان با مدت: ماندن بیش از ۵ دقیقه در انتخابگر فایل قفل می‌کند.
        val five = AutoLockRules.CHOICES.first { it.id == "5m" }
        assertTrue(AutoLockRules.shouldRelock(five, lockOn = true, backgroundMillis = 6 * 60_000L, appOpened = true))
        assertFalse(AutoLockRules.shouldRelock(five, lockOn = true, backgroundMillis = 60_000L, appOpened = true))
    }
}
