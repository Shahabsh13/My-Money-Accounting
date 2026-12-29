package com.maymoney.app.fiscal

import com.maymoney.app.data.local.dao.FiscalCloseDao
import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.repository.FiscalYearWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.fiscal.EditFiscalYearsUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * «سال مالی و دوره‌ها» با بستن/بازگشایی (فاز C، C-9 بخش ۲) روی جدول‌های درون‌حافظهٔ `fiscal_years`، `stored_values`، `accounts`
 * (`hesabno:accounts_v5`)، `transactions` و `transaction_legs`: DAOهای جعلی، مخزن و use case واقعی. دادهٔ پایه = سناریوی [scenario] مرجع
 * بند ۶ (`fiscal/fiscal-reference.json`). تراکنش جعلی با شکست همه را برمی‌گرداند. `hesabno:currency = toman` هست و هرگز خوانده/نوشته
 * نمی‌شود. [now] = `__hesabnoNextId()` fixture (۵۰۰۰).
 */
class FiscalCloseTestStore(
    yearsJson: String?,
    activeId: String?,
    val scenario: String = "main",
    now: Long = 5000L,
    theme: String? = null,
) {
    val years = mutableListOf<FiscalYearEntity>()
    val values = linkedMapOf<String, String>()
    val accounts = mutableListOf<AccountEntity>()
    val transactions = mutableListOf<TransactionEntity>()
    val legs = mutableListOf<TransactionLegEntity>()
    var writes = 0
    private var nextRow = 1L

    val base: JsonObject = reference["scenarios"]!!.jsonObject[scenario]!!.jsonObject
    val today: String = base["today"]!!.jsonPrimitive.content

    init {
        yearsJson?.let { raw ->
            (LegacyJson.parseToJsonElement(raw) as JsonArray).forEachIndexed { i, o -> years += FiscalYearJsonMapper.fromJson(o.jsonObject, i).toEntity() }
        }
        activeId?.let { values["hesabno:active_fiscal_year_id"] = it }
        values["hesabno:currency"] = "toman"
        theme?.let { values["hesabno:theme"] = it }
        base["accounts"]!!.jsonArray.forEachIndexed { i, o ->
            accounts += AccountJsonMapper.fromJson(o.jsonObject, i, KEY).toEntity().copy(rowId = nextRow++)
        }
        base["transactions"]!!.jsonArray.forEachIndexed { i, o -> insert(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
    }

    /** درج سند [t] در جای آخر (مثل سندی که کاربر پس از بستن ثبت می‌کند). */
    fun insert(t: Transaction) {
        val row = nextRow++
        transactions += t.copy(position = transactions.size).toEntity().copy(rowId = row)
        legs += t.toLegEntities(row)
    }

    private val fiscalDao = object : FiscalYearDao {
        override suspend fun insertAll(items: List<FiscalYearEntity>) { years += items }
        override suspend fun getAll(): List<FiscalYearEntity> = years.sortedBy { it.position }
        override suspend fun count(): Int = years.size
        override suspend fun deleteAll() { writes++; years.clear() }
    }

    private val storedDao = object : StoredValueDao {
        override suspend fun upsert(value: StoredValueEntity) {
            check(value.storageKey != "hesabno:currency")
            writes++
            values[value.storageKey] = value.rawValue
        }
        override suspend fun upsertAll(values: List<StoredValueEntity>) = values.forEach { upsert(it) }
        override suspend fun get(storageKey: String): StoredValueEntity? {
            check(storageKey != "hesabno:currency")
            return values[storageKey]?.let { StoredValueEntity(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValueEntity> = values.map { StoredValueEntity(it.key, it.value) }
        override suspend fun count(): Int = values.size
        override suspend fun deleteAll() = error("never")
        override suspend fun delete(storageKey: String) = error("never")
    }

    private val closeDao = object : FiscalCloseDao {
        override suspend fun transactions(): List<TransactionEntity> = this@FiscalCloseTestStore.transactions.sortedBy { it.position }
        override suspend fun legs(): List<TransactionLegEntity> = this@FiscalCloseTestStore.legs.toList()
        override suspend fun deleteLegs() { writes++; this@FiscalCloseTestStore.legs.clear() }
        override suspend fun deleteTransactions() { writes++; this@FiscalCloseTestStore.transactions.clear() }
        override suspend fun insertTransaction(item: TransactionEntity): Long {
            val row = nextRow++
            this@FiscalCloseTestStore.transactions += item.copy(rowId = row)
            return row
        }
        override suspend fun insertLegs(items: List<TransactionLegEntity>) { this@FiscalCloseTestStore.legs += items }
        override suspend fun accounts(sourceKey: String): List<AccountEntity> =
            this@FiscalCloseTestStore.accounts.filter { it.sourceKey == sourceKey }.sortedBy { it.position }
        override suspend fun deleteAccounts(sourceKey: String) { writes++; this@FiscalCloseTestStore.accounts.removeAll { it.sourceKey == sourceKey } }
        override suspend fun insertAccounts(items: List<AccountEntity>) { this@FiscalCloseTestStore.accounts += items.map { it.copy(rowId = nextRow++) } }
    }

    private val runner = object : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) {
            val y = years.toList()
            val v = LinkedHashMap(values)
            val a = accounts.toList()
            val t = transactions.toList()
            val l = legs.toList()
            try {
                block()
            } catch (e: Throwable) {
                years.clear(); years += y
                values.clear(); values.putAll(v)
                accounts.clear(); accounts += a
                transactions.clear(); transactions += t
                legs.clear(); legs += l
                throw e
            }
        }
    }

    val repository = FiscalYearWriteRepositoryImpl(fiscalDao, storedDao, runner, Dispatchers.Unconfined, closeDao)
    val useCase = EditFiscalYearsUseCase(repository) { now }

    fun accountList(): List<Account> = accounts.filter { it.sourceKey == KEY }.sortedBy { it.position }.map { it.toDomain() }

    fun transactionList(): List<Transaction> {
        val byRow = legs.groupBy { it.transactionId }
        return transactions.sortedBy { it.position }.map { it.toDomain(byRow[it.rowId].orEmpty()) }
    }

    fun balances(): List<AccountBalance> =
        LedgerBalanceCalculator.balancesForAll(accountList(), transactionList().map { LedgerDocumentMapper.fromTransaction(it) })

    /** ماندهٔ هر سرفصل با نام (نخستین هم‌نام). */
    fun balancesByName(): Map<String, Long> {
        val list = accountList()
        val rows = balances()
        val out = LinkedHashMap<String, Long>()
        list.forEachIndexed { i, a -> a.name?.let { out.putIfAbsent(it, rows[i].balance) } }
        return out
    }

    /** `hesabno:fiscal_years` بازسازی‌شده از جدول (مثل پشتیبان/مهاجرت). */
    fun yearsJson(): JsonArray = JsonArray(years.sortedBy { it.position }.map { FiscalYearJsonMapper.toJson(it.toDomain()) })

    /** `hesabno:transactions` بازسازی‌شده از جدول. */
    fun transactionsJson(): JsonArray = JsonArray(transactionList().map(TransactionJsonMapper::toJson))

    /** `hesabno:accounts_v5` بازسازی‌شده از جدول. */
    fun accountsJson(): JsonArray = JsonArray(accountList().map(AccountJsonMapper::toJson))

    companion object {
        const val KEY = LedgerAccountsSource.ACCOUNTS_KEY

        val reference: JsonObject by lazy {
            LegacyJson.parseToJsonElement(
                FiscalCloseTestStore::class.java.getResourceAsStream("/fiscal/fiscal-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
            ).jsonObject
        }

        val closeFixture: JsonObject by lazy {
            LegacyJson.parseToJsonElement(
                FiscalCloseTestStore::class.java.getResourceAsStream("/fiscal/js-fiscal-close-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
            ).jsonObject
        }

        /** سال‌های مالی و سال فعال سناریوی [scenario] مرجع. */
        fun seedYears(scenario: String = "main"): String = reference["scenarios"]!!.jsonObject[scenario]!!.jsonObject["fiscalYears"].toString()

        fun seedActive(scenario: String = "main"): String? =
            reference["scenarios"]!!.jsonObject[scenario]!!.jsonObject["activeId"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNullSafe() }

        private fun kotlinx.serialization.json.JsonPrimitive.contentOrNullSafe(): String? = if (this is kotlinx.serialization.json.JsonNull) null else content
    }
}
