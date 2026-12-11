package com.maymoney.app.domain.home

import com.maymoney.app.data.mapper.HomeExtraFields
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.check
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.ChequeCounts
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.ReceivablesPayables
import com.maymoney.app.domain.model.SmsCounts
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.InstallmentRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.home.GetHomeCardsUseCase
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** شمارش کارت‌های ثابت و بخش چک/قسط نوار اشخاص، با داده‌ای که همان سناریوی مرجع WebView است. */
class GetHomeCardsUseCaseTest {
    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        var fullLoads = 0
        override suspend fun getAll(): List<Transaction> { fullLoads++; return items }
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) = error("not used")
        override suspend fun getWithEmbeddedCheck() = items.filter { it.check != null }
        override suspend fun getSortKeys() = items.map { com.maymoney.app.domain.model.TransactionSortKey(it.position, it.id, it.documentNumber, it.date, it.time) }
        override suspend fun getByPositions(positions: List<Int>) = items.filter { it.position in positions }
        override suspend fun findFirstNonReversalByDocumentKey(key: String) =
            items.firstOrNull { it.isReversal != true && (it.documentNumber?.text ?: it.id?.text) == key }
    }

    private class FakeSms(private val items: List<BankSms>) : BankSmsRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<BankSms>) = error("read-only")
        override suspend fun count() = items.size
    }

    private class FakeInstallments(private val items: List<Installment>) : InstallmentRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Installment>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getForLoan(loanId: com.maymoney.app.domain.model.LegacyId) = error("not used")
    }

    private fun sms(position: Int, registered: Boolean?, extraJson: String? = null) = BankSms(
        position = position, id = null, rawText = "x", type = null, amount = null, bankName = null, balance = null,
        accountNumber = null, description = null, receivedAt = null, date = null, isRegistered = registered,
        registeredDocNumber = null, extraJson = extraJson,
    )

    private fun installment(status: String?, amount: Long?) = Installment(
        position = 0, id = null, loanId = null, loanName = null, loanType = null, installmentNumber = null,
        totalInstallments = null, amount = amount, dueDate = null, status = status, paidDate = null,
        paidFromAccount = null, transactionId = null, notes = null, extraJson = null,
    )

    private val today = LocalDate.of(2026, 12, 7) // ۱۶ آذر ۱۴۰۵

    private fun useCase(transactions: List<Transaction>, inbox: List<BankSms> = emptyList(), installments: List<Installment> = emptyList()) =
        GetHomeCardsUseCase(
            FakeTransactions(transactions), FakeSms(inbox), FakeInstallments(installments),
            HomeExtraFields::checkDateFallback, HomeExtraFields::isSmsRegistered,
        )

    @Test
    fun countsMatchTheWebViewReferenceScenario() = runBlocking {
        // همان seed2 که WebView با آن «۱، ۱، ۱» و «۳، ۲، ۱» و طلب ۱۲٬۰۰۰٬۰۰۰ / بدهی ۳٬۰۰۰٬۰۰۰ نشان داد.
        val transactions = listOf(
            transaction("income", null, null, 25_000_000, 0),
            transaction("expense", "check", check("issued", dueDate = "1405/09/18"), 3_000_000, 1),
            transaction("income", "check", check("received", dueDate = "1405/10/20"), 12_000_000, 2),
        )
        val inbox = listOf(sms(0, false), sms(1, true), sms(2, null))
        val cards = useCase(transactions, inbox)(today)
        assertEquals(ChequeCounts(near = 1, outgoing = 1, received = 1), cards.cheques)
        assertEquals(SmsCounts(inbox = 3, pending = 2, registered = 1), cards.sms)
        assertEquals(12_000_000L, cards.checkReceivables)
        assertEquals(3_000_000L, cards.checkPayables)
        assertEquals(0L, cards.remainingInstallments)
    }

    @Test
    fun nearUsesDueDateThenCheckDateAndIncludesOverdueButNotClosedChecks() = runBlocking {
        val transactions = listOf(
            transaction("expense", "check", check(null, dueDate = "1405/09/20"), position = 0), // ۴ روز
            transaction("expense", "check", check(null, dueDate = "1405/09/21"), position = 1), // ۵ روز
            transaction("expense", "check", check(null, dueDate = "1405/01/01"), position = 2), // گذشته
            transaction("expense", "check", check(null, dueDate = "", extraJson = """{"date":"1405/09/17"}"""), position = 3),
            transaction("expense", "check", check("cleared", dueDate = "1405/09/17"), position = 4),
            transaction("expense", "check", check(null, dueDate = "نامعتبر"), position = 5),
            transaction("income", "cash", check("bounced", dueDate = "1405/09/17"), position = 6),
        )
        val cards = useCase(transactions)(today)
        assertEquals(3, cards.cheques.near)
        assertEquals(5, cards.cheques.outgoing)
        assertEquals(0, cards.cheques.received)
    }

    /**
     * WebView (مستند): مبلغ گم‌شده `N += amount` را NaN می‌کند و کل «طلب از اشخاص» و «بدهی و اقساط» «۰» نوشته می‌شود
     * (`ReceivablesPayables` با null). اصلاح Native: مبلغ گم‌شده صفر است و بقیهٔ مبالغ جمع می‌شوند.
     */
    @Test
    fun missingAmountsCountAsZeroInsteadOfJavaScriptNaN() = runBlocking {
        val cards = useCase(
            listOf(transaction("income", "check", check("in_bank"), amount = null), transaction("income", "check", check("in_bank"), 900)),
            installments = listOf(installment("pending", 500), installment("overdue", null)),
        )(today)
        assertEquals(900L, cards.checkReceivables)
        assertEquals(0L, cards.checkPayables)
        assertEquals(500L, cards.remainingInstallments)

        val people = ReceivablesPayables.of(summary(personReceivables = 7, personPayables = 3), cards)
        assertEquals(907L, people.receivables)
        assertEquals(503L, people.payablesAndInstallments)
        // ترکیب‌گر هنوز null (NaN) را مثل JS منتقل می‌کند؛ فقط دیگر از این use case null نمی‌آید.
        assertNull(ReceivablesPayables.of(summary(personReceivables = 7, personPayables = 3), cards.copy(checkReceivables = null)).receivables)
    }

    @Test
    fun installmentsSumOnlyPendingAndOverdueAndCombineWithPeople() = runBlocking {
        val cards = useCase(
            listOf(transaction("expense", "check", check("issued"), 400)),
            installments = listOf(installment("pending", 100), installment("overdue", 20), installment("paid", 9_999), installment(null, 1)),
        )(today)
        assertEquals(120L, cards.remainingInstallments)
        val people = ReceivablesPayables.of(summary(personReceivables = 50, personPayables = 5), cards)
        assertEquals(50L, people.receivables)
        assertEquals(5L + 400 + 120, people.payablesAndInstallments)
    }

    @Test
    fun registeredFollowsJavaScriptTruthinessOfStoredValues() {
        assertTrue(HomeExtraFields.isSmsRegistered(sms(0, true)))
        assertFalse(HomeExtraFields.isSmsRegistered(sms(0, false)))
        assertFalse(HomeExtraFields.isSmsRegistered(sms(0, null)))
        assertTrue(HomeExtraFields.isSmsRegistered(sms(0, null, """{"isRegistered":1}""")))
        assertTrue(HomeExtraFields.isSmsRegistered(sms(0, null, """{"isRegistered":"yes"}""")))
        assertFalse(HomeExtraFields.isSmsRegistered(sms(0, null, """{"isRegistered":0}""")))
        assertFalse(HomeExtraFields.isSmsRegistered(sms(0, null, """{"isRegistered":""}""")))
        assertFalse(HomeExtraFields.isSmsRegistered(sms(0, null, """{"isRegistered":null}""")))
        assertFalse(HomeExtraFields.isSmsRegistered(sms(0, null, "{broken")))
        assertEquals("1405/01/02", HomeExtraFields.checkDateFallback(check(null, extraJson = """{"date":"1405/01/02"}""")))
        assertNull(HomeExtraFields.checkDateFallback(check(null, extraJson = """{"date":14050102}""")))
    }

    @Test
    fun onlyChecksAreReadNeverTheWholeTransactionList() = runBlocking {
        val repository = FakeTransactions(listOf(transaction("expense", "check", check("issued"))))
        GetHomeCardsUseCase(repository, FakeSms(emptyList()), FakeInstallments(emptyList()),
            HomeExtraFields::checkDateFallback, HomeExtraFields::isSmsRegistered)(today)
        assertEquals(0, repository.fullLoads)
    }

    private fun summary(personReceivables: Long, personPayables: Long) =
        HomeSummary(0, 0, 0, 0, 0, 0, personReceivables, personPayables)

}
