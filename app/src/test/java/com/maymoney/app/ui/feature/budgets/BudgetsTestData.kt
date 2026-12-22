package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.BudgetPageMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BudgetRecord
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BudgetPageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.budgets.GetBudgetPageUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** دادهٔ مرجع ۵k (`budgets/budgets-reference.json`) با مخزن‌های جعلی فقط-خواندنی که هر نوشتن را می‌شمارند. */
object BudgetsTestData {
    val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            BudgetsTestData::class.java.getResourceAsStream("/budgets/budgets-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    val today: String get() = fixture["today"]!!.jsonPrimitive.content

    /** [view] یکی از `budget` (۶ کارت، ریال) یا `budget-empty` (بدون کارت). */
    class Repo(private val view: String) : BudgetPageRepository {
        var budgetReads = 0
        var documentReads = 0
        override suspend fun getBudgets(): List<BudgetRecord> {
            budgetReads++
            return fixture[view]!!.jsonObject["budgets"]!!.jsonArray
                .mapIndexed { i, o -> BudgetPageMapper.record(BudgetJsonMapper.fromJson(o.jsonObject, i)) }
        }
        override suspend fun getMonthDocuments(monthPrefix: String): List<LedgerDocument> {
            documentReads++
            return fixture["transactions"]!!.jsonArray
                .mapIndexed { i, o -> LedgerDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
                .filter { (it.date ?: "") >= monthPrefix && (it.date ?: "") <= monthPrefix + "\uFFFF" }
        }
    }

    class Accounts : AccountRepository {
        private val items: List<Account> by lazy {
            fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
        }
        var writes = 0
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) { writes++ }
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    /** رسید برگشت وجه بی‌گروه دادهٔ بودجه سند اصلی هزینه‌ای دارد؛ نتیجه با یا بی جست‌وجو یکی است. */
    object NoRefundLedger : com.maymoney.app.domain.repository.LedgerRepository {
        override suspend fun balanceAggregates(): com.maymoney.app.domain.model.LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): com.maymoney.app.domain.model.LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? = null
    }

    data class Fixture(val vm: BudgetsViewModel, val repo: Repo, val accounts: Accounts, val stored: Stored)

    fun viewModel(theme: String? = null, view: String = "budget", currency: String = "rial"): Fixture {
        val values = mutableMapOf("hesabno:currency" to currency)
        if (theme != null) values["hesabno:theme"] = theme
        val stored = Stored(values)
        val repo = Repo(view)
        val accounts = Accounts()
        val vm = BudgetsViewModel(GetBudgetPageUseCase(repo, LedgerAccountsSource(accounts), NoRefundLedger), stored, today = { today })
        return Fixture(vm, repo, accounts, stored)
    }
}
