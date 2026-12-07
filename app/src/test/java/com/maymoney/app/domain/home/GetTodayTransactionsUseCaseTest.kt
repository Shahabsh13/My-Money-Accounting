package com.maymoney.app.domain.home

import com.maymoney.app.data.mapper.HomeExtraFields
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.check
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LedgerBalanceAggregates
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerSplitAggregates
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.home.GetTodayTransactionsUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * سناریوی مرجع WebView (seed3، امروز ۱۴۰۵/۰۹/۱۶): DOM هزینه‌ها [#۸ پنهان، #۷، #۵، #۶] با نشان «۳ سند»،
 * درآمدها [#۹] با «اصلاح‌شده»، شکلک‌های 🍔 و 💰 و کارمزد ۵٬۰۰۰.
 */
class GetTodayTransactionsUseCaseTest {
    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        var fullLoads = 0
        override suspend fun getAll(): List<Transaction> { fullLoads++; return items }
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) =
            items.filter { (it.date ?: "") >= fromDate && (it.date ?: "") <= toDate }
        override suspend fun getWithEmbeddedCheck() = items.filter { it.check != null }
        override suspend fun getSortKeys() = items.map { com.maymoney.app.domain.model.TransactionSortKey(it.position, it.id, it.documentNumber, it.date, it.time) }
        override suspend fun getByPositions(positions: List<Int>) = items.filter { it.position in positions }
        override suspend fun findFirstNonReversalByDocumentKey(key: String) =
            items.firstOrNull { it.isReversal != true && (it.documentNumber?.text ?: it.id?.text) == key }
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class FakeLedger : LedgerRepository {
        override suspend fun balanceAggregates(): LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? = null
    }

    private fun account(id: Int, group: String, name: String, picture: String? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = null,
        name = name, picture = picture, parentId = null, active = true, pinned = null, system = null, locked = null,
        initialBalance = null, nature = null, extraJson = null,
    )

    private val accounts = listOf(
        account(1, "bank", "ملت"), account(2, "expense", "خوراک", "🍔"), account(3, "expense", "حمل و نقل"),
        account(4, "income", "حقوق", "💰"), account(5, "cash", "صندوق"),
    )

    private fun doc(
        id: Int, number: Int?, title: String?, category: String?, account: String?, amount: Long?, type: String,
        time: String? = null, fee: Long? = null, date: String = TODAY,
    ) = transaction(type, null, null, amount = amount, position = id).copy(
        id = LegacyId(id.toString(), true), documentNumber = number?.let { LegacyId(it.toString(), true) }, title = title,
        category = category, account = account, time = time, feeAmount = fee, date = date,
    )

    private val seed = listOf(
        doc(101, 5, "ناهار با همکاران", "خوراک", "ملت", 250_000, "expense", "12:30", fee = 5_000),
        doc(102, 6, "تاکسی", "حمل و نقل", "صندوق", 80_000, "expense", "09:00"),
        doc(103, 7, "اصلاح خرید", "خوراک", "ملت", 40_000, "expense", "13:00").copy(isReversal = true, reversalOfDocNumber = LegacyId("4", true)),
        doc(104, 8, "چک برگشتی", "خوراک", "ملت", 900_000, "expense").copy(method = "check", check = check("bounced", "1405/10/01")),
        doc(105, 9, "حقوق آذر", "حقوق", "ملت", 30_000_000, "income", "08:00").copy(reversedByDocNumber = LegacyId("10", true)),
        doc(106, 1, "دیروز", "خوراک", "ملت", 1, "expense", date = "1405/09/15"),
    )

    private fun useCase(items: List<Transaction>) = FakeTransactions(items).let { repo ->
        repo to GetTodayTransactionsUseCase(
            repo, LedgerAccountsSource(FakeAccounts(accounts)), FakeLedger(),
            LedgerDocumentMapper::fromTransaction, HomeExtraFields::checkReturnedWithCorrection,
        )
    }

    @Test
    fun webViewReferenceScenario() = runBlocking {
        val (repo, getToday) = useCase(seed)
        val today = getToday(TODAY)
        assertEquals(0, repo.fullLoads)

        assertEquals(listOf(104, 103, 101, 102), today.expenses.map { it.position })
        assertEquals(listOf(true, false, false, false), today.expenses.map { it.hiddenByCanceledCheck })
        val reversal = today.expenses[1]
        assertEquals("4", reversal.reversalOf)
        assertEquals("🍔", reversal.categoryPicture)
        assertEquals("ملت", reversal.accountLabel)
        val lunch = today.expenses[2]
        assertEquals(5_000L, lunch.feeAmount)
        assertNull(lunch.reversalOf)
        assertNull(today.expenses[3].categoryPicture)
        assertEquals("صندوق", today.expenses[3].accountLabel)

        assertEquals(listOf(105), today.incomes.map { it.position })
        assertTrue(today.incomes[0].corrected)
        assertEquals("💰", today.incomes[0].categoryPicture)
        assertFalse(today.incomes[0].hiddenByCanceledCheck)
    }

    @Test
    fun fallbacksFeeOnlyIncomeAndTitleMatching() = runBlocking {
        val items = listOf(
            // سند درآمد با کارمزد: Cs.expense = کارمزد ⇒ در هر دو فهرست.
            doc(201, 20, "سود", "حقوق", "ملت", 100, "income", fee = 2_000),
            // بی‌شماره و هم‌عنوان با تنها چک لغوشدهٔ دیروز ⇒ پنهان.
            doc(202, null, "قسط  ماشین", null, null, 70, "expense").copy(id = null),
            doc(203, 30, "قسط ماشین", "خوراک", "ملت", 70, "expense", date = "1405/09/15")
                .copy(method = "check", check = check(null).copy(debtCanceled = true)),
            // شمارهٔ هم‌ارز (ارقام فارسی) با یک چک برگشتی دیگر ⇒ پنهان.
            doc(204, null, "x", null, null, 5, "expense").copy(documentNumber = LegacyId("۴۰", false)),
            doc(205, 40, "y", "خوراک", "ملت", 5, "expense", date = "1405/09/14").copy(method = "check", check = check("مسترد")),
        )
        val today = useCase(items).second(TODAY)
        assertEquals(listOf(201), today.incomes.map { it.position })
        val byPosition = today.expenses.associateBy { it.position }
        assertEquals(setOf(201, 202, 204), byPosition.keys)
        assertEquals(2_000L, byPosition.getValue(201).feeAmount)
        assertTrue(byPosition.getValue(202).hiddenByCanceledCheck)
        assertEquals("حساب مبدأ", byPosition.getValue(202).accountLabel)
        assertEquals("سرفصل هزینه", byPosition.getValue(202).categoryLabel)
        assertTrue(byPosition.getValue(204).hiddenByCanceledCheck)
        assertFalse(byPosition.getValue(201).hiddenByCanceledCheck)
    }

    private companion object {
        const val TODAY = "1405/09/16"
    }
}
