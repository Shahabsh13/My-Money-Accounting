package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionListDay
import com.maymoney.app.domain.model.TransactionListItem
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel

/** متن‌های صفحهٔ تراکنش‌ها، مثل کامپوننت `067-inline.js` و اسکریپت‌های 101/105/207. */
object TransactionsFormatter {
    /** «۱۳ سند مالی ثبت‌شده در سیستم» (`te(ke.length)`). */
    fun countText(count: Int): String = Numbers.toPersianDigits(count.toString()) + " سند مالی ثبت‌شده در سیستم"

    /** نشان زبانهٔ «اصلاحی» فقط وقتی سند اصلاحی هست. */
    fun reversalBadge(count: Int): String? = if (count > 0) Numbers.toPersianDigits(count.toString()) else null

    /**
     * متن گردش روز پس از اسکریپت 101: `(منفی ? "−" : "") + abs.toLocaleString("fa-IR") + " " + واحد`
     * (علامت + مثبت حذف می‌شود و جداکننده همیشه «٬» فارسی است، مستقل از تنظیم جداکنندهٔ ارقام).
     */
    fun dayBalance(net: Long, settings: HomeSettings): String {
        val abs = if (net < 0) -net else net
        val grouped = abs.toString().reversed().chunked(3).joinToString("٬").reversed()
        return (if (net < 0) "−" else "") + Numbers.toPersianDigits(grouped) + " " + HomeFormatter.currencyLabel(settings)
    }

    fun day(day: TransactionListDay, today: JalaliDate, settings: HomeSettings) = TransactionListRowUi.Day(
        date = day.date,
        label = RelativeDateLabel.label(day.date, today),
        balanceText = dayBalance(day.netTotal, settings),
    )

    /** علامت `Ee`: دریافت +، پرداخت −، انتقال ⇄، اصلاحی ↺. */
    fun sign(kind: RecentKind): String = when (kind) {
        RecentKind.Income -> "+"
        RecentKind.Transfer -> "⇄"
        RecentKind.Reversal -> "↺"
        else -> "−"
    }

    fun item(item: TransactionListItem, settings: HomeSettings) = TransactionListRowUi.Item(
        position = item.position,
        title = item.title,
        struck = item.correctedBy != null,
        kind = item.kind,
        amountText = sign(item.kind) + " " + HomeFormatter.money(item.amount, settings),
        fee = item.hasFee,
        compound = item.isCompound,
        reversalText = item.reversalOf?.let { "عطف به #" + Numbers.toPersianDigits(it) },
        correctedNumber = item.correctedBy?.let(Numbers::toPersianDigits),
        checkText = item.checkStatus?.let { "وضعیت چک: " + it.removePrefix("چک ") },
        icon = item.icon,
    )
}
