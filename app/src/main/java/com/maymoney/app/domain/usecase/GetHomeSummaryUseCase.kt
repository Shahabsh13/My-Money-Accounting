package com.maymoney.app.domain.usecase

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankBalance
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * اعداد کارت بالای خانه، با همان قواعد کامپوننت داشبورد WebView:
 *
 * - درآمد/هزینهٔ ماه: `splitTransaction` روی اسنادی که تاریخشان با `YYYY/MM` امروز شروع می‌شود؛
 * - درآمد/هزینهٔ امروز: اسنادی که تاریخشان دقیقاً امروز است؛
 * - مانده‌ی بانک: جمع مانده‌ی سرفصل‌های `group == "bank"` که `active !== false`؛
 * - مانده‌ی صندوق: جمع مانده‌ی سرفصل‌های `group == "cash"` یا `type == "cash"` که `active !== false`؛
 * - طلب/بدهی اشخاص (`gk`): مانده‌ی مثبت/منفی سرفصل‌های `group == "person"` که `active` درست است.
 *
 * فیلد `type` در مدل دامنه نیست (در extraJson می‌ماند)؛ تشخیصش با [isCashType] از لایهٔ data تزریق می‌شود.
 * همهٔ جمع‌ها در SQL انجام می‌شوند (همان use caseهای مرحلهٔ ۴)؛ هیچ‌وقت کل اسناد لود نمی‌شود.
 *
 * محدودیت شناخته‌شده: WebView پیش از مقایسه، ارقام فارسی و `-` تاریخ را نرمال می‌کند؛ اینجا مقایسه روی
 * رشتهٔ ذخیره‌شده است (همان محدودیت بازهٔ مرحلهٔ ۴، در audit ثبت شده).
 */
class GetHomeSummaryUseCase(
    private val accounts: LedgerAccountsSource,
    private val getPeriodTotals: GetPeriodTotalsUseCase,
    private val getAccountBalances: GetAccountBalancesUseCase,
    private val isCashType: (Account) -> Boolean,
) {
    /** [today] به شکل ذخیره‌ای `YYYY/MM/DD` (دو رقمی، ارقام لاتین). */
    suspend operator fun invoke(today: String): HomeSummary {
        val parts = today.split("/")
        require(parts.size == 3) { "today must be YYYY/MM/DD: $today" }
        val monthPrefix = "${parts[0]}/${parts[1]}"
        // هر رشته‌ای که با monthPrefix شروع شود بین این دو مرز است (مقایسهٔ دودویی SQLite روی UTF-8).
        val month = getPeriodTotals(monthPrefix, "$monthPrefix/$MAX_CHAR")
        val day = getPeriodTotals(today, today)

        val list = accounts.accounts()
        val balances = getAccountBalances()
        var bank = 0L
        var cash = 0L
        var receivables = 0L
        var payables = 0L
        val banks = mutableListOf<BankBalance>()
        val cashBoxes = mutableListOf<BankBalance>()
        list.forEachIndexed { index, account ->
            val balance = balances.getOrNull(index)?.balance ?: return@forEachIndexed
            // gk: `group === "person" && active` (truthy، نه `!== false`).
            if (account.group == "person" && account.active == true) {
                if (balance > 0) receivables += balance else if (balance < 0) payables += -balance
            }
            if (account.active == false) return@forEachIndexed
            if (account.group == "bank") {
                bank += balance
                banks += BankBalance(account.name.orEmpty(), balance, account)
            }
            if (account.group == "cash" || isCashType(account)) {
                cash += balance
                cashBoxes += BankBalance(account.name.orEmpty(), balance, account)
            }
        }
        return HomeSummary(
            monthIncome = month.income,
            monthExpense = month.expense,
            todayIncome = day.income,
            todayExpense = day.expense,
            bankBalance = bank,
            cashBalance = cash,
            personReceivables = receivables,
            personPayables = payables,
            banks = banks,
            cashBoxes = cashBoxes,
        )
    }

    private companion object {
        const val MAX_CHAR = "\uFFFF"
    }
}
