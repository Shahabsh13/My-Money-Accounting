package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.TransactionWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDeleteResult
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionEditOpen
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ویرایش و حذف سند (فاز C، C-1) روی SQLite واقعی با دادهٔ seed9: سند ساده باز، ویرایش در همان ترتیب و حذف با جابه‌جایی ترتیب
 * بقیه؛ سند دارای اصلاحیه (سند ۴ ← ۵) قفل 201 دارد و نه باز می‌شود نه حذف؛ اصلاحیه و چک هنوز فرم Native ندارند.
 */
class EditTransactionUseCaseTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/transactions/seed9-list.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val transactions by lazy { fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) } }
    private val accounts by lazy { fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) } }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private fun useCase(dao: JdbcTransactionDao) =
        EditTransactionUseCase(TransactionWriteRepositoryImpl(dao), LedgerAccountsSource(FakeAccounts(accounts)), TransactionExtraFields::references) { "09:05:07" }

    @Test
    fun simpleDocumentOpensSavesInPlaceAndDeletes() = runBlocking {
        val dao = JdbcTransactionDao(transactions)
        val edit = useCase(dao)
        val open = edit.open(1) as TransactionEditOpen.Editable
        assertEquals("خوراک", open.prefill.party?.name)
        assertEquals("ملت", open.prefill.wallet?.name)
        assertEquals(350_000L, open.prefill.amount)
        assertEquals("2", open.prefill.documentKey?.text)

        val invalid = edit.update(1, open.transaction, TransactionDraft("expense", "1405/09/15", 0, open.prefill.party, open.prefill.wallet, "", false, 0), "1405/09/17")
        assertTrue(invalid is AddTransactionResult.Invalid)
        assertEquals(350_000L, dao.rows()[1].amount)

        val saved = edit.update(
            1, open.transaction, TransactionDraft("expense", "1405/09/15", 400_000, open.prefill.party, open.prefill.wallet, "ناهار اداره", true, 3_000),
            "1405/09/17",
        )
        assertTrue(saved is AddTransactionResult.Saved)
        val rows = dao.rows()
        assertEquals(13, rows.size)
        val row = rows[1]
        assertEquals(1, row.position)
        assertEquals("2", row.jsId)
        assertEquals("2", row.documentNumber)
        assertEquals(400_000L, row.amount)
        assertEquals("ناهار اداره", row.title)
        assertEquals("خوراک", row.category)
        assertEquals(3_000L, row.feeAmount)
        assertEquals("هزینه کارمزد و بهره", row.feeAccount)

        val deleted = edit.delete(1)
        assertEquals(TransactionDeleteResult.Deleted(LegacyId("2", true)), deleted)
        val after = dao.rows()
        assertEquals(12, after.size)
        assertEquals((0..11).toList(), after.map { it.position })
        assertEquals(transactions.map { it.id?.text }.filter { it != "2" }, after.map { it.jsId })
    }

    @Test
    fun correctedDocumentIsLockedCorrectionsOpenAndChecksAreNotYetNative() = runBlocking {
        val dao = JdbcTransactionDao(transactions)
        val edit = useCase(dao)
        val locked = edit.open(3) as TransactionEditOpen.Locked
        assertEquals("این سند، سند پیوست دارد", locked.notice.title)
        assertEquals(listOf("سند اصلاحی #5"), locked.notice.lines)
        assertTrue(edit.delete(3) is TransactionDeleteResult.Locked)
        assertEquals(13, dao.rows().size)
        // C-2: سند اصلاحی با فرم «ثبت سند اصلاحی» ویرایش می‌شود (پیش‌تر Unsupported("reversal")).
        val correction = edit.open(4) as TransactionEditOpen.Editable
        assertEquals(true, correction.transaction.isReversal)
        assertEquals(TransactionEditOpen.Unsupported("check"), edit.open(9))
        assertEquals(TransactionEditOpen.Missing, edit.open(99))
    }

    @Test
    fun deletingClearsReversedByDocNumberThatPointsAtTheDeletedDocument() = runBlocking {
        // سند ۷ (ترتیب ۶) `reversedByDocNumber: 12` دارد ولی سند ۱۲ هیچ کلید مرجعی ندارد، پس قفل نیست؛ حذف ۱۲ آن را پاک می‌کند (`oe`).
        val data: List<Transaction> = transactions.mapIndexed { i, t -> if (i == 6) t.copy(reversedByDocNumber = LegacyId("12", true)) else t }
        val dao = JdbcTransactionDao(data)
        val edit = useCase(dao)
        assertTrue(edit.open(11) is TransactionEditOpen.Editable)
        assertEquals(TransactionDeleteResult.Deleted(LegacyId("12", true)), edit.delete(11))
        val rows = dao.rows()
        assertEquals(12, rows.size)
        assertNull(rows[6].reversedByDocNumber)
        // سند ۴ همچنان به اصلاحیهٔ ۵ اشاره می‌کند (فقط مقدار برابر پاک می‌شود).
        assertEquals("5", rows[3].reversedByDocNumber)
    }
}
