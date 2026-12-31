package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.core.format.NumberFormatPreference
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionCardDetails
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
     * متن گردش روز پس از اسکریپت 101: `(منفی ? "−" : "") + abs.toLocaleString("fa-IR") + " " + واحد` (علامت + مثبت حذف می‌شود).
     * فاز C (C-8b2، B122): جداکننده تنظیم «جداسازی ارقام» است وقتی ذخیره شده ([NumberFormatPreference.localeSeparator])، وگرنه «٬»
     * همان WebView. [hidden] (چشم خانه، `x` در `R9`): مثبت «+•••»، منفی «−•••»، صفر «•••» بی واحد (101 متن نقطه‌دار را دست نمی‌زند).
     */
    fun dayBalance(net: Long, settings: HomeSettings, hidden: Boolean = false): String {
        if (hidden) return when {
            net > 0 -> "+" + HIDDEN_DAY
            net < 0 -> "−" + HIDDEN_DAY
            else -> HIDDEN_DAY
        }
        val abs = if (net < 0) -net else net
        val grouped = NumberFormatPreference.group(abs.toString(), NumberFormatPreference.localeSeparator(settings.numberFormatRaw))
        return (if (net < 0) "−" else "") + Numbers.toPersianDigits(grouped) + " " + HomeFormatter.currencyLabel(settings)
    }

    /** نقطه‌های مبالغ پنهان `R9`: گردش روز، کارمزد و قلم‌های مرکب «•••»؛ مبلغ کارت و پنجرهٔ حذف «••••». */
    const val HIDDEN_DAY = "•••"
    const val HIDDEN_AMOUNT = "••••"
    const val HIDDEN_SMALL = "•••"

    fun day(day: TransactionListDay, today: JalaliDate, settings: HomeSettings, hidden: Boolean = false) = TransactionListRowUi.Day(
        date = day.date,
        label = RelativeDateLabel.label(day.date, today),
        balanceText = dayBalance(day.netTotal, settings, hidden),
    )

    /** علامت `Ee`: دریافت +، پرداخت −، انتقال ⇄، اصلاحی ↺. */
    fun sign(kind: RecentKind): String = when (kind) {
        RecentKind.Income -> "+"
        RecentKind.Transfer -> "⇄"
        RecentKind.Reversal -> "↺"
        else -> "−"
    }

    fun item(item: TransactionListItem, settings: HomeSettings, hidden: Boolean = false) = TransactionListRowUi.Item(
        position = item.position,
        title = item.title,
        struck = item.correctedBy != null,
        kind = item.kind,
        amountText = sign(item.kind) + " " + if (hidden) HIDDEN_AMOUNT else HomeFormatter.money(item.amount, settings),
        fee = item.hasFee,
        compound = item.isCompound,
        reversalText = item.reversalOf?.let { "عطف به #" + Numbers.toPersianDigits(it) },
        correctedNumber = item.correctedBy?.let(Numbers::toPersianDigits),
        checkText = item.checkStatus?.let { "وضعیت چک: " + it.removePrefix("چک ") },
        icon = item.icon,
        project = item.project,
        family = item.familyMember,
    )

    /** `te(x)`: ارقام لاتین ← فارسی. */
    private fun te(text: String?): String = Numbers.toPersianDigits(text.orEmpty())

    /**
     * کارت بازشده (فاز C، C-1b) از [TransactionCardDetails]: متن‌های `R9` (ردیف «از/به»، «شماره سند»، روش `F`، «کارمزد»،
     * پروژه/عضو، شرح، ردیف‌های مرکب، پیوست، سطرهای عطف/اصلاح، چک) و دکمه‌ها با قواعد 201 (قفل، لغو سند وابسته)، 218 (مرکب بی
     * «اصلاحی») و 135 (چک بی «اصلاحی»).
     */
    fun card(d: TransactionCardDetails, settings: HomeSettings, hidden: Boolean = false): TransactionCardUi {
        fun money(value: Long?): String = if (hidden) HIDDEN_SMALL else HomeFormatter.money(value, settings)
        val transfer = d.type == "transfer"
        val expense = d.type == "expense"
        val (from, to) = when {
            d.isCompound -> null to null
            transfer -> (d.account?.takeIf { it.isNotEmpty() } ?: "مبدأ") to (d.destinationAccount?.takeIf { it.isNotEmpty() } ?: "مقصد")
            expense -> (d.account?.takeIf { it.isNotEmpty() } ?: "حساب") to (d.category?.takeIf { it.isNotEmpty() } ?: "هزینه")
            else -> (d.category?.takeIf { it.isNotEmpty() } ?: "درآمد") to (d.account?.takeIf { it.isNotEmpty() } ?: "حساب")
        }
        val refundChild = d.refundReceipt
        val reversal = if (d.isReversal) {
            TransactionCardNoteUi(
                text = (if (refundChild) "برگشت وجه عطف به #" else "سند اصلاحی عطف به #") + te(d.reversalOf),
                button = d.reversalParentPosition?.let { "مشاهده اصلی ↗" },
                targetPosition = d.reversalParentPosition,
            )
        } else {
            null
        }
        val corrected = d.correctedBy?.let { number ->
            TransactionCardNoteUi(
                text = (if (d.correctedIsRefund) "برگشت وجه در سند #" else "اصلاح‌شده در سند #") + te(number),
                button = d.correctedPosition?.let { if (d.correctedIsRefund) "مشاهده برگشت وجه ↗" else "مشاهده اصلاحی ↗" },
                targetPosition = d.correctedPosition,
            )
        }
        val check = d.check?.let { c ->
            val status = c.status
            val terminal = status?.trim()?.lowercase() in setOf("bounced", "refunded")
            TransactionCheckUi(
                status = status,
                statusLabel = when (status) {
                    "cleared" -> if (d.type == "income") "وصول‌شده (واریز به حساب)" else "پاس‌شده (کسر از حساب)"
                    "bounced" -> "برگشت‌خورده"
                    "in_bank" -> "خوابیده در بانک"
                    "refunded" -> "مسترد‌شده"
                    else -> "در جریان"
                },
                number = te(c.number),
                dueDate = te(c.dueDate),
                bank = c.bank?.takeIf { it.isNotEmpty() } ?: "—",
                linkedLabel = if (d.type == "income") "حساب وصولی:" else "حساب دسته‌چک:",
                linked = c.linkedBank?.takeIf { it.isNotEmpty() } ?: d.account?.takeIf { it.isNotEmpty() } ?: "—",
                sayadi = c.sayadiId?.takeIf { it.isNotEmpty() }?.let(::te),
                // 135: چک برگشت‌خورده/مسترد شده «پایانی» است؛ دکمهٔ «پاس‌شدن چک و کسر از حساب» پنهان و «برگشت به در جریان».
                passLabel = when {
                    status == "cleared" -> null
                    d.type == "income" -> "وصول چک به حساب"
                    terminal -> null
                    else -> "پاس‌شدن چک و کسر از حساب"
                },
                canBounce = status != "bounced" && status != "cleared",
                canReset = status == "cleared" || status == "bounced",
                resetLabel = if (terminal) "برگشت به در جریان" else "تغییر وضعیت به در جریان",
            )
        }
        // دکمهٔ میانی: اصلاحیه هیچ؛ اصلاح‌شده «سند اصلاحی #N»؛ مرکب (218) و چک (135) و وابسته/تسویه‌شده (201) هیچ؛ بقیه «اصلاحی».
        val correctionHidden = d.isReversal || d.isCompound || d.check != null || d.dependent
        val linked = if (!d.isReversal && d.correctedBy != null) "سند اصلاحی #" + te(d.correctedBy) else null
        return TransactionCardUi(
            position = d.position,
            flowFrom = from,
            flowTo = to,
            flowTransfer = transfer,
            fromTone = if (!transfer && !expense) "income" else "name",
            toTone = if (expense) "expense" else "name",
            bankMarks = d.bankMarks,
            documentNumber = "#" + te(d.documentKey?.text),
            methodKey = d.method,
            methodLabel = when (d.method) {
                "check" -> "چک"
                "cash" -> "نقدی"
                else -> "بانک"
            },
            feeText = d.feeAmount?.takeIf { it > 0 }?.let { money(it) },
            project = d.project,
            member = d.familyMember,
            compound = d.isCompound,
            description = d.description,
            legsFromLabel = if (d.isCompound) (if (expense) "به:" else "از:") else null,
            legsFrom = d.legsFrom.map { TransactionLegUi(it.account.orEmpty(), money(it.amount)) },
            legsToLabel = if (d.isCompound) (if (expense) "از:" else "به:") else null,
            legsTo = d.legsTo.map { TransactionLegUi(it.account.orEmpty(), money(it.amount)) },
            attachmentLabel = d.attachment?.let { if (it.startsWith("data:") || it.startsWith("attref:")) "تصویر ضمیمه سند" else it },
            reversalNote = reversal,
            correctedNote = corrected,
            check = check,
            locked = d.locked,
            correctionLabel = if (linked != null || correctionHidden) null else if (d.refundable) "اصلاحی / برگشت وجه" else "اصلاحی",
            linkedLabel = linked,
            linkedPosition = d.correctedPosition,
            deleteLabel = if (d.dependent) d.cancelLabel else "حذف",
            cancel = d.dependent,
        )
    }
}
