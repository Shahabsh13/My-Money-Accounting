package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.FiscalYear

/**
 * حد بالای تاریخ سند در فرم ثبت (`__hesabnoTransactionDateLimit` در `067-inline.js`): کوچک‌تر از «امروز» و پایان سال
 * مالی فعال باز (`Iq`)؛ مقایسه‌ها مثل JS **رشته‌ای** روی کلید نرمال `yyyy/MM/dd` (`__hesabnoFiscalDateKey`).
 */
object TransactionDateLimitRules {
    /** `__hesabnoFiscalDateKey`: ارقام لاتین، «-» به «/»، سه بخش ۱ تا ۴ رقمی، سال حداقل ۳ رقم، ماه ۱..۱۲، روز ۱..۳۱؛ وگرنه "". */
    fun fiscalDateKey(value: String?): String {
        val parts = JalaliCalendar.normalizeDigits((value ?: "").trim()).replace('-', '/').split('/')
        if (parts.size != 3 || parts.any { !Regex("^\\d{1,4}$").matches(it) }) return ""
        val year = parts[0]
        val month = parts[1].toInt()
        val day = parts[2].toInt()
        if (year.length < 3 || month !in 1..12 || day !in 1..31) return ""
        return year.padStart(4, '0') + "/" + month.toString().padStart(2, '0') + "/" + day.toString().padStart(2, '0')
    }

    /**
     * `Iq`: سال با شناسهٔ ذخیره‌شده در `hesabno:active_fiscal_year_id` (مقایسهٔ `===` با رشته، پس فقط شناسهٔ رشته‌ای) و باز؛
     * وگرنه اولین سال باز با `status == "active"`؛ وگرنه اولین سال. فهرست خالی: سال پیش‌فرض `H4` (سال جاری، باز).
     */
    fun activeFiscalYear(years: List<FiscalYear>, activeIdRaw: String?): FiscalYear? {
        if (activeIdRaw != null && activeIdRaw.isNotEmpty()) {
            years.firstOrNull { it.id != null && !it.id.isNumber && it.id.text == activeIdRaw && it.isClosed != true }?.let { return it }
        }
        return years.firstOrNull { it.isClosed != true && it.status == "active" } ?: years.firstOrNull()
    }

    /** `__hesabnoActiveFiscalEndDate`: کلید پایان سال فعال، یا "" برای سال بسته/ناموجود. */
    fun activeFiscalEnd(years: List<FiscalYear>, activeIdRaw: String?, today: JalaliDate): String {
        if (years.isEmpty()) {
            // `H4`: «سال مالی {سال جاری}» تا آخرین روز اسفند همان سال.
            return fiscalDateKey("${today.year}/12/${JalaliCalendar.daysInMonth(today.year, 12)}")
        }
        val year = activeFiscalYear(years, activeIdRaw) ?: return ""
        if (year.isClosed == true || year.status == "closed") return ""
        return fiscalDateKey(year.endDate)
    }

    /** `__hesabnoTransactionDateLimit`: پایان سال فعال اگر پیش از امروز است، وگرنه امروز (هر دو کلید رشته‌ای). */
    fun limitKey(todayKey: String, endKey: String): String =
        if (endKey.isNotEmpty() && todayKey.isNotEmpty() && endKey < todayKey) endKey else todayKey

    /**
     * آخرین روز واقعی تقویم که کلیدش از [key] بزرگ‌تر نیست (کلید مثل «1404/12/31» در سال غیرکبیسه روز واقعی ندارد ولی
     * مقایسهٔ رشته‌ای JS همهٔ روزهای اسفند را مجاز می‌داند).
     */
    fun lastDayNotAfter(key: String): JalaliDate? {
        JalaliCalendar.parse(key)?.let { return it }
        val parts = key.split('/')
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return runCatching { JalaliDate(year, month, minOf(day, JalaliCalendar.daysInMonth(year, month))) }.getOrNull()
    }
}
