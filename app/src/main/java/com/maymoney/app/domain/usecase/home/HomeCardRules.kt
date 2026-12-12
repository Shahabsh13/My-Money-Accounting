package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.ledger.LedgerStep
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * قواعد کارت ثابت «چک‌ها»، یک‌به‌یک از اسکریپت `090-hesabno-fixed-dashboard.js` (و بخش چکی `gk` در هسته).
 * عمداً خالص و بدون وابستگی است تا با آزمون JVM قفل شود؛ ناهمخوانی‌های JS (مثل نرمال نشدن ارقام عربی)
 * عیناً حفظ شده‌اند.
 */
object HomeCardRules {
    private val closedStatuses = setOf("cleared", "bounced", "refunded")
    private val inProgressStatuses = setOf("in_progress", "received", "issued", "in_bank")
    private val dateRegex = Regex("""^(\d{4})/(\d{1,2})/(\d{1,2})$""")

    /**
     * چک باز (Native): چک دارد، `cleared` نیست و طبق قاعدهٔ `Cs` برگشتی/لغوشده هم نیست ([LedgerStep.isCanceledCheck]:
     * `debtCanceled`، `bounced`/`refunded`/`returned`/… یا متن «برگشت/مسترد»). تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۰ (سؤال ۱):
     * قاعدهٔ `Cs` همه‌جا؛ `isOpenCheck` اسکریپت 090 فقط cleared/bounced/refunded را بسته می‌دانست ([webViewIsOpen]).
     */
    fun isOpen(transaction: Transaction): Boolean {
        val check = transaction.check ?: return false
        return check.status != "cleared" && !LedgerStep.isCanceledCheck(true, check.status, check.debtCanceled)
    }

    /** `isOpenCheck` خود 090 (فقط سند): چک دارد و وضعیتش cleared/bounced/refunded نیست (وضعیت نداشتن یعنی باز). */
    fun webViewIsOpen(transaction: Transaction): Boolean {
        val check = transaction.check ?: return false
        return check.status !in closedStatuses
    }

    /** `isReceivedCheck`: باز و (درآمدی، یا غیرهزینه‌ای با وضعیت received). */
    fun isReceived(transaction: Transaction): Boolean = isOpen(transaction) &&
        (transaction.type == "income" || (transaction.type != "expense" && transaction.check?.status == "received"))

    /** شرط بخش چکی `gk`: روش check، شیء چک و وضعیت در جریان؛ Native: چک `debtCanceled` (لغوشده طبق `Cs`) در جریان نیست. */
    fun isInProgressCheckDocument(transaction: Transaction): Boolean =
        transaction.method == "check" && transaction.check?.status in inProgressStatuses && transaction.check?.debtCanceled != true

    /**
     * `checkDueDate`: [raw] همان `check.dueDate || check.date` است. فقط ارقام فارسی نرمال و `-` به `/` تبدیل
     * می‌شود؛ سال بزرگ‌تر از ۱۷۰۰ میلادی فرض می‌شود و بقیه با `jalaliToGregorian` همان اسکریپت تبدیل می‌شوند.
     * روز/ماه خارج از بازه مثل `new Date` جاوااسکریپت سرریز می‌کند.
     */
    fun dueDate(raw: String?): LocalDate? {
        val text = normalizePersianDigits(raw.orEmpty()).replace('-', '/')
        val match = dateRegex.matchEntire(text) ?: return null
        val year = match.groupValues[1].toInt()
        val month = match.groupValues[2].toInt()
        val day = match.groupValues[3].toInt()
        return if (year > 1700) jsDate(year, month - 1, day) else jalaliToGregorian(year, month, day)
    }

    /** `checkDaysUntil`: فاصلهٔ روز تقویمی از [today] تا سررسید؛ null اگر تاریخ نامعتبر باشد. */
    fun daysUntil(raw: String?, today: LocalDate): Long? {
        val due = dueDate(raw) ?: return null
        return ChronoUnit.DAYS.between(today, due)
    }

    /** `check.dueDate || check.date` (رشتهٔ خالی یعنی false). */
    fun rawDueDate(dueDate: String?, dateFallback: String?): String? = if (!dueDate.isNullOrEmpty()) dueDate else dateFallback

    /** `jalaliToGregorian` اسکریپت 090 با همان حساب صحیح (تقسیم floor و باقی‌ماندهٔ JS). */
    fun jalaliToGregorian(jalaliYear: Int, jm: Int, jd: Int): LocalDate {
        val jy = jalaliYear + 1595
        var days = -355668L + 365L * jy + Math.floorDiv(jy, 33) * 8L + Math.floorDiv(jy % 33 + 3, 4) + jd +
            if (jm < 7) (jm - 1) * 31L else (jm - 1) * 30L + 6
        var gy = 400L * Math.floorDiv(days, 146097L)
        days %= 146097L
        if (days > 36524) {
            days -= 1
            gy += 100L * Math.floorDiv(days, 36524L)
            days %= 36524L
            if (days >= 365) days += 1
        }
        gy += 4L * Math.floorDiv(days, 1461L)
        days %= 1461L
        if (days > 365) {
            gy += Math.floorDiv(days - 1, 365L)
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leap = (gy % 4 == 0L && gy % 100 != 0L) || gy % 400 == 0L
        val monthDays = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < monthDays.size && gd > monthDays[gm]) {
            gd -= monthDays[gm]
            gm += 1
        }
        return jsDate(gy.toInt(), gm - 1, gd.toInt())
    }

    /** `new Date(year, monthIndex, day)` با سرریز ماه/روز. */
    private fun jsDate(year: Int, monthIndex: Int, day: Int): LocalDate =
        LocalDate.of(year, 1, 1).plusMonths(monthIndex.toLong()).plusDays(day.toLong() - 1)

    private fun normalizePersianDigits(value: String): String = buildString(value.length) {
        value.forEach { char -> append(if (char in '\u06F0'..'\u06F9') '0' + (char.code - 0x06F0) else char) }
    }
}
