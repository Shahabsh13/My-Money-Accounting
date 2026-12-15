package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.AdvancedPeriodKind
import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * گزینه‌های تاریخ گزارش‌های پیشرفته، مشترک میان برش‌های 9-3…9-6:
 * - [ledgerFilter]: مجموعهٔ «تمام / امروز / این هفته / این ماه / امسال / دستی» گزارش‌های «مانده و دارایی‌ها» (`tU`)،
 *   «ترازنامه آزمایشی» (`tq`) و `sU` (همان کد در هر سه)؛
 * - [statementFilter]: «صورتحساب و گردش» (`mS`: امروز / ماه جاری تا امروز / ۳ ماهه از اول فصل / سال جاری / همه / دستی).
 *
 * اصلاح‌ها: **B7** «این هفته» = شنبهٔ همین هفته تا امروز، از مرز ماه و سال می‌گذرد (تصمیم ۵ بند ۹، مثل «هفتگی» گزارش ساده)؛
 * WebView `max(1, روز − ۶)` تا امروز را درون همان ماه می‌گیرد ([webViewWeek]). **B6** برچسب گزینهٔ سال ترازنامه از سال امروز
 * تهران است ([trialYearChipLabel])؛ WebView «سال ۱۴۰۵» ثابت دارد. گزینهٔ «week» صورتحساب در WebView دکمه ندارد (فقط امروز)؛
 * Native همان قاعدهٔ B7 را می‌دهد.
 */
object AdvancedPeriodRules {
    private fun pad2(value: Int) = value.toString().padStart(2, '0')

    private fun parts(today: String) = ReportCalendar.latin(today).replace('-', '/').split('/')

    /** شنبهٔ هفتهٔ [date] (هفتهٔ ایرانی، `K0`). */
    fun weekStart(date: String): String {
        val p = parts(date)
        val y = ReportCalendar.parseInt(p.getOrNull(0)) ?: 1405
        val m = ReportCalendar.parseInt(p.getOrNull(1)) ?: 1
        val d = ReportCalendar.parseInt(p.getOrNull(2)) ?: 1
        return ReportCalendar.shift(date, -ReportCalendar.weekdayIndex(y, m, d), date)
    }

    /** «این هفته»: شنبه تا امروز (B7، تصمیم ۵). */
    fun thisWeek(today: String): ReportDateRange = ReportDateRange(weekStart(today), ReportCalendar.latin(today).replace('-', '/'))

    /** «هفته قبل»: شنبه تا جمعهٔ هفتهٔ پیش. */
    fun lastWeek(today: String): ReportDateRange {
        val start = ReportCalendar.shift(weekStart(today), -7, today)
        return ReportDateRange(start, ReportCalendar.shift(start, 6, today))
    }

    /** «این هفته» WebView در `tU/tq/sU`: `y/m/max(1, d − 6)` تا امروز (فقط مستند، B7). */
    fun webViewWeek(today: String): ReportDateRange {
        val p = parts(today)
        val d = ReportCalendar.parseInt(p.getOrNull(2) ?: "10") ?: 10
        return ReportDateRange("${p.getOrElse(0) { "1405" }}/${p.getOrElse(1) { "06" }}/${pad2(maxOf(1, d - 6))}", parts(today).joinToString("/"))
    }

    private fun custom(start: String, end: String): AdvancedPeriodRange {
        val a = ReportCalendar.latin(start).replace('-', '/')
        val b = ReportCalendar.latin(end).replace('-', '/')
        return AdvancedPeriodRange(a, b, "${ReportCalendar.fa(a)} تا ${ReportCalendar.fa(b)}")
    }

    /**
     * گزینهٔ [kind] (مقدار خام؛ ناشناخته = همه) برای امروز [today] در `tU`/`tq`/`sU`. [allLabel] «تمام تراکنش‌ها» (`tU`، `sU`)
     * یا «تمام اسناد مالی» (`tq`).
     */
    fun ledgerFilter(kind: String?, today: String, customStart: String, customEnd: String, allLabel: String): AdvancedPeriodRange {
        val f = parts(today).joinToString("/")
        val p = f.split('/')
        val y = p.getOrNull(0)?.ifEmpty { null } ?: "1405"
        val m = p.getOrNull(1)?.ifEmpty { null } ?: "06"
        return when (AdvancedPeriodKind.fromRaw(kind)) {
            AdvancedPeriodKind.TODAY -> AdvancedPeriodRange(f, f, "امروز (${ReportCalendar.fa(f)})")
            AdvancedPeriodKind.WEEK -> thisWeek(today).let { AdvancedPeriodRange(it.start, it.end, "این هفته") }
            AdvancedPeriodKind.MONTH -> AdvancedPeriodRange("$y/$m/01", "$y/$m/31", "ماه جاری (${ReportCalendar.monthName(ReportCalendar.parseInt(m))})")
            AdvancedPeriodKind.YEAR -> yearRange(y)
            AdvancedPeriodKind.CUSTOM -> custom(customStart, customEnd)
            else -> AdvancedPeriodRange("", "", allLabel)
        }
    }

    private fun yearRange(y: String): AdvancedPeriodRange {
        val year = ReportCalendar.parseInt(y) ?: 1405
        return AdvancedPeriodRange("$y/01/01", "$y/12/${pad2(ReportCalendar.daysInMonth(year, 12))}", "سال ${ReportCalendar.fa(y)}")
    }

    /** گزینهٔ [kind] «صورتحساب و گردش» (`mS`). */
    fun statementFilter(kind: String?, today: String, customStart: String, customEnd: String): AdvancedPeriodRange {
        val o = parts(today).joinToString("/")
        val p = o.split('/')
        val y = p.getOrElse(0) { "undefined" }
        val m = p.getOrElse(1) { "undefined" }
        return when (AdvancedPeriodKind.fromRaw(kind)) {
            AdvancedPeriodKind.TODAY -> AdvancedPeriodRange(o, o, "امروز (${ReportCalendar.fa(o)})")
            AdvancedPeriodKind.WEEK -> thisWeek(today).let { AdvancedPeriodRange(it.start, it.end, "هفته جاری") }
            AdvancedPeriodKind.MONTH -> AdvancedPeriodRange("$y/$m/01", o, "ماه جاری (${ReportCalendar.monthName(ReportCalendar.parseInt(m))})")
            AdvancedPeriodKind.QUARTER -> {
                val month = ReportCalendar.parseInt(m) ?: 1
                AdvancedPeriodRange("$y/${pad2((month - 1) / 3 * 3 + 1)}/01", o, "۳ ماه اخیر")
            }
            AdvancedPeriodKind.YEAR -> yearRange(y)
            AdvancedPeriodKind.CUSTOM -> custom(customStart, customEnd)
            else -> AdvancedPeriodRange("", "", "همه زمان‌ها")
        }
    }

    /** برچسب گزینهٔ سال در ترازنامه (B6): سال امروز تهران. */
    fun trialYearChipLabel(today: String): String = "سال ${ReportCalendar.fa(parts(today).getOrElse(0) { "1405" })}"

    /** آیا کلید تاریخ سند [dateKey] (نرمال `St(date).replace(/-/g,"/")`) در [range] است. */
    fun contains(range: AdvancedPeriodRange, dateKey: String): Boolean =
        !(range.start.isNotEmpty() && dateKey < range.start || range.end.isNotEmpty() && dateKey > range.end)
}
