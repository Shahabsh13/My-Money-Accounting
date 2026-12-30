package com.maymoney.app.reminders

import com.maymoney.app.domain.model.ReminderCheck
import com.maymoney.app.domain.model.ReminderInstallment
import com.maymoney.app.domain.model.ReminderSource
import com.maymoney.app.domain.usecase.reminders.ReminderRules
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * یادآورهای زمان‌بندی‌شده (برگردان `MainActivity.scheduleDailyReminder`/`deliverFinancialReminders`/گیرنده‌ها + 218 و سازنده‌های متن
 * 067): جدول‌های زیر مستقیم از همان کد Java/JS خوانده شده‌اند. B167–B170 اصلاح‌های فقط Native‌اند.
 */
class ReminderRulesTest {
    private val tehran = ZoneId.of("Asia/Tehran")

    private fun check(
        id: String? = "7", status: String? = "issued", due: String? = "1405/09/19", date: String? = "1405/09/01",
        category: String? = null, dest: String? = null, cd: String? = null, cs: String? = null, account: String? = "اسناد پرداختنی",
        title: String? = "چک اجاره", number: String? = "7720", method: String? = "check", has: Boolean = true,
    ) = ReminderCheck(id, method, has, number, status, due, date, category, dest, cd, cs, account, title)

    private fun inst(
        id: String? = "501", status: String? = "pending", due: String? = "1405/09/20", loanFound: Boolean = true, loanStatus: String? = "active",
        loanName: String? = "وام مسکن", reminder: Boolean? = null, instLoanName: String? = "وام مسکن", loanTitle: String? = null,
    ) = ReminderInstallment(id, "5", "1", status, due, null, null, null, instLoanName, loanFound, loanStatus, loanTitle, null, loanName, reminder)

    private fun source(
        checks: List<ReminderCheck> = emptyList(), installments: List<ReminderInstallment> = emptyList(), days: String? = null,
        time: String? = null, reminder: String? = null, allowed: Boolean = true, title: String? = null, body: String? = null,
    ) = ReminderSource(checks, installments, days, time, reminder, allowed, title, body)

    private fun entry(target: String, diff: Long, days: Int) = ReminderRules.Entry("x", target, 100L + diff, days, "t", "b")

    @Test
    fun dueDayIsTheGregorianEpochDayOfTheJalaliDate() {
        assertEquals(LocalDate.of(2026, 12, 10).toEpochDay(), ReminderRules.dueDay("1405/09/19"))
        assertEquals(LocalDate.of(2026, 12, 10).toEpochDay(), ReminderRules.dueDay("۱۴۰۵-۰۹-۱۹"))
        assertNull(ReminderRules.dueDay("1405/13/01"))
        assertNull(ReminderRules.dueDay("فردا"))
        assertNull(ReminderRules.dueDay(null))
    }

    @Test
    fun alertDaysFollowNumberOrThreeThenJavaMaxOne() {
        assertEquals(3, ReminderRules.alertDays(null))
        assertEquals(3, ReminderRules.alertDays(""))
        assertEquals(3, ReminderRules.alertDays("abc"))
        assertEquals(3, ReminderRules.alertDays("0"))
        assertEquals(5, ReminderRules.alertDays("5"))
        assertEquals(7, ReminderRules.alertDays(" 7 "))
        assertEquals(2, ReminderRules.alertDays("2.5"))
        assertEquals(1, ReminderRules.alertDays("-2"))
    }

    @Test
    fun deliveryDaysForChecksAndInstallments() {
        val c = ReminderRules.TARGET_CHECKS
        val l = ReminderRules.TARGET_LOANS
        // چک با days = 3: ۳، ۲، ۱ روز پیش و روز سررسید؛ پس از سررسید ۱، ۴، ۷، … روز.
        val checkDays = (-8L..5L).filter { ReminderRules.isDue(entry(c, it, 3), 100L) }
        assertEquals(listOf(-7L, -4L, -1L, 0L, 1L, 2L, 3L), checkDays)
        // قسط با days = 3: بی «۲ روز پیش».
        assertEquals(listOf(-7L, -4L, -1L, 0L, 1L, 3L), (-8L..5L).filter { ReminderRules.isDue(entry(l, it, 3), 100L) })
        // days = 1: فقط فردا و امروز (و پس از سررسید).
        assertFalse(ReminderRules.isDue(entry(c, 2, 1), 100L))
        assertTrue(ReminderRules.isDue(entry(c, 1, 1), 100L))
        // days = 2: چک «۲ روز پیش» با قاعدهٔ چک، قسط با diff == days (days ≥ 2).
        assertTrue(ReminderRules.isDue(entry(c, 2, 2), 100L))
        assertTrue(ReminderRules.isDue(entry(l, 2, 2), 100L))
        // days = 5: روز پنجم پیش، نه سوم و چهارم.
        assertEquals(listOf(0L, 1L, 2L, 5L), (0L..6L).filter { ReminderRules.isDue(entry(c, it, 5), 100L) })
        assertEquals(listOf(0L, 1L, 5L), (0L..6L).filter { ReminderRules.isDue(entry(l, it, 5), 100L) })
        // days ≤ 0 در قلم ⇒ max(1, days).
        assertTrue(ReminderRules.isDue(entry(c, 1, 0), 100L))
    }

    @Test
    fun prefixesUsePersianDigitsB167() {
        assertEquals("سررسید گذشته • ", ReminderRules.prefix(-1))
        assertEquals("امروز • ", ReminderRules.prefix(0))
        assertEquals("تا سررسید: ۳ روز • ", ReminderRules.prefix(3))
    }

    @Test
    fun checkEntriesEligibilityBodyAndId() {
        val e = ReminderRules.checkEntry(check(category = "علی"), 3)!!
        assertEquals("checks:7", e.id)
        assertEquals("checks", e.target)
        assertEquals("یادآوری سررسید چک", e.title)
        assertEquals("چک (علی) • سررسید: ۱۴۰۵/۰۹/۱۹", e.body)
        assertEquals(ReminderRules.dueDay("1405/09/19"), e.dueDay)
        assertEquals(3, e.days)
        for (s in listOf("received", "issued", "in_progress", "in_bank")) assertTrue(s, ReminderRules.checkEntry(check(status = s), 3) != null)
        for (s in listOf("cleared", "bounced", "cancelled", "", null)) assertNull(ReminderRules.checkEntry(check(status = s), 3))
        assertNull(ReminderRules.checkEntry(check(method = "cash"), 3))
        assertNull(ReminderRules.checkEntry(check(has = false), 3))
        // سررسید خالی ⇒ تاریخ سند؛ هر دو خالی ⇒ بیرون.
        assertEquals("چک (چک اجاره) • سررسید: ۱۴۰۵/۰۹/۰۱", ReminderRules.checkEntry(check(due = ""), 3)!!.body)
        assertNull(ReminderRules.checkEntry(check(due = null, date = null), 3))
        // طرف حساب: category → destinationAccount → نخستین مقصد مرکب → نخستین مبدأ مرکب → حساب (جز اسناد دریافتنی/پرداختنی) → عنوان.
        assertEquals("چک (ملت) • سررسید: ۱۴۰۵/۰۹/۱۹", ReminderRules.checkEntry(check(dest = "ملت"), 3)!!.body)
        assertEquals("چک (رضا) • سررسید: ۱۴۰۵/۰۹/۱۹", ReminderRules.checkEntry(check(cd = "رضا", cs = "صندوق"), 3)!!.body)
        assertEquals("چک (صندوق) • سررسید: ۱۴۰۵/۰۹/۱۹", ReminderRules.checkEntry(check(cs = "صندوق"), 3)!!.body)
        assertEquals("چک (بانک ملی) • سررسید: ۱۴۰۵/۰۹/۱۹", ReminderRules.checkEntry(check(account = "بانک ملی"), 3)!!.body)
        assertEquals("چک (حساب تفصیلی) • سررسید: ۱۴۰۵/۰۹/۱۹", ReminderRules.checkEntry(check(account = "اسناد دریافتنی", title = ""), 3)!!.body)
        // شناسه: id → شمارهٔ چک → سررسید.
        assertEquals("checks:7720", ReminderRules.checkEntry(check(id = null), 3)!!.id)
        assertEquals("checks:1405/09/19", ReminderRules.checkEntry(check(id = null, number = ""), 3)!!.id)
    }

    @Test
    fun installmentEntriesEligibilityAndLoanNameB169() {
        val e = ReminderRules.installmentEntry(inst(), 3)!!
        assertEquals("loans:501", e.id)
        assertEquals("یادآوری سررسید قسط", e.title)
        assertEquals("قسط (وام مسکن) • سررسید: ۱۴۰۵/۰۹/۲۰", e.body)
        // کلیدهای WebView (title/lender وام) اگر باشند مقدم‌اند؛ بی هیچ نامی «وام و اقساط».
        assertEquals("قسط (بانک رفاه) • سررسید: ۱۴۰۵/۰۹/۲۰", ReminderRules.installmentEntry(inst(loanTitle = " بانک رفاه "), 3)!!.body)
        assertEquals("قسط (وام و اقساط) • سررسید: ۱۴۰۵/۰۹/۲۰", ReminderRules.installmentEntry(inst(loanName = null, instLoanName = null), 3)!!.body)
        assertNull(ReminderRules.installmentEntry(inst(status = "paid"), 3))
        assertNull(ReminderRules.installmentEntry(inst(loanStatus = "completed"), 3))
        assertNull(ReminderRules.installmentEntry(inst(reminder = false), 3))
        assertTrue(ReminderRules.installmentEntry(inst(reminder = true), 3) != null)
        // وام پیدا نشد: وضعیت/یادآور وام بررسی نمی‌شود.
        assertTrue(ReminderRules.installmentEntry(inst(loanFound = false, loanStatus = null, loanName = null), 3) != null)
        assertEquals("loans:5:1", ReminderRules.installmentEntry(inst(id = null), 3)!!.id)
    }

    @Test
    fun planDeliveriesAndDelivered() {
        val s = source(checks = listOf(check(category = "علی")), installments = listOf(inst()), days = "3")
        val plan = ReminderRules.plan(s)
        assertEquals(2, plan.entries.size)
        assertEquals("21:00", plan.time)
        assertTrue(plan.enabled)
        val today = ReminderRules.dueDay("1405/09/17")!!
        val due = ReminderRules.deliveries(plan, today, emptySet())
        assertEquals(listOf("تا سررسید: ۲ روز • چک (علی) • سررسید: ۱۴۰۵/۰۹/۱۹", "تا سررسید: ۳ روز • قسط (وام مسکن) • سررسید: ۱۴۰۵/۰۹/۲۰"), due.map { it.body })
        assertEquals(listOf("checks", "loans"), due.map { it.target })
        assertEquals(listOf("loans:501"), ReminderRules.deliveries(plan, today, setOf("checks:7")).map { it.entryId })
        assertTrue(ReminderRules.deliveries(ReminderRules.plan(s.copy(notificationsAllowed = false)), today, emptySet()).isEmpty())
        assertEquals("08:30", ReminderRules.plan(s.copy(reminderTimeRaw = "08:30")).time)
    }

    @Test
    fun dailyReminderB168B170() {
        assertNull(ReminderRules.daily(source()))
        assertNull(ReminderRules.daily(source(reminder = "false")))
        assertEquals(ReminderRules.Notice("یادآوری ثبت روزانه", "وقتشه حسابامونو صاف کنیم", "home"), ReminderRules.daily(source(reminder = "true")))
        assertEquals(ReminderRules.Notice("ثبت کن", "هزینه‌های امروز", "home"), ReminderRules.daily(source(reminder = "true", title = " ثبت کن ", body = "هزینه‌های امروز")))
        assertNull(ReminderRules.daily(source(reminder = "true", allowed = false)))
    }

    @Test
    fun alarmTimeAndNextAlarm() {
        assertNull(ReminderRules.alarmTime(source()))
        assertEquals("22:15", ReminderRules.alarmTime(source(reminder = "true", time = "22:15")))
        assertEquals("21:00", ReminderRules.alarmTime(source(reminder = "true", time = "9:5")))
        assertEquals("07:00", ReminderRules.alarmTime(source(checks = listOf(check()), time = "07:00")))
        // برنامهٔ مالی خاموش و یادآور روزانه خاموش ⇒ بی هشدار.
        assertNull(ReminderRules.alarmTime(source(checks = listOf(check()), allowed = false, reminder = "true")))
        val now = ZonedDateTime.of(2026, 12, 30, 20, 0, 0, 0, tehran).toInstant().toEpochMilli()
        assertEquals(ZonedDateTime.of(2026, 12, 30, 21, 0, 0, 0, tehran).toInstant().toEpochMilli(), ReminderRules.nextAlarm("21:00", now, tehran))
        val at = ZonedDateTime.of(2026, 12, 30, 21, 0, 0, 0, tehran).toInstant().toEpochMilli()
        assertEquals(ZonedDateTime.of(2026, 12, 31, 21, 0, 0, 0, tehran).toInstant().toEpochMilli(), ReminderRules.nextAlarm("21:00", at, tehran))
        assertEquals(LocalDate.of(2026, 12, 30).toEpochDay(), ReminderRules.today(now, tehran))
    }

    @Test
    fun inactivitySteps() {
        val t = ReminderRules.INACTIVITY_THRESHOLD_MS
        assertEquals(ReminderRules.InactivityStep(false, 1_000L + t), ReminderRules.inactivity(1_000L, 2_000L, boot = false, allowed = true))
        assertEquals(ReminderRules.InactivityStep(true, null), ReminderRules.inactivity(1_000L, 1_000L + t - 60_000L, boot = false, allowed = true))
        assertEquals(ReminderRules.InactivityStep(true, null), ReminderRules.inactivity(0L, 5L, boot = false, allowed = true))
        assertEquals(ReminderRules.InactivityStep(false, null), ReminderRules.inactivity(0L, 5L, boot = true, allowed = true))
        assertEquals(ReminderRules.InactivityStep(true, null), ReminderRules.inactivity(1_000L, 1_000L + t, boot = true, allowed = true))
        assertEquals(ReminderRules.InactivityStep(false, 1_000L + t), ReminderRules.inactivity(1_000L, 2_000L, boot = true, allowed = true))
        // B168: اعلان‌ها خاموش.
        assertEquals(ReminderRules.InactivityStep(false, null), ReminderRules.inactivity(1_000L, 1_000L + t, boot = true, allowed = false))
    }
}
