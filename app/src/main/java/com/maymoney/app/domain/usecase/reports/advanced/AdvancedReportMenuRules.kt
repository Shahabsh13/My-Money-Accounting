package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.AdvancedReportEntry

/**
 * منوی حالت «پیشرفته» (`B` در `aq`): شش گزارش به همین ترتیب. کادر «جستجو»ی منو در WebView با سبک 070
 * (`main:has(.hesabno-report-mode-tabs > button:nth-child(2).bg-amber-400) .relative:has(input[placeholder*="جستجو"])
 * { display: none }`) همیشه پنهان است، پس Native آن را نمی‌کشد ([SEARCH_VISIBLE])؛ [webViewSearch] فقط رفتار پالایهٔ پنهان را
 * مستند می‌کند. ردیف «اعضای خانواده و پروژه‌ها» در WebView لایهٔ 109 را باز می‌کند (تصمیم ۳ بند ۹).
 */
object AdvancedReportMenuRules {
    const val SEARCH_VISIBLE = false
    const val NOT_FOUND_TEXT = "گزارشی با این عنوان یافت نشد."

    val entries: List<AdvancedReportEntry> = listOf(
        AdvancedReportEntry("summary", "خلاصه گزارش مالی", "سود و زیان و نقدینگی", "داشبورد جامع"),
        AdvancedReportEntry("pnl", "گزارش هزینه و درآمد", "تفکیک سرفصل‌ها", "سود و زیان"),
        AdvancedReportEntry("balances", "گزارش مانده و دارایی‌ها", "بانک‌ها، صندوق‌ها و مطالبات", "تراز لحظه‌ای"),
        AdvancedReportEntry("statement", "گزارش صورتحساب و گردش", "ریز گردش و دفتر حساب", "دفتر معین"),
        AdvancedReportEntry("family", "اعضای خانواده و پروژه‌ها", "مراکز هزینه و خانواده", "مراکز هزینه"),
        AdvancedReportEntry("trialBalance", "ترازنامه آزمایشی استاندارد", "تراز ۴ ستونی", "۴ ستونی"),
    )

    /** پالایهٔ پنهان WebView: `title.includes(q) || subtitle.includes(q)` (بی‌trim و حساس به حروف). */
    fun webViewSearch(query: String): List<AdvancedReportEntry> = entries.filter { it.title.contains(query) || it.subtitle.contains(query) }
}
