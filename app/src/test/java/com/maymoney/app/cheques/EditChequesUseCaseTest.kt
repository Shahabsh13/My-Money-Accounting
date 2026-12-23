package com.maymoney.app.cheques

import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.ChequeWriteMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.repository.ChequeWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ChequeWriteOutcome
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.cheques.ChequeWriteRules
import com.maymoney.app.domain.usecase.cheques.EditChequesUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.transactions.JdbcTransactionDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [EditChequesUseCase] + [ChequeWriteRepositoryImpl] روی SQLite واقعی (همان شِمای Room) با اسناد fixture C-4: قفل 143 پیش از هر
 * دکمهٔ وضعیت، تغییر وضعیت در همان ترتیب، سند پرداخت جایگزین در انتهای آرایه با شمارهٔ 134 و کلیدهای پیوند، «لغو ثبت پرداخت با حساب
 * دیگر» و بازگرداندن لغو معامله؛ هیچ سند دیگری تغییر نمی‌کند.
 */
class EditChequesUseCaseTest {
    private val documents: List<Transaction> by lazy {
        val text = javaClass.getResourceAsStream("/cheques/js-cheque-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }

    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    private class FakeAccounts(private val list: List<Account>) : AccountRepository {
        override suspend fun getAll(): List<Account> = list
        override suspend fun getBySource(sourceKey: String): List<Account> = list
        override suspend fun count(): Int = list.size
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
    }

    private fun account(position: Int, group: String, name: String, active: Boolean? = true) =
        Account("hesabno:accounts_v5", position, LegacyId("${100 + position}", true), group, null, name, null, null, active, null, null, null, null, null, null)

    private val accounts = listOf(account(0, "cash", "صندوق"), account(1, "bank", "بانک ملت"), account(2, "bank", "بانک بسته", false), account(3, "expense", "خرید"))

    private fun setup(): Pair<JdbcTransactionDao, EditChequesUseCase> {
        val dao = JdbcTransactionDao(documents)
        val useCase = EditChequesUseCase(
            ChequeWriteRepositoryImpl(dao, DirectRunner, Dispatchers.Unconfined),
            LedgerAccountsSource(FakeAccounts(accounts)),
            clock = { 1_796_977_805_000L },
            timeOfDay = { "12:00:05" },
        )
        return dao to useCase
    }

    private fun json(t: Transaction) = TransactionJsonMapper.toJson(t.copy(position = 0))

    @Test
    fun statusChangeWritesOnlyTheCheque() = runBlocking {
        val (dao, useCase) = setup()
        val outcome = useCase.changeStatus(0, "cleared", "بانک ملت", "1405/09/18")
        assertEquals("چک شماره 100 وصول شد ✓", (outcome as ChequeWriteOutcome.Saved).plan.toast)
        val rows = dao.rows().map { it.toDomain() }
        assertEquals(documents.size, rows.size)
        assertEquals("بانک ملت", rows[0].account)
        assertEquals("cleared", rows[0].check?.status)
        assertEquals("1405/09/18", ChequeWriteMapper.item(rows[0]).settlementDate)
        for (i in 1 until rows.size) assertEquals("row $i", json(documents[i]), json(rows[i]))
    }

    @Test
    fun lockedChequeIsBlockedBeforeAnyStatusButton() = runBlocking {
        val (dao, useCase) = setup()
        val before = dao.rows()
        val outcome = useCase.changeStatus(7, "in_progress", null, null) as ChequeWriteOutcome.Blocked
        assertTrue(outcome.lock)
        assertTrue(outcome.message.startsWith("تغییر وضعیت این چک انجام نشد. پیوست: پرداخت جایگزین شماره #9"))
        assertTrue(useCase.openReturn(7) is EditChequesUseCase.Result.Locked)
        assertTrue(useCase.confirmTarget(6, "1405/09/20") is EditChequesUseCase.Result.Locked)
        assertEquals(before, dao.rows())
    }

    @Test
    fun replacementPaymentIsAppendedWithLinkKeys() = runBlocking {
        val (dao, useCase) = setup()
        val form = useCase.paymentForm(4)!!
        assertEquals(listOf("صندوق", "بانک ملت"), form.accounts.map { it.name })
        assertEquals("بانک ملت", form.defaultAccount)
        assertTrue(useCase.openReturn(4) is EditChequesUseCase.Result.Return)
        val outcome = useCase.savePayment(4, "بانک ملت", "۱۴۰۵/۰۹/۱۸", "2000000", " قسط ", null, null, "1405/09/20")
        assertTrue(outcome is ChequeWriteOutcome.Saved)
        val rows = dao.rows().map { it.toDomain() }
        assertEquals(documents.size + 1, rows.size)
        val payment = rows.last()
        assertEquals(LegacyId("16", true), payment.documentNumber)
        assertEquals("1405/09/18", payment.date)
        assertEquals("۱۲:۰۰:۰۵", payment.time)
        assertEquals("قسط", payment.notes)
        val extra = LegacyJson.parseToJsonElement(payment.extraJson!!).jsonObject
        assertEquals("5", extra["relatedCheckDocNumber"]!!.jsonPrimitive.content)
        assertEquals("3005", extra["relatedCheckId"]!!.jsonPrimitive.content)
        assertEquals("true", extra["isCheckReplacementPayment"]!!.jsonPrimitive.content)
        // پس از پرداخت جزئی چک قفل می‌شود ولی «تسویه یا لغو مانده» (بی قفل) مانده را لغو می‌کند.
        assertTrue(useCase.lock(4) != null)
        assertTrue(useCase.cancelDebt(4, "1405/09/20") is ChequeWriteOutcome.Saved)
        assertEquals(true, dao.rows()[4].toDomain().check?.debtCanceled)
    }

    @Test
    fun cancelResolutionAndResume() = runBlocking {
        val (dao, useCase) = setup()
        assertTrue(useCase.cancelResolution(6) is ChequeWriteOutcome.Saved)
        val cheque = dao.rows()[6].toDomain()
        assertEquals("اسناد پرداختنی", cheque.account)
        assertEquals("bounced", cheque.check?.status)
        assertNull(cheque.check?.linkedBank)
        assertNull(ChequeWriteMapper.item(cheque).record?.resolutionAccount)
        assertEquals(ChequeWriteRules.RESUME_DEBT_CONFIRM, useCase.resumeConfirm(5, fromStatusSheet = true))
        assertNull(useCase.resumeConfirm(5, fromStatusSheet = false))
        assertEquals(ChequeWriteRules.RESUME_CONFIRM, useCase.resumeConfirm(4, fromStatusSheet = false))
        assertTrue(useCase.resume(5) is ChequeWriteOutcome.Saved)
        val resumed = dao.rows()[5].toDomain()
        assertEquals("in_progress", resumed.check?.status)
        assertNull(resumed.check?.debtCanceled)
        assertTrue(useCase.openReturn(0) is EditChequesUseCase.Result.Direct)
    }
}
