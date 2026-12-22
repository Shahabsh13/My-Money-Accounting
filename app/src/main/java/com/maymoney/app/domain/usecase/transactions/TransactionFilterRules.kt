package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.domain.model.TransactionFilterFields
import com.maymoney.app.domain.model.TransactionFilterOptions
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import java.util.Locale

/**
 * قواعد «فیلتر تراکنش» فهرست «دفتر تراکنش‌ها و اسناد» (فاز C، C-1c) از `067-inline.js`: شمارش گروه‌های فعال (`he`؛ نشان دکمه و
 * نوار بنفش)، شرط‌های فیلتر `W` در `ke` (پس از جست‌وجو و زبانه) و گزینه‌های پروژه/عضو `F9`. آزمون تفاضلی در برابر کد واقعی:
 * `TransactionFilterRulesTest` با `js-transaction-filter-fixtures.json` (`tools/js/native-transaction-filter-fixtures.cjs`).
 *
 * اصلاح فقط Native **B45**: WebView تاریخ سند و مرز بازه را به صورت رشتهٔ خام مقایسه می‌کند (`ie.date<W.startDate`)، پس تاریخ با
 * ارقام فارسی، خط تیره یا ماه/روز یک‌رقمی (مثل `1405/9/5`) در جای نادرست بازه می‌افتد؛ Native هر دو سو را مثل مرتب‌سازی فهرست
 * (`Qr`) نرمال می‌کند ([TodayTransactionRules.normalizedDate]). قاعدهٔ مالک: مبلغ ناموجود/غیرعددی ۰ حساب می‌شود (WebView با
 * `undefined<Pe` آن را از فیلتر مبلغ رد نمی‌کند).
 */
object TransactionFilterRules {
    /** `he`: هر گروه فعال یک فیلتر (نوع‌ها، روش‌ها، بازهٔ تاریخ، دریافت از، پرداخت به، بازهٔ مبلغ، توضیحات، پروژه، عضو، رویداد، پیوست). */
    fun activeCount(f: TransactionAdvancedFilter): Int {
        var n = 0
        if (!f.income || !f.expense || !f.transfer) n++
        if (!f.cash || !f.bank || !f.check) n++
        if (f.startDate.isNotEmpty() || f.endDate.isNotEmpty()) n++
        if (f.receivedFrom.isNotEmpty()) n++
        if (f.paidTo.isNotEmpty()) n++
        if (f.minAmount.isNotEmpty() || f.maxAmount.isNotEmpty()) n++
        if (f.description.isNotEmpty()) n++
        if (f.project.isNotEmpty()) n++
        if (f.member.isNotEmpty()) n++
        if (f.event.isNotEmpty()) n++
        if (f.hasAttachmentOnly) n++
        return n
    }

    /** مرز مبلغ `ke`: `text && Number(St(text).replace(/\D/g,"")) || 0`. */
    fun amountBound(text: String): Double {
        if (text.isEmpty()) return 0.0
        val digits = TodayTransactionRules.st(text).filter { it in '0'..'9' }
        if (digits.isEmpty()) return 0.0
        return digits.toDouble()
    }

    private fun lower(value: String): String = value.lowercase(Locale.ROOT)

    private fun hasCash(value: String?): Boolean = !value.isNullOrEmpty() && (value.contains("صندوق") || value.contains("نقد"))

    /** `R`: سند چکی (`method === "check" || !!check`). */
    fun isCheck(t: TransactionFilterFields): Boolean = t.method == "check" || t.hasCheck

    /** `Y`: نقدی وقتی چک نیست و حساب مبدأ یا مقصد «صندوق»/«نقد» دارد؛ بقیه بانکی (`oe`). */
    fun isCash(t: TransactionFilterFields): Boolean = !isCheck(t) && (hasCash(t.account) || hasCash(t.destinationAccount))

    /**
     * شرط‌های `W` در `ke` برای سند [t] (جست‌وجو و زبانه جدا در [GetTransactionListUseCase] اعمال می‌شوند). [min]/[max] همان
     * [amountBound] کادرهای مبلغ‌اند.
     */
    fun matches(t: TransactionFilterFields, f: TransactionAdvancedFilter, min: Double = amountBound(f.minAmount), max: Double = amountBound(f.maxAmount)): Boolean {
        if (!f.income && t.type == "income") return false
        if (!f.expense && t.type == "expense") return false
        if (!f.transfer && t.type == "transfer") return false
        val check = isCheck(t)
        val cash = isCash(t)
        val bank = !check && !cash
        if (!f.check && check) return false
        if (!f.cash && cash) return false
        if (!f.bank && bank) return false
        val date = t.date
        if (!date.isNullOrEmpty()) {
            // B45: هر دو سو نرمال (`Qr`)، نه رشتهٔ خام.
            val d = TodayTransactionRules.normalizedDate(date)
            if (f.startDate.isNotEmpty() && d < TodayTransactionRules.normalizedDate(f.startDate)) return false
            if (f.endDate.isNotEmpty() && d > TodayTransactionRules.normalizedDate(f.endDate)) return false
        }
        // قاعدهٔ مالک: مبلغ ناموجود/غیرعددی = ۰.
        val amount = (t.amount ?: 0L).toDouble()
        if (min > 0 && amount < min) return false
        if (max > 0 && amount > max) return false
        if (f.receivedFrom.isNotEmpty()) {
            val q = lower(f.receivedFrom)
            if (!(includes(t.account, q) || includes(t.category, q))) return false
        }
        if (f.paidTo.isNotEmpty()) {
            val q = lower(f.paidTo)
            if (!(includes(t.destinationAccount, q) || includes(t.category, q))) return false
        }
        if (f.description.isNotEmpty()) {
            val q = lower(f.description)
            if (!(includes(t.description, q) || includes(t.title, q))) return false
        }
        if (f.project.isNotEmpty() && t.project != f.project) return false
        if (f.member.isNotEmpty() && t.familyMember != f.member) return false
        if (f.hasAttachmentOnly && t.attachment.isNullOrEmpty()) return false
        if (f.event.isNotEmpty()) {
            val q = lower(f.event)
            if (!(t.tags.any { lower(it).contains(q) } || includes(t.title, q))) return false
        }
        return true
    }

    /** `x && x.toLowerCase().includes(q)`. */
    private fun includes(value: String?, q: String): Boolean = !value.isNullOrEmpty() && lower(value).contains(q)

    /** گزینه‌های `F9`: `project`/`familyMember` ناخالی، یکتا، به ترتیب اسناد. */
    fun options(items: List<TransactionFilterFields>): TransactionFilterOptions {
        val projects = LinkedHashSet<String>()
        val members = LinkedHashSet<String>()
        for (t in items.sortedBy { it.position }) {
            t.project?.takeIf { it.isNotEmpty() }?.let(projects::add)
            t.familyMember?.takeIf { it.isNotEmpty() }?.let(members::add)
        }
        return TransactionFilterOptions(projects.toList(), members.toList())
    }
}
