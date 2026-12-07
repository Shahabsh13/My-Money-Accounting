package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TodayTransaction
import com.maymoney.app.domain.model.TodayTransactions
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import java.util.Locale

/**
 * «هزینه‌های امروز» و «درآمدهای امروز» خانه (کامپوننت `w9` هسته + اسکریپت‌های 150 و 208).
 *
 * - اسناد: `(date || "").trim() === Rt()`؛ فقط اسناد همان روز خوانده می‌شوند (نه کل اسناد).
 * - هزینه: `type == "expense"` یا `Cs(...).expense !== 0` (NaN هم)، وگرنه اگر `feeAmount > 0`؛ درآمد: `type == "income"`
 *   یا `Cs(...).income > 0`. `Cs` همان [TransactionSplitter] مرحلهٔ ۴ است.
 * - ترتیب: `Qr(…, "desc")` با الگوریتم مرتب‌سازی V8 ([JsArraySort]).
 * - 208: سند هزینه‌ای که `documentNumber || id` آن (با ارقام لاتین) در فهرست چک‌های لغو/برگشت‌شدهٔ کل اسناد است، یا
 *   بی‌شماره است و عنوانش دقیقاً با یکی از آن‌ها یکی است، پنهان علامت می‌خورد.
 */
class GetTodayTransactionsUseCase(
    private val transactions: TransactionRepository,
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val toLedgerDocument: (Transaction) -> LedgerDocument,
    private val returnedWithCorrection: (EmbeddedCheck) -> Boolean,
) {
    /** [today] همان `Rt()`: تاریخ شمسی امروز تهران به شکل `yyyy/MM/dd`. */
    suspend operator fun invoke(today: String): TodayTransactions {
        val list = accounts.accounts()
        val splitter = TransactionSplitter(list)
        val docs = transactions.getBetweenDates(today, today).filter { TodayTransactionRules.jsTrim(it.date.orEmpty()) == TodayTransactionRules.jsTrim(today) }

        val ledgerDocs = docs.map(toLedgerDocument)
        val refundNumbers = ledgerDocs
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { ledgerRepository.refundSourceCategory(it) }

        val expenses = ArrayList<Transaction>()
        val incomes = ArrayList<Transaction>()
        docs.forEachIndexed { index, z ->
            val document = ledgerDocs[index]
            val split = splitter.split(document, document.amount == null) { refunds[it] }
            val nanInExpense = split.invalid && nanLandsInExpense(document, splitter)
            val nanInIncome = split.invalid && !nanInExpense
            val fee = z.feeAmount ?: 0L
            if (z.type == "expense" || split.expense != 0L || nanInExpense) expenses.add(z)
            else if (fee > 0L) expenses.add(z)
            if (z.type == "income" || (!nanInIncome && split.income > 0L)) incomes.add(z)
        }

        val canceled = transactions.getWithEmbeddedCheck().filter { TodayTransactionRules.isCanceledExpenseCheck(it, returnedWithCorrection) }
        val canceledKeys = canceled.map { TodayTransactionRules.digits(TodayTransactionRules.documentKey(it)) }.filter { it.isNotEmpty() }.toSet()

        fun hidden(z: Transaction): Boolean {
            val id = TodayTransactionRules.digits(TodayTransactionRules.clean(TodayTransactionRules.documentKey(z)))
            if (id.isNotEmpty()) return id in canceledKeys
            val label = TodayTransactionRules.clean(z.title).lowercase(Locale.ROOT)
            if (label.isEmpty()) return false
            return canceled.count { label == TodayTransactionRules.clean(it.title?.takeIf(String::isNotEmpty) ?: it.description).lowercase(Locale.ROOT) } == 1
        }

        fun row(z: Transaction, expense: Boolean): TodayTransaction {
            val category = z.category?.takeIf(String::isNotEmpty) ?: z.destinationAccount?.takeIf(String::isNotEmpty)
                ?: if (expense) "سرفصل هزینه" else "سرفصل درآمد"
            val account = z.account?.takeIf(String::isNotEmpty) ?: if (expense) "حساب مبدأ" else "حساب واریز"
            return TodayTransaction(
                position = z.position,
                title = z.title,
                accountLabel = account,
                categoryLabel = category,
                categoryPicture = TodayTransactionRules.pictureFor(category, if (expense) "expense" else "income", list),
                amount = z.amount,
                feeAmount = z.feeAmount?.takeIf { it != 0L },
                reversalOf = if (z.isReversal == true) {
                    z.reversalOfDocNumber?.takeIf(TodayTransactionRules::isTruthy)?.text.orEmpty()
                } else null,
                corrected = TodayTransactionRules.isTruthy(z.reversedByDocNumber),
                hiddenByCanceledCheck = expense && hidden(z),
            )
        }

        return TodayTransactions(
            expenses = JsArraySort.sorted(expenses, TodayTransactionRules::compareDesc).map { row(it, expense = true) },
            incomes = JsArraySort.sorted(incomes, TodayTransactionRules::compareDesc).map { row(it, expense = false) },
        )
    }

    /** در `Cs`، NaN مبلغ در کدام طرف می‌نشیند (همان شاخه‌های درآمد/هزینهٔ [TransactionSplitter]). */
    private fun nanLandsInExpense(t: LedgerDocument, splitter: TransactionSplitter): Boolean {
        val group = if (!t.category.isNullOrEmpty()) splitter.groupOf(t.category) else null
        val person = splitter.groupOf(t.category ?: "") == "person"
        return when (t.type) {
            "income" -> !(group == "income" || (group.isNullOrEmpty() && !person && !t.isReversal))
            "expense" -> group == "expense" || (group.isNullOrEmpty() && !person && !t.isReversal)
            else -> false
        }
    }
}
