package com.maymoney.app.domain.usecase.recurring

import com.maymoney.app.domain.model.RecurringCard
import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringKind
import com.maymoney.app.domain.model.RecurringPageView
import com.maymoney.app.domain.model.RecurringRuleRecord
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.loans.LoanPageRules

/**
 * قواعد خالص صفحهٔ فقط-خواندنی «تراکنش‌های دوره‌ای» (کامپوننت `Aq` در `067-inline.js`). مبنا همان قواعد WebView است:
 * - فیلتر (`j`): «متوقف‌شده» فقط `status === "paused"`؛ قاعدهٔ متوقف فقط در «همه» هم دیده می‌شود؛ «هزینه‌ها/درآمدها/انتقال‌ها»
 *   با `type` (بدون متوقف‌ها)؛ «همه» همه.
 * - جمع ماهانه (`S`/`_`) با ضریب تناوب: روزانه ×۳۰، هفتگی ×۴، دوهفته ×۲، فصلی ÷۳، شش‌ماهه ÷۶، سالانه ÷۱۲، بقیه ×۱.
 * - سررسید: `nextDueDate <= امروز` (رشته‌ای خام) یا `Ma` (ارقام فارسی→لاتین، حذف «,»/«٬»، «-»→«/»).
 * - کارت: نشان/رنگ/علامت با `type`، «سرفصل: …»، حساب یا «مبدأ ← مقصد»، `Ze(amount)`، `hk(frequency)` و « (روز N)»،
 *   «سررسید بعدی:»، «اجرا شده: N از M | بار».
 *
 * اصلاح‌های Native اشکال‌های WebView (به درخواست صاحب پروژه؛ ممیزی بند ۳، «اصلاحات»): (۱) نوع ناشناخته کل صفحهٔ WebView را
 * می‌شکند؛ Native کارت خنثی «نامشخص» می‌دهد. (۲) مبلغ گم‌شده جمع ماهانه را `NaN` («۰») می‌کرد؛ اکنون صفر حساب می‌شود.
 * (۳) طرف گم‌شدهٔ انتقال «undefined» بود؛ اکنون خالی. (۴) شمارنده‌های «هزینه‌ها/درآمدها/انتقال‌ها» متوقف‌ها را هم می‌شمردند
 * در حالی که فهرست آن‌ها را نشان نمی‌دهد؛ اکنون شمارنده = اندازهٔ فهرست. (۵) وضعیت تهی در خانه «فعال» است ولی این صفحه آن را
 * از جمع ماهانه و بنر حذف می‌کرد؛ اکنون فعال است (`status` تهی یا `active`). (۶) قاعدهٔ بی‌`nextDueDate` سررسیدشده حساب
 * می‌شد؛ اکنون نه. (۷) قاعدهٔ `completed` (سقف اجرا پر شده) «ثبت نوبت جاری»، توقف و «سررسید شده» داشت؛ اکنون ندارد.
 */
object RecurringPageRules {
    /** نمای فیلتر [filter] از [rules] با امروز [today] (`Rt`، `yyyy/MM/dd`). */
    fun view(rules: List<RecurringRuleRecord>, filter: RecurringFilter, today: String): RecurringPageView {
        val active = rules.filter(::isActive)
        return RecurringPageView(
            filter = filter,
            monthlyExpense = active.filter { it.type == "expense" }.fold(0.0) { s, r -> s + monthly(r) },
            monthlyIncome = active.filter { it.type == "income" }.fold(0.0) { s, r -> s + monthly(r) },
            dueCount = active.count { isDue(it, today) },
            allCount = rules.size,
            expenseCount = rules.count { matches(it, RecurringFilter.EXPENSE) },
            incomeCount = rules.count { matches(it, RecurringFilter.INCOME) },
            transferCount = rules.count { matches(it, RecurringFilter.TRANSFER) },
            pausedCount = rules.count { matches(it, RecurringFilter.PAUSED) },
            cards = rules.filter { matches(it, filter) }.map { card(it, today) },
        )
    }

    /** فعال: `status` تهی یا `active` (همان `GetHomeQuickListsUseCase`؛ اصلاح ۵). */
    fun isActive(r: RecurringRuleRecord): Boolean = r.status.isNullOrEmpty() || r.status == "active"

    /** `j` در `Aq`. */
    fun matches(r: RecurringRuleRecord, filter: RecurringFilter): Boolean = when {
        filter == RecurringFilter.PAUSED -> r.status == "paused"
        r.status == "paused" -> filter == RecurringFilter.ALL
        filter == RecurringFilter.EXPENSE -> r.type == "expense"
        filter == RecurringFilter.INCOME -> r.type == "income"
        filter == RecurringFilter.TRANSFER -> r.type == "transfer"
        else -> true
    }

    /** مبلغ ماهانه‌شدهٔ یک قاعده (ضریب تناوب `Aq`)؛ مبلغ گم‌شده صفر (اصلاح ۲). */
    fun monthly(r: RecurringRuleRecord): Double {
        val a = r.amount ?: return 0.0
        return when (r.frequency) {
            "daily" -> a * 30
            "weekly" -> a * 4
            "biweekly" -> a * 2
            "quarterly" -> a / 3
            "semiannual" -> a / 6
            "yearly" -> a / 12
            else -> a
        }
    }

    /** سررسید: قاعدهٔ `completed` و قاعدهٔ بی‌تاریخ هرگز (اصلاح ۶ و ۷)، وگرنه [isDueDate]. */
    fun isDue(r: RecurringRuleRecord, today: String): Boolean =
        r.status != "completed" && !r.nextDueDate.isNullOrEmpty() && isDueDate(r.nextDueDate, today)

    /** `E.nextDueDate <= y || Ma(E.nextDueDate, y)` در WebView (برای تاریخ گم‌شده هم درست است). */
    fun isDueDate(nextDueDate: String?, today: String): Boolean {
        if (nextDueDate != null && nextDueDate <= today) return true
        return ma(nextDueDate) < ma(today)
    }
    /** `St(t).replace(/-/g, "/")`. */
    private fun ma(value: String?): String {
        if (value == null) return ""
        val fa = "۰۱۲۳۴۵۶۷۸۹"
        return buildString {
            value.forEach { c ->
                val i = fa.indexOf(c)
                when {
                    i >= 0 -> append('0' + i)
                    c == ',' || c == '٬' -> Unit
                    c == '-' -> append('/')
                    else -> append(c)
                }
            }
        }
    }

    /** `hk(frequency)`. */
    fun frequencyLabel(frequency: String?): String = when (frequency) {
        "daily" -> "روزانه"
        "weekly" -> "هفتگی"
        "biweekly" -> "دو هفته یک‌بار"
        "monthly" -> "ماهانه"
        "quarterly" -> "سه ماه یک‌بار (فصلی)"
        "semiannual" -> "شش ماه یک‌بار"
        "yearly" -> "سالانه"
        else -> "ماهانه"
    }

    private fun card(r: RecurringRuleRecord, today: String): RecurringCard {
        val kind = when (r.type) {
            "expense" -> RecurringKind.EXPENSE
            "income" -> RecurringKind.INCOME
            "transfer" -> RecurringKind.TRANSFER
            else -> RecurringKind.UNKNOWN
        }
        val account = if (kind == RecurringKind.TRANSFER) "${r.fromAccount.orEmpty()} ← ${r.toAccount.orEmpty()}" else r.fromAccount.orEmpty()
        val paused = r.status == "paused"
        val completed = r.status == "completed"
        return RecurringCard(
            key = r.key,
            kind = kind,
            title = r.title.orEmpty(),
            badge = when (kind) {
                RecurringKind.EXPENSE -> "هزینه"
                RecurringKind.INCOME -> "درآمد"
                RecurringKind.TRANSFER -> "انتقال"
                RecurringKind.UNKNOWN -> "نامشخص"
            },
            paused = paused,
            due = isDue(r, today),
            canRegister = !paused && !completed,
            canToggle = !completed,
            categoryText = "سرفصل: " + r.category.orEmpty(),
            accountText = account,
            bankLogoKey = if (kind == RecurringKind.TRANSFER) null else ChequePageRules.bankLogoKey(account),
            sign = when (kind) {
                RecurringKind.EXPENSE -> "−"
                RecurringKind.INCOME -> "+"
                RecurringKind.TRANSFER -> "⇄"
                RecurringKind.UNKNOWN -> ""
            },
            amount = r.amount,
            frequencyText = frequencyLabel(r.frequency) + (r.dayOfMonthText?.let { " (روز ${LoanPageRules.te(it)})" } ?: ""),
            nextDueText = LoanPageRules.te(r.nextDueDate),
            executionsText = "اجرا شده: " + LoanPageRules.te(r.totalExecutionsText) +
                (r.maxExecutionsText?.let { " از " + LoanPageRules.te(it) } ?: " بار"),
            position = r.position,
        )
    }
}
