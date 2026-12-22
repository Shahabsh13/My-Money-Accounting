package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.budgets.BudgetWriteRulesTest
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.BudgetPageMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.BudgetWriteRepositoryImpl
import com.maymoney.app.domain.model.BudgetRecord
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.repository.BudgetPageRepository
import com.maymoney.app.domain.usecase.budgets.EditBudgetUseCase
import com.maymoney.app.domain.usecase.budgets.GetBudgetPageUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * فاز C (C-6): دادهٔ مرجع ۵k (`budgets/budgets-reference.json`، امروز ۱۴۰۵/۰۹/۲۰) با نوشتن واقعی: [BudgetWriteRepositoryImpl] روی
 * DAO درون‌حافظهٔ [BudgetWriteRulesTest.FakeBudgetDao] که صفحه هم از همان می‌خواند؛ درآمد مدل ۵۰-۳۰-۲۰ = جمع اسناد درآمد fixture.
 */
object BudgetActionsTestData {
    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    /** صفحه از همان DAO می‌خواند که نوشتن‌ها را می‌گیرد. */
    class PageRepo(private val dao: BudgetWriteRulesTest.FakeBudgetDao) : BudgetPageRepository {
        override suspend fun getBudgets(): List<BudgetRecord> = dao.getAll().map { BudgetPageMapper.record(it) }
        override suspend fun getMonthDocuments(monthPrefix: String): List<LedgerDocument> =
            BudgetsTestData.fixture["transactions"]!!.jsonArray
                .mapIndexed { i, o -> LedgerDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
                .filter { (it.date ?: "") >= monthPrefix && (it.date ?: "") <= monthPrefix + "\uFFFF" }
    }

    /**
     * B58: درآمد آذر ۱۴۰۵ (ماه امروز fixture) با تفکیک‌گر صفحه، جدا از قاعدهٔ تولید: `Cs(t).income` مثبت هر سند ماه.
     */
    val monthIncome: Long by lazy {
        val accounts = BudgetsTestData.fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
        val splitter = com.maymoney.app.domain.usecase.ledger.TransactionSplitter(accounts)
        BudgetsTestData.fixture["transactions"]!!.jsonArray
            .mapIndexed { i, o -> LedgerDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
            .filter { (it.date ?: "").startsWith("1405/09") }
            .sumOf { maxOf(0L, splitter.split(it, false) { null }.income) }
    }

    /** جمع `amount` اسناد درآمد fixture همهٔ زمان‌ها (`a.filter(type === "income")`، پایهٔ WebView). */
    val incomeTotal: Long by lazy {
        BudgetsTestData.fixture["transactions"]!!.jsonArray.map { it.jsonObject }
            .filter { it["type"]?.jsonPrimitive?.content == "income" }
            .sumOf { it["amount"]?.jsonPrimitive?.longOrNull ?: 0L }
    }

    val pickerAccounts: List<PickerAccount> by lazy {
        BudgetsTestData.fixture["accounts"]!!.jsonArray.mapIndexed { i, o ->
            val account = AccountJsonMapper.fromJson(o.jsonObject, i)
            PickerAccount(account, AccountExtraFields.isExplicitRoot(account), AccountExtraFields.description(account), null)
        }
    }

    data class Fixture(
        val vm: BudgetsViewModel,
        val dao: BudgetWriteRulesTest.FakeBudgetDao,
        val stored: BudgetsTestData.Stored,
        val accounts: BudgetsTestData.Accounts,
    ) {
        fun titles(): List<String?> = kotlinx.coroutines.runBlocking { dao.getAll().map { it.toDomain().title } }
    }

    fun viewModel(theme: String? = null, view: String = "budget"): Fixture {
        val values = mutableMapOf("hesabno:currency" to "rial")
        if (theme != null) values["hesabno:theme"] = theme
        val stored = BudgetsTestData.Stored(values)
        val budgets = BudgetsTestData.fixture[view]!!.jsonObject["budgets"]!!.jsonArray
            .mapIndexed { i, o -> BudgetJsonMapper.fromJson(o.jsonObject, i).toEntity().copy(rowId = i + 1L) }
        val dao = BudgetWriteRulesTest.FakeBudgetDao(budgets)
        val accounts = BudgetsTestData.Accounts()
        val vm = BudgetsViewModel(
            GetBudgetPageUseCase(PageRepo(dao), LedgerAccountsSource(accounts), BudgetsTestData.NoRefundLedger),
            stored,
            { BudgetsTestData.today },
            editBudget = EditBudgetUseCase(BudgetWriteRepositoryImpl(dao, DirectRunner, kotlinx.coroutines.Dispatchers.Main)) { 1_765_000_000_000L },
            pickerAccounts = { pickerAccounts },
        )
        return Fixture(vm, dao, stored, accounts)
    }
}
