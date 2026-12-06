package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.AccountDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** مخزن باید جایگزینی را داخل تراکنش انجام دهد و ترتیب اصلی را برگرداند (DAO جعلی، بدون Android). */
class AccountRepositoryImplTest {

    private class FakeAccountDao : AccountDao {
        val rows = mutableListOf<AccountEntity>()
        override suspend fun insertAll(items: List<AccountEntity>) { rows += items }
        override suspend fun getAll(): List<AccountEntity> = rows.sortedWith(compareBy({ it.sourceKey }, { it.position }))
        override suspend fun count(): Int = rows.size
        override suspend fun deleteAll() { rows.clear() }
        override suspend fun getBySource(sourceKey: String): List<AccountEntity> =
            rows.filter { it.sourceKey == sourceKey }.sortedBy { it.position }
    }

    private class CountingRunner : TransactionRunner {
        var calls = 0
        override suspend fun inTransaction(block: suspend () -> Unit) { calls += 1; block() }
    }

    private fun account(position: Int, name: String, source: String = "hesabno:accounts_v5") = Account(
        sourceKey = source, position = position, id = LegacyId(position.toString(), true), group = "bank",
        code = null, name = name, picture = null, parentId = null, active = true, pinned = null,
        system = null, locked = null, initialBalance = 0, nature = null, extraJson = null,
    )

    @Test
    fun replaceAllSwapsContentInsideOneTransactionAndKeepsOrder() = runBlocking {
        val dao = FakeAccountDao()
        val runner = CountingRunner()
        val repository = AccountRepositoryImpl(dao, runner)

        repository.replaceAll(listOf(account(0, "قدیمی")))
        repository.replaceAll(listOf(account(1, "ملی"), account(0, "ملت"), account(0, "کهنه", "hesabno:accounts")))

        assertEquals(2, runner.calls)
        assertEquals(3, repository.count())
        assertEquals(listOf("کهنه", "ملت", "ملی"), repository.getAll().map { it.name })
        assertEquals(listOf("ملت", "ملی"), repository.getBySource("hesabno:accounts_v5").map { it.name })
    }
}
