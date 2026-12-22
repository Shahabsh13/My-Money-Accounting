package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.accounts.AccountWriteRulesTest
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.AccountWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.accounts.EditAccountsUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * پایگاه درون‌حافظهٔ آزمون‌های C-3: سرفصل‌های `accounts/accounts-page-reference.json` در [AccountWriteRulesTest.FakeAccountWriteDao]
 * که هم انتخابگر/صفحه ([GetPickerAccountsUseCase]) و هم نوشتن ([EditAccountsUseCase] روی [AccountWriteRepositoryImpl] واقعی)
 * از آن می‌خوانند، تا پس از هر نوشتن صفحه همان داده را ببیند.
 */
class AccountActionsTestStore(used: List<String> = emptyList(), private val theme: String? = null) {
    private val key = "hesabno:accounts_v5"

    val dao: AccountWriteRulesTest.FakeAccountWriteDao by lazy {
        val text = javaClass.getResourceAsStream("/accounts/accounts-page-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        val accounts = LegacyJson.parseToJsonElement(text).jsonObject["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i, key) }
        AccountWriteRulesTest.FakeAccountWriteDao(accounts.mapIndexed { i, a -> a.toEntity().copy(rowId = i + 1L) }, used)
    }

    fun accounts(): List<Account> = runBlocking { dao.getBySource(key) }.map { it.toDomain() }

    private inner class Accounts : AccountRepository {
        override suspend fun getAll() = accounts()
        override suspend fun replaceAll(items: List<Account>) = error("no replaceAll")
        override suspend fun count() = accounts().size
        override suspend fun getBySource(sourceKey: String) = accounts().filter { it.sourceKey == sourceKey }
    }

    private object NoLogos : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    inner class Stored : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = if (storageKey == "hesabno:theme" && theme != null) StoredValue(storageKey, theme) else null
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) { writes++ }
    }

    val stored = Stored()

    fun viewModel(): AccountsViewModel = AccountsViewModel(
        GetPickerAccountsUseCase(LedgerAccountsSource(Accounts()), NoLogos, AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName),
        stored,
        EditAccountsUseCase(AccountWriteRepositoryImpl(dao, DirectRunner, Dispatchers.Unconfined), { 1_700_000_000_000L }),
        NoLogos,
    )
}
