package com.maymoney.app.domain.usecase.fiscal

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.FiscalNewPeriodPlan
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.home.TodayTransactionRules

/**
 * «تعریف دوره مالی جدید» ⇒ «ثبت دوره مالی» (`L` در کامپوننت `Lq` در `067-inline.js`؛ فاز C، C-9). دقیقاً مثل WebView:
 * - عنوان پس از `trim()` خالی ⇒ هیچ نوشتن و پیام [EMPTY_TITLE] (حلقهٔ صورتی کادر عنوان را ViewModel نشان می‌دهد)؛
 * - فهرست پایه `u = vS()`: دوره‌های ذخیره‌شده بی سال نمونهٔ 059 (که WebView هنگام بارگذاری حذف می‌کند)، یا اگر خالی‌اند سال پیش‌فرض
 *   `H4` ([FiscalYearPageRules.displayPeriods])؛
 * - دورهٔ تازه `{id: "fy-" + Date.now(), title: trim, startDate: trim || Rt(), endDate: trim || "1406/12/<آخر اسفند>", isClosed: false,
 *   status: "active", closingNotes: trim || undefined}` در ابتدای آرایه و بقیه `{...We, status: "closed"}` (`isClosed` دست نمی‌خورد)؛
 * - سال فعال = شناسهٔ تازه (`B2`)؛ پیام «دوره مالی جدید «…» ایجاد شد ✓».
 * آزمون تفاضلی با کد واقعی `Lq`: `FiscalYearsWriteRulesTest` (`tools/js/native-fiscal-write-fixtures.cjs`).
 */
object FiscalPeriodWriteRules {
    const val EMPTY_TITLE = "لطفاً عنوان دوره مالی را وارد کنید"
    private const val FALLBACK_END_YEAR = 1406

    /** پیام موفقیت `دوره مالی جدید «${title}» ایجاد شد ✓`. */
    fun createdToast(title: String): String = "دوره مالی جدید «$title» ایجاد شد ✓"

    /** `!F.trim()`. */
    fun isBlankTitle(title: String): Boolean = TodayTransactionRules.jsTrim(title).isEmpty()

    /**
     * طرح نوشتن «ثبت دوره مالی»؛ null وقتی عنوان خالی است ([EMPTY_TITLE]). [stored] سطرهای `fiscal_years` به ترتیب اصلی، [today]
     * امروز تهران `yyyy/MM/dd` (`Rt`)، [nowMillis] زمان (`Date.now()`).
     */
    fun plan(stored: List<FiscalPeriodRecord>, title: String, startDate: String, endDate: String, notes: String, today: String, nowMillis: Long): FiscalNewPeriodPlan? {
        if (isBlankTitle(title)) return null
        val id = "fy-$nowMillis"
        val trimmedTitle = TodayTransactionRules.jsTrim(title)
        val fresh = FiscalYear(
            position = 0,
            id = LegacyId(id, false),
            title = trimmedTitle,
            startDate = TodayTransactionRules.jsTrim(startDate).ifEmpty { today },
            endDate = TodayTransactionRules.jsTrim(endDate).ifEmpty {
                "$FALLBACK_END_YEAR/12/" + JalaliCalendar.daysInMonth(FALLBACK_END_YEAR, 12).toString().padStart(2, '0')
            },
            isClosed = false,
            status = "active",
            previousFiscalYearId = null,
            closedBy = null,
            closingDocNumber = null,
            summaryJson = null,
            archivedTransactionsJson = null,
            extraJson = null,
        )
        val base = FiscalYearPageRules.displayPeriods(stored, today).map { it.year }
        val others = base.mapIndexed { i, y -> y.copy(position = i + 1, status = "closed") }
        return FiscalNewPeriodPlan(
            periods = listOf(fresh) + others,
            closingNotes = TodayTransactionRules.jsTrim(notes).ifEmpty { null },
            activeId = id,
            toast = createdToast(trimmedTitle),
        )
    }
}
