package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportDayAmount
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.ReportDrillDown
import com.maymoney.app.domain.model.ReportDrillDownRow
import com.maymoney.app.domain.model.ReportPeriod
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter

/**
 * صفحهٔ «ریز سرفصل» (`sq` در `067-inline.js`) که با لمس یک ردیف «پولم کجا خرج شده؟/از کجا اومده؟» باز می‌شود.
 *
 * - دوره: وضعیت خود صفحه، با همان قواعد [ReportPeriodRules] (کد دوره در `sq` و `rq` یکی است). WebView دورهٔ اول را از
 *   کلیدهای `hesabno:simpleReports_*` می‌خواند که `rq` همان لحظه نوشته است؛ Native که هرگز نمی‌نویسد (B1) وضعیت جاری گزارش
 *   ساده را می‌دهد ([initial]). نمودار همیشه با «مقایسه» باز می‌شود.
 * - **عضویت (اصلاح B12):** سهم هر سند همان سهمی است که ردیف گزارش ساده جمع زده ([SimpleReportRules.contributions])، پس جمع
 *   صفحه با مبلغ ردیف برابر است و فقط اسناد با سهم غیرصفر (یا مبلغ غیرعددی، با پرچم) فهرست می‌شوند. WebView (`F`/`H`) به‌جای
 *   آن `category === name` **یا** `destinationAccount`/`account === name` (بی‌حساسیت به حروف)، هر دو نام کارمزد، و برای سند
 *   مرکب کل اصل را به دسته می‌دهد و اسنادی را که فقط طرف دیگرشان غیرصفر است با «۰» فهرست می‌کند ([webViewAmount]،
 *   [webViewRows]).
 * - رسید برگشت وجه بی‌`refundCategoryGroup`: دستهٔ سند اصلی (تصمیم ۲، B11؛ WebView `Cs` را بی‌فهرست اسناد صدا می‌زند).
 * - چک لغوشده: [TransactionSplitter] (`LedgerStep.isCanceledCheck`، تصمیم ۱).
 * - مبلغ غیرعددی: ۰ در جمع و پرچم در ردیف (تصمیم ۴، B3).
 * - نمودار روزانه: جمع سهم‌ها به تفکیک روز (منفی هم)، میانگین `round(جمع ستون‌ها / تعداد ستون‌های مثبت)`.
 */
object ReportDrillDownRules {
    /** متن فهرست خالی. */
    const val EMPTY_TEXT = "هیچ تراکنشی برای این حساب در این دوره ثبت نشده است."

    /** وضعیت اول صفحه از وضعیت جاری گزارش ساده؛ نمودار «مقایسه». */
    fun initial(simple: SimpleReportSettings): SimpleReportSettings = simple.copy(chartMode = ReportChartMode.COMPARE)

    /** «هزینه|درآمد» + برچسب دورهٔ جاری. */
    fun caption(side: ReportSide, period: ReportPeriod): String =
        "${if (side == ReportSide.EXPENSE) "هزینه" else "درآمد"} ${period.label}"

    private fun inRange(t: LedgerDocument, range: ReportDateRange): Boolean {
        val key = ReportCalendar.dateKey(t.date)
        return key >= range.start && key <= range.end
    }

    /** اسناد [range] که سهمی از ردیف [name] دارند، مرتب با `Qr` نزولی (الگوریتم مرتب‌سازی V8). */
    fun rows(
        name: String,
        expenseSide: Boolean,
        docs: List<ReportDocument>,
        range: ReportDateRange?,
        splitter: TransactionSplitter,
        refundSourceCategory: (String) -> String? = { null },
    ): List<ReportDrillDownRow> {
        if (range == null) return emptyList()
        val out = ArrayList<ReportDrillDownRow>()
        for (d in docs) {
            if (!inRange(d.document, range)) continue
            val own = SimpleReportRules.contributions(d.document, splitter, expenseSide, refundSourceCategory).filter { it.name == name }
            if (own.isEmpty()) continue
            val amount = own.sumOf { it.amount }
            val invalid = own.any { it.invalidAmount }
            if (amount == 0L && !invalid) continue
            out += ReportDrillDownRow(d, amount, invalid)
        }
        return JsArraySort.sorted(out) { a, b -> TodayTransactionRules.compareKeysDesc(a.source.sortKey, b.source.sortKey) }
    }

    /** صفحهٔ کامل؛ [docs] باید اسناد دورهٔ جاری/قبل/بعد را به ترتیب اصلی داشته باشد. */
    fun drillDown(
        name: String,
        settings: SimpleReportSettings,
        period: ReportPeriod,
        docs: List<ReportDocument>,
        accounts: List<Account>,
        today: String,
        refundSourceCategory: (String) -> String? = { null },
    ): ReportDrillDown {
        val splitter = TransactionSplitter(accounts)
        val expenseSide = settings.side == ReportSide.EXPENSE
        val current = rows(name, expenseSide, docs, period.range, splitter, refundSourceCategory)
        val value = current.sumOf { it.amount }
        val previousValue = rows(name, expenseSide, docs, period.previous, splitter, refundSourceCategory).sumOf { it.amount }
        val nextValue = rows(name, expenseSide, docs, period.next, splitter, refundSourceCategory).sumOf { it.amount }
        val days = days(settings, period, current, today)
        val positive = days.count { it.amount > 0 }
        val average = if (positive > 0) SimpleReportRules.jsRound(days.sumOf { it.amount }.toDouble() / positive) else 0L
        return ReportDrillDown(
            name = name, settings = settings, period = period, caption = caption(settings.side, period),
            value = value, previousValue = previousValue, nextValue = nextValue, difference = value - previousValue,
            rows = current, days = days, maxDayAmount = maxOf(days.maxOfOrNull { it.amount } ?: Long.MIN_VALUE, 1L),
            averageDaily = average, invalidAmountCount = current.count { it.invalidAmount },
        )
    }

    private fun pad2(value: Int) = value.toString().padStart(2, '0')

    /** ستون‌های `ie.daysList` در `sq` (همهٔ سهم‌ها، حتی منفی). */
    fun days(settings: SimpleReportSettings, period: ReportPeriod, rows: List<ReportDrillDownRow>, today: String): List<ReportDayAmount> {
        val byDay = LinkedHashMap<String, Long>()
        for (r in rows) {
            val key = ReportCalendar.dateKey(r.source.document.date)
            byDay[key] = (byDay[key] ?: 0L) + r.amount
        }
        val out = ArrayList<ReportDayAmount>()
        when (settings.periodType) {
            ReportPeriodType.YEARLY -> {
                val byMonth = HashMap<Int, Long>()
                for (r in rows) {
                    val month = ReportCalendar.parseInt(ReportCalendar.dateKey(r.source.document.date).split('/').getOrNull(1)) ?: continue
                    if (month in 1..12) byMonth[month] = (byMonth[month] ?: 0L) + r.amount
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

    /** ارتفاع ستون‌های «مقایسه» به درصد: (قبل، جاری، بعد)، همان فرمول `sq`. */
    fun compareHeights(d: ReportDrillDown): Triple<Double, Double, Double> {
        val scale = maxOf(d.value, d.previousValue, d.nextValue, 1L).toDouble()
        return Triple(maxOf(d.previousValue / scale * 82, 8.0), maxOf(d.value / scale * 82, 12.0), maxOf(d.nextValue / scale * 82, 8.0))
    }

    // ── WebView (`F`/`H` در `sq`): فقط برای مستندسازی رفتار اصلی در آزمون‌ها؛ Native از آن استفاده نمی‌کند. ──

    private fun key(value: String?): String = JsText.trim(value ?: "").lowercase()

    /** `F(tx, side)` WebView: سهم سند از نام [name] با تطبیق گستردهٔ `sq` (B12) و `Cs` بی‌فهرست اسناد (B11). */
    fun webViewAmount(t: LedgerDocument, name: String, expenseSide: Boolean, splitter: TransactionSplitter): Long {
        val n = key(name)
        val totals = splitter.split(t, false) { null }
        var amount = 0L
        val feeName = key(t.feeAccount?.takeIf { it.isNotEmpty() } ?: "هزینه کارمزد و بهره")
        if (t.isCompound) {
            val legs = if (expenseSide) (if (t.isReversal) t.sources else t.destinations) else (if (t.isReversal) t.destinations else t.sources)
            val sign = if (t.isReversal) -1L else 1L
            for (leg in legs) if (!leg.account.isNullOrEmpty() && key(leg.account) == n) amount += (leg.amount ?: 0L) * sign
            if (n == feeName || n == "کارمزد بانکی") amount += totals.fee
            if (amount == 0L && key(t.category) == n) amount += if (expenseSide) totals.expense - totals.fee else totals.income
            return amount
        }
        if (expenseSide) {
            if (n == feeName || n == "کارمزد بانکی") return totals.fee
            if (key(t.category) == n || key(t.destinationAccount) == n) return if (t.type == "transfer") 0L else totals.expense - totals.fee
        } else if (key(t.category) == n || key(t.account) == n) {
            return totals.income
        }
        return amount
    }

    /** `H(start, end)` WebView: اسنادی که سهم هزینه **یا** درآمدشان غیرصفر است، با مبلغ طرف فعال (حتی ۰). */
    fun webViewRows(
        name: String,
        expenseSide: Boolean,
        docs: List<ReportDocument>,
        range: ReportDateRange,
        splitter: TransactionSplitter,
    ): List<ReportDrillDownRow> {
        val out = ArrayList<ReportDrillDownRow>()
        for (d in docs) {
            if (!inRange(d.document, range)) continue
            val expense = webViewAmount(d.document, name, true, splitter)
            val income = webViewAmount(d.document, name, false, splitter)
            if (expense != 0L || income != 0L) out += ReportDrillDownRow(d, if (expenseSide) expense else income, false)
        }
        return JsArraySort.sorted(out) { a, b -> TodayTransactionRules.compareKeysDesc(a.source.sortKey, b.source.sortKey) }
    }
}
