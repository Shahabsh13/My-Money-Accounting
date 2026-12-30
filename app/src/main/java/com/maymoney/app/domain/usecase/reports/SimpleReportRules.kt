package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.ReportCategory
import com.maymoney.app.domain.model.ReportContribution
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportDayAmount
import com.maymoney.app.domain.model.ReportDonutSlice
import com.maymoney.app.domain.model.ReportPeriod
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.ReportTotals
import com.maymoney.app.domain.model.SimpleReport
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.usecase.ledger.TransactionSplit
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * محاسبهٔ گزارش سادهٔ «گزارش‌ها» (`rq` در `067-inline.js`)، خط‌به‌خط و بدون تغییر قاعده:
 * - جمع هر بازه (`Ee`): اسنادی که `St(date || "").replace(/-/g, "/")` آن‌ها (مقایسهٔ **رشته‌ای**) در بازه است، با
 *   `Cs(t, accounts)` هسته. WebView `Cs` را **بدون** فهرست کل اسناد صدا می‌زند، پس رسید برگشت وجه بی‌`refundCategoryGroup`
 *   همیشه هزینه را کم می‌کند. تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۲): Native مثل خانه دستهٔ سند اصلی را پیدا می‌کند —
 *   [GetSimpleReportUseCase] نگاشت «شمارهٔ سند اصلی ← دسته» را می‌دهد ([refundSourceCategory])؛ پیش‌فرض `{ null }` همان
 *   رفتار WebView است و فقط آزمون مرجع از آن استفاده می‌کند.
 * - ستون‌های نمودار (`De`)، میانگین (`Math.round`)، تفکیک (`ze`: سند مرکب با ردیف‌های هم‌گروه، کارمزد، باقی‌مانده به
 *   دسته یا «سایر …»؛ مرتب‌سازی پایدار بر قدرمطلق نزولی؛ مخرج درصد `total || ie || 1`).
 * - هندسهٔ نمودارها (ارتفاع ستون‌ها، پهنای نوار سهم و ردیف‌ها، برش‌های دایره‌ای) همان فرمول‌های style در `rq`.
 */
object SimpleReportRules {
    /** `Cs(t, s)`؛ [refundSourceCategory] دستهٔ سند اصلی رسید برگشت وجه (پیش‌فرض `{ null }` = فراخوانی `rq` WebView). */
    fun split(t: LedgerDocument, splitter: TransactionSplitter, refundSourceCategory: (String) -> String? = { null }): TransactionSplit =
        splitter.split(t, false, refundSourceCategory)

    /** آیا کلید نرمال تاریخ سند در بازه است (`me >= L && me <= se`). */
    fun inRange(t: LedgerDocument, range: ReportDateRange): Boolean {
        val key = ReportCalendar.dateKey(t.date)
        return key >= range.start && key <= range.end
    }

    /** `Ee(start, end)`. */
    fun totals(
        docs: List<LedgerDocument>,
        range: ReportDateRange?,
        splitter: TransactionSplitter,
        refundSourceCategory: (String) -> String? = { null },
    ): ReportTotals {
        if (range == null) return ReportTotals(0, 0, 0)
        var income = 0L
        var expense = 0L
        var count = 0
        for (t in docs) {
            if (!inRange(t, range)) continue
            count++
            val s = split(t, splitter, refundSourceCategory)
            income += s.income
            expense += s.expense
        }
        return ReportTotals(income, expense, count)
    }

    /** گزارش کامل؛ [docs] باید همهٔ اسناد بازه‌های جاری/قبل/بعد را به ترتیب اصلی داشته باشد (بیشتر هم بی‌اثر است). */
    fun report(
        settings: SimpleReportSettings,
        period: ReportPeriod,
        docs: List<LedgerDocument>,
        accounts: List<Account>,
        today: String,
        refundSourceCategory: (String) -> String? = { null },
    ): SimpleReport {
        val splitter = TransactionSplitter(accounts)
        val currentDocs = docs.filter { inRange(it, period.range) }
        val current = totals(currentDocs, period.range, splitter, refundSourceCategory)
        val previous = totals(docs, period.previous, splitter, refundSourceCategory)
        val next = totals(docs, period.next, splitter, refundSourceCategory)
        val expenseSide = settings.side == ReportSide.EXPENSE
        val value = if (expenseSide) current.expense else current.income
        val previousValue = if (expenseSide) previous.expense else previous.income
        val nextValue = if (expenseSide) next.expense else next.income
        val all = current.income + current.expense
        val incomeShare = if (all > 0) current.income.toDouble() / all * 100 else 50.0
        val expenseShare = if (all > 0) current.expense.toDouble() / all * 100 else 50.0
        val days = days(settings, period, currentDocs, splitter, today, refundSourceCategory)
        val maxDay = maxOf(days.maxOfOrNull { it.amount } ?: Long.MIN_VALUE, 1L)
        val divisor = if (settings.periodType == ReportPeriodType.YEARLY) 12 else days.size.coerceAtLeast(1)
        val average = jsRound(value.toDouble() / divisor)
        val breakdown = categories(currentDocs, accounts, splitter, expenseSide, value, refundSourceCategory)
        return SimpleReport(
            settings = settings, period = period, current = current, previous = previous, next = next,
            value = value, previousValue = previousValue, nextValue = nextValue, difference = value - previousValue,
            expenseShare = expenseShare, incomeShare = incomeShare, days = days, maxDayAmount = maxDay, average = average,
            categories = breakdown,
            sharesVisible = sharesVisible(breakdown, value),
        )
    }

    /** `Math.round` جاوااسکریپت (نیم به سمت +∞). */
    fun jsRound(x: Double): Long = kotlin.math.floor(x + 0.5).toLong()

    private fun pad2(value: Int) = value.toString().padStart(2, '0')

    private fun sideAmount(s: TransactionSplit, expenseSide: Boolean) = if (expenseSide) s.expense else s.income

    /** ستون‌های `De.daysList`. */
    fun days(
        settings: SimpleReportSettings,
        period: ReportPeriod,
        currentDocs: List<LedgerDocument>,
        splitter: TransactionSplitter,
        today: String,
        refundSourceCategory: (String) -> String? = { null },
    ): List<ReportDayAmount> {
        val expenseSide = settings.side == ReportSide.EXPENSE
        val byDay = LinkedHashMap<String, Long>()
        for (t in currentDocs) {
            val amount = sideAmount(split(t, splitter, refundSourceCategory), expenseSide)
            if (amount > 0) {
                val key = ReportCalendar.dateKey(t.date)
                byDay[key] = (byDay[key] ?: 0L) + amount
            }
        }
        val out = ArrayList<ReportDayAmount>()
        when (settings.periodType) {
            ReportPeriodType.YEARLY -> {
                val byMonth = HashMap<Int, Long>()
                for (t in currentDocs) {
                    val month = ReportCalendar.parseInt(ReportCalendar.dateKey(t.date).split('/').getOrNull(1)) ?: continue
                    if (month in 1..12) byMonth[month] = (byMonth[month] ?: 0L) + sideAmount(split(t, splitter, refundSourceCategory), expenseSide)
                }
                for (m in 1..12) out += ReportDayAmount("${settings.year}/${pad2(m)}", m, ReportCalendar.monthName(m), byMonth[m] ?: 0L)
            }
            ReportPeriodType.MONTHLY -> {
                val y = settings.year
                val m = settings.month
                for (d in 1..ReportCalendar.daysInMonth(y, m)) {
                    val key = "$y/${pad2(m)}/${pad2(d)}"
                    out += ReportDayAmount(key, d, "${ReportCalendar.fa(d)} ${ReportCalendar.monthName(m)}", byDay[key] ?: 0L)
                }
            }
            ReportPeriodType.WEEKLY -> for (i in 0 until 7) {
                val key = ReportCalendar.shift(period.range.start, i, today)
                val p = key.split('/')
                val day = ReportCalendar.parseInt(p.getOrNull(2))
                val month = ReportCalendar.parseInt(p.getOrNull(1))
                out += ReportDayAmount(key, day ?: 0, "${ReportCalendar.fa(day?.toString() ?: "NaN")} ${ReportCalendar.monthName(month)}", byDay[key] ?: 0L)
            }
            else -> for (key in byDay.keys.sorted()) {
                val day = ReportCalendar.parseInt(key.split('/').getOrNull(2))?.takeIf { it != 0 } ?: 1
                out += ReportDayAmount(key, day, ReportCalendar.fa(key), byDay[key] ?: 0L)
            }
        }
        return out
    }


    private class Group(var total: Long)

    private fun jsOr(vararg values: String?): String? = values.firstOrNull { !it.isNullOrEmpty() }

    private fun fallback(expenseSide: Boolean) = if (expenseSide) "سایر هزینه‌ها" else "سایر درآمدها"

    /** کلید ردیف `ze`: trim و «سایر …» برای نام خالی. */
    fun rowKey(name: String?, expenseSide: Boolean): String =
        (name ?: "").trim { it.isWhitespace() || it == '\u00A0' || it == '\uFEFF' }.ifEmpty { fallback(expenseSide) }

    /**
     * سهم‌های [t] از ردیف‌های تفکیک یک طرف (همان فراخوانی‌های `add` در `ze`، با کلید نرمال؛ سهم صفر حذف می‌شود). این تنها
     * قاعدهٔ عضویت ردیف است: هم [categories] و هم «ریز سرفصل» ([ReportDrillDownRules]) از آن می‌خوانند (اصلاح B12).
     * سند ساده با مبلغ غیرعددی (تصمیم ۴) سهم صفری با `invalidAmount` در ردیفی می‌گیرد که مبلغش به آن می‌رفت.
     */
    fun contributions(
        t: LedgerDocument,
        splitter: TransactionSplitter,
        expenseSide: Boolean,
        refundSourceCategory: (String) -> String? = { null },
    ): List<ReportContribution> {
        val out = ArrayList<ReportContribution>()
        fun add(name: String?, amount: Long) {
            if (amount != 0L) out += ReportContribution(rowKey(name, expenseSide), amount)
        }
        val side = if (expenseSide) "expense" else "income"
        val totals = splitter.split(t, t.amount == null, refundSourceCategory)
        val sign = if (t.isReversal) -1L else 1L
        if (t.isCompound) {
            val legs = if (expenseSide) (if (t.isReversal) t.sources else t.destinations) else (if (t.isReversal) t.destinations else t.sources)
            var categorized = 0L
            for (leg in legs) {
                val account = leg.account
                val amount = leg.amount
                if (account.isNullOrEmpty() || amount == null || amount == 0L) continue
                val group = splitter.groupOf(account, leg.accountId)
                if (group != side && group != "") continue
                val signed = amount * sign
                add(account, signed)
                categorized += signed
            }
            val category = t.category?.takeIf { it.isNotEmpty() && it != "پرداخت مرکب" && it != "سند مرکب" }
            if (expenseSide) {
                if (totals.fee != 0L) add(jsOr(t.feeAccount) ?: "کارمزد بانکی", totals.fee)
                val remainder = totals.expense - totals.fee - categorized
                if (remainder != 0L) add(category ?: "سایر هزینه‌ها", remainder)
            } else {
                val remainder = totals.income - categorized
                if (remainder != 0L) add(category ?: "سایر درآمدها", remainder)
            }
            return out
        }
        val principalName = if (expenseSide) jsOr(t.category, t.destinationAccount) else jsOr(t.category, t.account)
        if (expenseSide) {
            if (totals.fee != 0L) add(jsOr(t.feeAccount) ?: "کارمزد بانکی", totals.fee)
            val principal = totals.expense - totals.fee
            if (principal != 0L) add(principalName ?: "سایر هزینه‌ها", principal)
        } else if (totals.income != 0L) {
            add(principalName ?: "سایر درآمدها", totals.income)
        }
        if (totals.invalid) {
            // همان سند با مبلغ ۱: آیا مبلغ اصلی به همین طرف می‌رفت؟
            val probe = splitter.split(t.copy(amount = 1L), false, refundSourceCategory)
            val onSide = if (expenseSide) probe.expense - probe.fee != 0L else probe.income != 0L
            if (onSide) out += ReportContribution(rowKey(principalName, expenseSide), 0L, invalidAmount = true)
        }
        return out
    }

    /** ردیف‌های `ze`. */
    fun categories(
        currentDocs: List<LedgerDocument>,
        accounts: List<Account>,
        splitter: TransactionSplitter,
        expenseSide: Boolean,
        value: Long,
        refundSourceCategory: (String) -> String? = { null },
    ): List<ReportCategory> {
        val groups = LinkedHashMap<String, Group>()
        for (t in currentDocs) {
            for (c in contributions(t, splitter, expenseSide, refundSourceCategory)) {
                if (c.amount != 0L) groups.getOrPut(c.name) { Group(0L) }.total += c.amount
            }
        }
        val entries = groups.entries.filter { it.value.total != 0L }
        val total = entries.sumOf { it.value.total }
        val denominator = (if (total != 0L) total else if (value != 0L) value else 1L).toDouble()
        return entries.map { (name, g) ->
            ReportCategory(
                name = name,
                total = g.total,
                percentage = g.total.toDouble() / denominator * 100,
                meta = ReportCategoryMetaRules.meta(name, expenseSide),
                matchedAccount = accounts.firstOrNull { a -> a.name != null && a.name.trim { it.isWhitespace() || it == '\u00A0' || it == '\uFEFF' } == name },
            )
        }.sortedByDescending { kotlin.math.abs(it.total) }
    }

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۷): درصدها و نمودار دایره‌ای فقط وقتی مخرج درصد `ze` (جمع ردیف‌ها، وگرنه مقدار
     * زبانه) مثبت است؛ با جمع ≤ ۰ (مثلاً فقط «اصلاح حقوق» منفی) پنهان می‌شوند، مثل خانه که نمودار را فقط با جمع مثبت می‌کشد.
     */
    fun sharesVisible(categories: List<ReportCategory>, value: Long): Boolean {
        if (categories.isEmpty()) return false
        val total = categories.sumOf { it.total }
        return (if (total != 0L) total else value) > 0L
    }

    /** `Vx`: درصد ردیف («%۰.۰»، «< %۰.۱» یا `toFixed(1)` با ارقام فارسی). */
    fun percentText(value: Double): String = when {
        value <= 0 -> "%۰.۰"
        value < 0.1 -> "< %۰.۱"
        else -> "%" + ReportCalendar.fa(BigDecimal(value).setScale(1, RoundingMode.HALF_UP).toPlainString())
    }

    /** مقیاس نمودار مقایسه (`_e = max(ie, J, R, 1)`). */
    fun compareScale(r: SimpleReport): Long = maxOf(r.value, r.previousValue, r.nextValue, 1L)

    /** ارتفاع ستون‌های «مقایسه» به درصد: (قبل، جاری، بعد). */
    fun compareHeights(r: SimpleReport): Triple<Double, Double, Double> {
        val scale = compareScale(r).toDouble()
        return Triple(
            maxOf(r.previousValue / scale * 82, 8.0),
            maxOf(r.value / scale * 82, 12.0),
            maxOf(r.nextValue / scale * 82, 8.0),
        )
    }

    /** ارتفاع ستون روزانه به درصد؛ صفر یعنی نقطه (`amount > 0 ? max(amount/max*68, 7) : 0`). */
    fun dayHeight(amount: Long, maxDay: Long): Double = if (amount > 0) maxOf(amount.toDouble() / maxDay * 68, 7.0) else 0.0

    /** پهنای نوار ردیف تفکیک به درصد (`max(percentage, 2)`). */
    fun rowWidth(percentage: Double): Double = maxOf(percentage, 2.0)

    /** برش‌های نمودار دایره‌ای (`svg` تفکیک). */
    fun donut(categories: List<ReportCategory>): List<ReportDonutSlice> {
        if (categories.size == 1) {
            val c = categories[0]
            return listOf(ReportDonutSlice(c.name, 0.0, 360.0, c.meta.color, fullCircle = true))
        }
        val sum = categories.sumOf { it.percentage }.let { if (it == 0.0 || it.isNaN()) 100.0 else it }
        var angle = 0.0
        return categories.map { c ->
            val sweep = c.percentage / sum * 360
            val start = angle
            angle += sweep
            ReportDonutSlice(c.name, start, sweep, c.meta.color, fullCircle = false)
        }
    }
}
