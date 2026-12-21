package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.TransactionListRepositoryImpl
import com.maymoney.app.data.repository.TransactionWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.TransactionListRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ثبت سند ساده (۵د، آزمایشی) روی SQLite واقعی با دادهٔ seed9: فرم ناقص هیچ نمی‌نویسد؛ فرم کامل یک سند با شمارهٔ ۱۴
 * (همان «سند #۱۴» WebView) مثل `[L, ...se]` در **ابتدای** جدول (ترتیب ۰، بقیه یکی جلوتر؛ اصلاح C-1 — ۵د آن را به انتها
 * می‌افزود) اضافه می‌کند که بلافاصله در فهرست تراکنش‌ها دیده می‌شود.
 */
class AddTransactionUseCaseTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/transactions/seed9-list.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    @Test
    fun invalidDraftWritesNothingAndValidDraftPrependsDocumentFourteen() = runBlocking {
        val transactions = fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
        val accounts = fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
        val dao = JdbcTransactionDao(transactions)
        val list = TransactionListRepositoryImpl(dao)
        val useCase = AddTransactionUseCase(list, LedgerAccountsSource(FakeAccounts(accounts)), TransactionWriteRepositoryImpl(dao), { 1796682320297 }, { "09:05:07" })
        assertEquals(14L, useCase.nextDocumentNumber())

        val bank = accounts.first { it.name == "ملت" }
        val food = accounts.first { it.name == "خوراک" }
        val invalid = useCase.submit(TransactionDraft("expense", "1405/09/17", 0, null, bank, "", false, 0), "1405/09/17")
        assertTrue(invalid is AddTransactionResult.Invalid)
        assertEquals(13, dao.count())

        val saved = useCase.submit(TransactionDraft("expense", "1405/09/17", 250_000, food, bank, "نان سنگک", false, 0), "1405/09/17")
        assertTrue(saved is AddTransactionResult.Saved)
        assertEquals(14, dao.count())
        val keys = list.getListKeys()
        val added = keys.first()
        assertEquals(0, added.position)
        // سند پیشین ترتیب ۰ اکنون ترتیب ۱ است (هیچ سندی گم یا تکرار نشد).
        assertEquals((0..13).toList(), keys.map { it.position })
        assertEquals("14", added.documentNumber?.text)
        assertEquals(250_000L, added.amount)
        assertEquals(15L, useCase.nextDocumentNumber())
        // در فهرست، اولین سند روز ۱۷ آذر (بزرگ‌ترین شمارهٔ سند) است.
        val entries = TransactionListRules.entries(keys)
        assertEquals(TransactionListEntry.Item(0), entries[1])
        assertEquals(1, list.searchPositions("نان سنگک", "نان سنگک", TodayTransactionRules.digits("نان سنگک")).size)
        // تعداد کل اسناد فهرست ۱۴ می‌شود.
        assertEquals(14, keys.count { TransactionListRules.matches(it, TransactionListFilter.All) })
    }
}
