package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.HomeBreakdownEntry
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter

/**
 * اسناد ماه جاری پنجرهٔ «هزینه‌ها و درآمدها» (لمس «درآمد»/«هزینه» کارت hero، `D9` در 067 + اسکریپت 152):
 *
 * - `S`: هر سند با `Cs(V, accounts)` (همان [TransactionSplitter] با جای NaN [SplitSides])، تاریخ نرمال `St(date).replace(/-/g,"/")`،
 *   «امروز» = برابر `Rt()` و «ماه» = آغاز با `YYYY/MM`؛ فقط اسناد ماه برگردانده می‌شوند (امروز زیرمجموعهٔ ماه است)؛
 * - ترتیب `Qr(…, "desc")` با مرتب‌سازی V8 ([JsArraySort])؛
 * - فیلدهای نمایش 152 (عنوان، حساب‌های مرکب، توضیح دستی، برچسب‌ها، تصویر سرفصل) و لوگوی «بانک X» (069).
 *
 * محدودیت (همان کارت hero، [com.maymoney.app.domain.usecase.GetHomeSummaryUseCase]): اسناد با بازهٔ رشتهٔ ذخیره‌شده خوانده
 * می‌شوند، پس تاریخ ذخیره‌شده با ارقام فارسی یا «-» که WebView پس از `St` در ماه می‌شمارد این‌جا نمی‌آید.
 */
class GetHomeBreakdownUseCase(
    private val transactions: TransactionRepository,
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val toLedgerDocument: (Transaction) -> LedgerDocument,
    /** لوگوی بانک با نام کوتاه (`BankLogoRepository.logo`). */
    private val logo: suspend (String) -> ByteArray? = { null },
) {
    /** [today] همان `Rt()`: `yyyy/MM/dd` شمسی با ارقام لاتین. */
    suspend operator fun invoke(today: String): List<HomeBreakdownEntry> {
        val parts = today.split("/")
        val month = "${parts.getOrElse(0) { "1405" }}/${parts.getOrElse(1) { "01" }}"
        val list = accounts.accounts()
        val splitter = TransactionSplitter(list)
        val docs = transactions.getBetweenDates(month, "$month/\uFFFF").filter { HomeBreakdownRules.normalizedDate(it.date).startsWith(month) }
        val ledgerDocs = docs.map(toLedgerDocument)
        val refundNumbers = ledgerDocs
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { ledgerRepository.refundSourceCategory(it) }
        val byPosition = HashMap<Int, Pair<Transaction, LedgerDocument>>()
        docs.forEachIndexed { i, t -> byPosition[t.position] = t to ledgerDocs[i] }
        val logos = HashMap<String, ByteArray?>()
        return JsArraySort.sorted(docs, TodayTransactionRules::compareDesc).mapNotNull { t ->
            val doc = byPosition.getValue(t.position).second
            val sides = SplitSides.of(doc, splitter) { refunds[it] }
            val expense = if (sides.expenseNaN) 0L else sides.split.expense
            val income = if (sides.incomeNaN) 0L else sides.split.income
            if (expense <= 0L && income <= 0L) return@mapNotNull null
            val compound = t.isCompound == true
            val account = t.account?.takeIf { it.isNotEmpty() } ?: "حساب پیش‌فرض"
            val accountLogo = if (compound) null else HomeBreakdownRules.bankShortName(account)?.let { s -> if (logos.containsKey(s)) logos[s] else logo(s).also { logos[s] = it } }
            HomeBreakdownEntry(
                position = t.position,
                title = t.title.orEmpty(),
                category = t.category,
                account = t.account,
                date = t.date,
                isToday = HomeBreakdownRules.normalizedDate(t.date) == today,
                expenseAmount = expense,
                incomeAmount = income,
                isCompound = compound,
                expenseAccounts = if (compound) HomeBreakdownRules.compoundAccounts(doc.sources, t.account) else emptyList(),
                incomeAccounts = if (compound) HomeBreakdownRules.compoundAccounts(doc.destinations, t.destinationAccount?.takeIf { it.isNotEmpty() } ?: t.account) else emptyList(),
                manualDescription = HomeBreakdownRules.manualDescription(t.hasManualDescription, t.notes, t.description),
                d9Footer = !t.description.isNullOrEmpty() || !t.project.isNullOrEmpty() || t.isReversal == true,
                chips = HomeBreakdownRules.chips(compound, t.project, t.isReversal == true, t.reversalOfDocNumber, t.familyMember, t.check, t.reversedByDocNumber),
                expensePicture = HomeBreakdownRules.pictureFor(HomeBreakdownRules.categoryLabel(t.category, true), "expense", list),
                incomePicture = HomeBreakdownRules.pictureFor(HomeBreakdownRules.categoryLabel(t.category, false), "income", list),
                accountLogo = accountLogo,
            )
        }
    }
}
