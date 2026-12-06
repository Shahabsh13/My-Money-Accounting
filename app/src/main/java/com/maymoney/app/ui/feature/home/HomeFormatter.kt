package com.maymoney.app.ui.feature.home

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.UserProfile
import kotlin.math.floor

/**
 * قالب‌بندی متن‌های خانه، دقیقاً هم‌رفتار با کامپوننت داشبورد WebView (`M9`) و اسکریپت‌های 090/154.
 * کاملاً خالص است تا با آزمون JVM قفل شود.
 */
object HomeFormatter {
    private val weekdays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه")
    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

    /** متن پنهان مبالغ کوچک (درآمد/هزینه) و موجودی. */
    const val HIDDEN_SHORT = "••••••"
    const val HIDDEN_BALANCE = "••••••••"

    /** `firstName?.trim() || (fullName ? fullName.trim().split(" ")[0] : "کاربر")` */
    fun greetingName(profile: UserProfile?): String {
        val first = profile?.firstName?.trim().orEmpty()
        if (first.isNotEmpty()) return first
        val full = profile?.fullName
        return if (!full.isNullOrEmpty()) full.trim().split(" ")[0] else "کاربر"
    }

    /** `[weekday, " ", te(day), " ", monthName || "شهریور", " ", te(year)]` */
    fun dateLabel(today: JalaliDate): String {
        val weekday = weekdays[JalaliCalendar.toGregorian(today).weekdayIndexSaturdayFirst()]
        val month = months.getOrNull(today.month - 1) ?: "شهریور"
        return "$weekday ${Numbers.toPersianDigits(today.day.toString())} $month ${Numbers.toPersianDigits(today.year.toString())}"
    }

    /** `me`: در حالت تومان مقدار ×۱۰ و گرد می‌شود (Math.round). */
    fun displayValue(value: Long, settings: HomeSettings): Double = if (settings.isToman) value * 10.0 else value.toDouble()

    /** `F0` با جداکنندهٔ تنظیم‌شده. */
    fun amount(value: Double, settings: HomeSettings): String {
        val rounded = jsRound(value)
        return Numbers.formatAmount(rounded, settings.numberFormatRaw)
    }

    /** برچسب واحد بعد از اسکریپت 154 (متن «ریال» ثابت کامپوننت با واحد تنظیم‌شده جایگزین می‌شود). */
    fun currencyLabel(settings: HomeSettings): String = if (settings.isToman) "تومان" else "ریال"

    /** «(بانک و صندوق)» یا «(فقط بانک‌ها)». */
    fun balanceKind(settings: HomeSettings): String = if (settings.includeCash) "(بانک و صندوق)" else "(فقط بانک‌ها)"

    /**
     * اندازهٔ قلم مبلغ موجودی به px/dp برحسب طول متن (کلاس‌های text-* و clamp کامپوننت)، با rem = 15px برنامه.
     * [viewportWidthDp] همان 100vw است.
     */
    fun balanceFontSize(text: String, viewportWidthDp: Float): Float {
        val length = text.length
        val vw = viewportWidthDp / 100f
        fun clamp(minRem: Float, vwFactor: Float, maxRem: Float) = (vwFactor * vw).coerceIn(minRem * REM, maxRem * REM)
        return when {
            length > 18 -> clamp(0.58f, 2f, 0.72f)
            length > 15 -> clamp(0.62f, 2.3f, 0.78f)
            length > 12 -> clamp(0.68f, 2.7f, 0.82f)
            length > 9 -> clamp(0.8f, 3.3f, 0.98f)
            else -> 1.25f * REM
        }
    }

    /** ساخت وضعیت نمایشی hero از اعداد و تنظیمات. */
    fun hero(summary: HomeSummary, settings: HomeSettings, hidden: Boolean): HomeHeroUi {
        val today = settings.isTodayPeriod
        val income = if (today) summary.todayIncome else summary.monthIncome
        val expense = if (today) summary.todayExpense else summary.monthExpense
        val balance = if (settings.includeCash) summary.bankBalance + summary.cashBalance else summary.bankBalance
        return HomeHeroUi(
            incomeLabel = if (today) "درآمد امروز" else "درآمد این ماه",
            expenseLabel = if (today) "هزینه امروز" else "هزینه این ماه",
            incomeText = if (hidden) HIDDEN_SHORT else amount(displayValue(income, settings), settings),
            expenseText = if (hidden) HIDDEN_SHORT else amount(displayValue(expense, settings), settings),
            balanceText = if (hidden) HIDDEN_BALANCE else amount(displayValue(balance, settings), settings),
            balanceKind = balanceKind(settings),
            currencyLabel = currencyLabel(settings),
        )
    }

    /** Math.round جاوااسکریپت (نیم به سمت +∞). */
    private fun jsRound(value: Double): Double = if (value.isNaN()) value else floor(value + 0.5)

    private const val REM = 15f
}
