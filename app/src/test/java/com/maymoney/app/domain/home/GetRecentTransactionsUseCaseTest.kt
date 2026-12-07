package com.maymoney.app.domain.home

import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.RecentIcon
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.home.GetRecentTransactionsUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** مرجع WebView: seed7 (Playwright، ۱۶ آذر ۱۴۰۵) با ترتیب، نشان‌ها و نشانه‌های اسکریپت 189. */
class GetRecentTransactionsUseCaseTest {
    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        var fullLoads = 0
        var loadedPositions: List<Int> = emptyList()
        override suspend fun getAll(): List<Transaction> { fullLoads++; return items }
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) = error("not used")
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys() = items.map { TransactionSortKey(it.position, it.id, it.documentNumber, it.date, it.time) }
        override suspend fun getByPositions(positions: List<Int>): List<Transaction> {
            loadedPositions = positions
            return items.filter { it.position in positions }
        }
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class Loans(private val items: List<Loan>) : LoanRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Loan>) = error("read-only")
        override suspend fun count() = items.size
    }

    private val logo = byteArrayOf(9, 9)
    private val logos = object : BankLogoRepository {
        override suspend fun logo(shortName: String) = if (shortName == "ملت" || shortName == "ملی") logo else null
    }

    private fun account(id: Int, group: String, name: String, picture: String? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = null,
        name = name, picture = picture, parentId = null, active = true, pinned = null, system = null, locked = null,
        initialBalance = null, nature = null, extraJson = null,
    )

    private val accounts = listOf(
        account(1, "bank", "ملت"), account(2, "bank", "بانک ملی"), account(3, "cash", "صندوق"),
        account(10, "expense", "خوراک", "🍔"), account(11, "income", "حقوق"), account(12, "expense", "حمل و نقل"),
    )

    private fun doc(id: Int, type: String, title: String, amount: Long, account: String?, category: String?, date: String, time: String? = null) =
        transaction(type, null, null, amount = amount, position = id - 1).copy(
            id = LegacyId(id.toString(), true), documentNumber = LegacyId(id.toString(), true), title = title,
            account = account, category = category, date = date, time = time,
        )

    private val seed = listOf(
        doc(1, "income", "حقوق آذر", 50_000_000, "ملت", "حقوق", "1405/09/14"),
        doc(2, "expense", "ناهار", 350_000, "ملت", "خوراک", "1405/09/15", "12:30"),
        doc(3, "transfer", "انتقال به ملی", 2_000_000, "ملت", null, "1405/09/16").copy(destinationAccount = "بانک ملی"),
        doc(4, "expense", "تاکسی", 120_000, "صندوق", "حمل و نقل", "1405/09/16").copy(reversedByDocNumber = LegacyId("5", true)),
        doc(5, "income", "برگشت تاکسی", 120_000, "صندوق", "حمل و نقل", "1405/09/16").copy(isReversal = true, reversalOfDocNumber = LegacyId("4", true)),
        doc(6, "expense", "خرید", 90_000, "بانک ملی", "خوراک", "1405/08/01"),
    )

    private fun useCase(items: List<Transaction>, loans: List<Loan> = emptyList()) = FakeTransactions(items).let { repo ->
        repo to GetRecentTransactionsUseCase(repo, LedgerAccountsSource(FakeAccounts(accounts)), Loans(loans), logos, TransactionExtraFields::extras)
    }

    @Test
    fun matchesWebViewSeed7() = runBlocking {
        val (repo, recent) = useCase(seed)
        val rows = recent()
        assertEquals(listOf("برگشت تاکسی", "تاکسی", "انتقال به ملی", "ناهار", "حقوق آذر"), rows.map { it.title })
        assertEquals(0, repo.fullLoads)
        assertEquals(5, repo.loadedPositions.size)
        assertEquals(listOf(RecentKind.Reversal, RecentKind.Expense, RecentKind.Transfer, RecentKind.Expense, RecentKind.Income), rows.map { it.kind })
        assertEquals("4", rows[0].reversalOf)
        assertTrue(rows[1].corrected)
        assertNull(rows[1].reversalOf)
        assertEquals(listOf("صندوق", "صندوق", "ملت", "ملت", "ملت"), rows.map { it.accountLabel })
        // 189: سرفصل «حمل و نقل» و «حقوق» تصویر ندارند → 📄؛ «خوراک» → 🍔.
        assertEquals(RecentIcon.Glyph("📄"), rows[0].icon)
        assertEquals(RecentIcon.Glyph("🍔"), rows[3].icon)
        assertEquals(RecentIcon.Glyph("📄"), rows[4].icon)
        // اصلاح سمت Native: لوگوی حساب «ملت» (WebView با حدس 106 لوگوی «ملی» را می‌گذارد).
        val bank = rows[2].icon as RecentIcon.Bank
        assertEquals("ملت", bank.shortName)
    }

    @Test
    fun emptyLedgerReadsNothingElse() = runBlocking {
        val (repo, recent) = useCase(emptyList())
        assertTrue(recent().isEmpty())
        assertTrue(repo.loadedPositions.isEmpty())
    }

    @Test
    fun iconsFollowScripts189And069() = runBlocking {
        val base = doc(20, "expense", "بی‌سرفصل", 1, "صندوق", null, "1405/09/16")
        val loanTx = base.copy(position = 21, id = LegacyId("21", true), documentNumber = null, title = "قسط", extraJson = "{\"loanId\":8}")
        val purchase = base.copy(position = 22, id = LegacyId("22", true), documentNumber = null, title = "قسط گوشی", extraJson = "{\"loanId\":7}")
        val textOnly = base.copy(position = 23, id = LegacyId("23", true), documentNumber = null, title = "پرداخت تسهیلات")
        val compound = base.copy(position = 24, id = LegacyId("24", true), documentNumber = null, title = "x", isCompound = true)
        val rows = useCase(listOf(base, loanTx, purchase, textOnly, compound), listOf(Loan(position = 0, id = LegacyId("7", true), type = "purchase", name = null, amount = null, receiveDate = null, icon = "📱", alreadySpent = null, destinationAccount = null, hasDownPayment = null, downPaymentAmount = null, downPaymentAccount = null, downPaymentDate = null, sellerOrProvider = null, isLotteryReceived = null, lotteryReceivedDate = null, lotteryReceivedAccount = null, lotteryRoundNote = null, hasUpfrontFee = null, upfrontFeeAmount = null, upfrontFeeAccount = null, totalRepaymentAmount = null, installmentsCount = null, installmentAmount = null, firstDueDate = null, periodInterval = null, description = null, reminder = null, reminderDaysBefore = null, status = null, createdAt = null, extraJson = null), Loan(position = 0, id = LegacyId("8", true), type = "bank", name = null, amount = null, receiveDate = null, icon = null, alreadySpent = null, destinationAccount = null, hasDownPayment = null, downPaymentAmount = null, downPaymentAccount = null, downPaymentDate = null, sellerOrProvider = null, isLotteryReceived = null, lotteryReceivedDate = null, lotteryReceivedAccount = null, lotteryRoundNote = null, hasUpfrontFee = null, upfrontFeeAmount = null, upfrontFeeAccount = null, totalRepaymentAmount = null, installmentsCount = null, installmentAmount = null, firstDueDate = null, periodInterval = null, description = null, reminder = null, reminderDaysBefore = null, status = null, createdAt = null, extraJson = null)))
            .second(10).associateBy { it.position }
        assertEquals(RecentIcon.Glyph("💵"), rows[19]!!.icon)
        assertEquals(RecentIcon.Loan, rows[21]!!.icon)
        assertEquals(RecentIcon.Glyph("📱"), rows[22]!!.icon)
        assertEquals(RecentIcon.Loan, rows[23]!!.icon)
        assertEquals(RecentIcon.Glyph("📑"), rows[24]!!.icon)
        assertEquals("سند مرکب", rows[24]!!.title)
        assertFalse(rows[19]!!.corrected)
        val other = useCase(listOf(base.copy(type = "check")))
        assertEquals(RecentKind.Other, other.second().single().kind)
    }
}
