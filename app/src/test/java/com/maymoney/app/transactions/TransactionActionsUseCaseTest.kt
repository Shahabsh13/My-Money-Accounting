package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.repository.TransactionWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedCancelOpen
import com.maymoney.app.domain.model.LinkedCancelResult
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionCardLeg
import com.maymoney.app.domain.model.TransactionDeleteResult
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionCardUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * کنش‌های فهرست تراکنش‌ها (فاز C، C-1b) روی SQLite واقعی: «برگرداندن» حذف در همان ترتیب پیشین با `reversedByDocNumber` بازگشته
 * (B41)، لغو سند وابسته از [EditTransactionUseCase] برابر خروجی `cancelLinkedDocument` اسکریپت 201 (فیکسچر `cancels`) و جزئیات
 * کارت بازشده ([GetTransactionCardUseCase]) برای اسناد seed9.
 */
class TransactionActionsUseCaseTest {
    private val seed by lazy { json("/transactions/seed9-list.json") }
    private val seedTransactions by lazy { seed["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) } }
    private val accounts by lazy { seed["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) } }
    private val cancels by lazy { json("/transactions/js-linked-documents-fixtures.json")["cancels"]!!.jsonObject }

    private fun json(path: String): JsonObject {
        val text = javaClass.getResourceAsStream(path)!!.bufferedReader(Charsets.UTF_8).readText()
        return LegacyJson.parseToJsonElement(text).jsonObject
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private fun useCase(dao: JdbcTransactionDao) =
        EditTransactionUseCase(TransactionWriteRepositoryImpl(dao), LedgerAccountsSource(FakeAccounts(accounts)), TransactionExtraFields::references) { "09:05:07" }

    private fun card(dao: JdbcTransactionDao) = GetTransactionCardUseCase(
        TransactionWriteRepositoryImpl(dao),
        TransactionExtraFields::references,
        { json -> LedgerDocumentMapper.legsFromJson(json).map { TransactionCardLeg(it.account, it.amount) } },
    )

    /** همهٔ سطرها بی rowId (برای مقایسهٔ پیش و پس). */
    private fun JdbcTransactionDao.snapshot() = rows().map { it.copy(rowId = 0) }

    @Test
    fun undoRestoresTheDeletedDocumentAtItsOwnPositionWithItsCorrectionLink() = runBlocking {
        // سند ۷ (ترتیب ۶) به سند ۱۲ اشاره دارد (`reversedByDocNumber`)؛ حذف ۱۲ آن را پاک می‌کند و «برگرداندن» برش می‌گرداند.
        val data: List<Transaction> = seedTransactions.mapIndexed { i, t -> if (i == 6) t.copy(reversedByDocNumber = LegacyId("12", true)) else t }
        val dao = JdbcTransactionDao(data)
        val edit = useCase(dao)
        val before = dao.snapshot()
        val undo = edit.snapshot(11)!!
        assertEquals(11, undo.deleted.position)
        assertEquals(listOf(6), undo.previous.map { it.position })
        assertEquals(TransactionDeleteResult.Deleted(LegacyId("12", true)), edit.delete(11))
        assertEquals(12, dao.rows().size)
        assertNull(dao.rows()[6].reversedByDocNumber)
        edit.restore(undo)
        // B41: WebView `[se, ...Se]` سند را در ابتدا می‌گذارد و پیوند پاک‌شده را برنمی‌گرداند؛ Native همان آرایهٔ پیش از حذف است.
        assertEquals(before, dao.snapshot())
        assertEquals((0..12).toList(), dao.rows().map { it.position })
    }

    @Test
    fun undoOfTheFirstAndLastDocumentKeepsOrder() = runBlocking {
        val dao = JdbcTransactionDao(seedTransactions)
        val edit = useCase(dao)
        val before = dao.snapshot()
        for (position in listOf(0, 12, 6)) {
            val undo = edit.snapshot(position)!!
            assertTrue(edit.delete(position) is TransactionDeleteResult.Deleted)
            edit.restore(undo)
            assertEquals("position $position", before, dao.snapshot())
        }
        assertNull(edit.snapshot(99))
    }

    @Test
    fun cancelMatchesCancelLinkedDocumentOnSqlite() = runBlocking {
        val documents = cancels["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
        val results = cancels["results"]!!.jsonArray
        var cancelled = 0
        results.forEachIndexed { index, element ->
            val r = element.jsonObject
            val dao = JdbcTransactionDao(documents)
            val edit = useCase(dao)
            val open = edit.cancelOpen(index)
            val ok = r["ok"]!!.jsonPrimitive.boolean
            val result = edit.cancel(index)
            if (!ok) {
                assertTrue("blocked #$index", result is LinkedCancelResult.Blocked)
                assertEquals(EditTransactionUseCase.CANCEL_FAILED, (result as LinkedCancelResult.Blocked).message)
                assertEquals("unchanged #$index", documents.size, dao.rows().size)
                assertFalse("dialog #$index", open is LinkedCancelOpen.Dialog)
                return@forEachIndexed
            }
            cancelled++
            assertTrue("dialog #$index", open is LinkedCancelOpen.Dialog)
            assertEquals(r["dialog"]!!.jsonObject["title"]!!.jsonPrimitive.content, (open as LinkedCancelOpen.Dialog).dialog.title)
            assertTrue("cancelled #$index", result is LinkedCancelResult.Cancelled)
            val expected = r["after"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.toJson(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
            val actual = dao.rows().map { TransactionJsonMapper.toJson(it.toDomain()) }
            assertEquals("after #$index", expected, actual)
        }
        assertTrue(cancelled >= 6)
        // سند وابسته‌ای که خودش پیوست دارد (سند میانی ۱۲ ← پیوست ۱۳) فقط پنجرهٔ قفل را نشان می‌دهد؛ سند آزاد وابسته نیست.
        val dao = JdbcTransactionDao(documents)
        assertTrue(useCase(dao).cancelOpen(11) is LinkedCancelOpen.Locked)
        assertEquals(LinkedCancelOpen.NotDependent, useCase(dao).cancelOpen(13))
        assertEquals(LinkedCancelOpen.Missing, useCase(dao).cancelOpen(99))
    }

    @Test
    fun cardDetailsFollowR9And201() = runBlocking {
        val dao = JdbcTransactionDao(seedTransactions)
        val cards = card(dao)
        // قبض برق #۷: نقدی (صندوق)، کارمزد، «اصلاحی / برگشت وجه»، پنجرهٔ حذف با مبلغ + کارمزد.
        val bill = cards(6)!!
        assertEquals("cash", bill.method)
        assertEquals(5_000L, bill.feeAmount)
        assertEquals(1_205_000L, bill.amountWithFee)
        assertEquals("قبض برق", bill.title)
        assertTrue(bill.refundable)
        assertFalse(bill.locked)
        assertFalse(bill.dependent)
        // تاکسی #۴: اصلاح‌شده در #۵ (قفل 201)، اصلاحیه #۵: وابسته با «لغو اصلاحی» و عطف به ترتیب ۳.
        val corrected = cards(3)!!
        assertTrue(corrected.locked)
        assertEquals("5", corrected.correctedBy)
        assertEquals(4, corrected.correctedPosition)
        assertFalse(corrected.correctedIsRefund)
        val reversal = cards(4)!!
        assertTrue(reversal.isReversal)
        assertTrue(reversal.dependent)
        assertEquals("لغو اصلاحی", reversal.cancelLabel)
        assertEquals("4", reversal.reversalOf)
        assertEquals(3, reversal.reversalParentPosition)
        // چک اجاره #۱۰: روش چک و شیء چک.
        val check = cards(9)!!
        assertEquals("check", check.method)
        assertTrue(check.check != null)
        assertFalse(check.refundable)
        assertNull(cards(99))
    }
}
