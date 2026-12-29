package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.FiscalCloseDao
import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.FiscalCloseMapper
import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.FiscalYearWriteMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.domain.model.FiscalCloseSnapshot
import com.maymoney.app.domain.model.FiscalClosePlan
import com.maymoney.app.domain.model.FiscalNewPeriodPlan
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalReopenPlan
import com.maymoney.app.domain.model.FiscalYearWrite
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.repository.FiscalYearWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن Room دوره‌های مالی (فاز C، C-9) فقط در `maymoney_native.db`: جدول `fiscal_years` (جایگزینی کامل به ترتیب آرایه، مثل `Qh`)
 * و `hesabno:active_fiscal_year_id` در `stored_values` (`B2`)، هر دو در یک تراکنش. بخش ۲ (بستن/بازگشایی، [closeDao]): سرفصل‌های
 * `hesabno:accounts_v5` (`onUpdateAccounts`) و اسناد `transactions`/`transaction_legs` (`onUpdateTransactions`) هم در همان تراکنش. هرگز
 * `kv_store` و هرگز `hesabno:currency`.
 */
class FiscalYearWriteRepositoryImpl(
    private val fiscalYearDao: FiscalYearDao,
    private val storedValueDao: StoredValueDao,
    private val runner: TransactionRunner,
    /** آزمون‌های ViewModel همان dispatcher اصلی را می‌دهند تا نوشتن هم‌گام بماند. */
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val closeDao: FiscalCloseDao? = null,
    private val accountsKey: String = LedgerAccountsSource.ACCOUNTS_KEY,
    /** B155: پیوند اسناد بازگشایی‌شده به سرفصل با شناسه (null در آزمون‌های JVM). */
    private val linker: com.maymoney.app.data.local.db.AccountLinker? = null,
) : FiscalYearWriteRepository {
    override suspend fun periods(): List<FiscalPeriodRecord> = withContext(ioDispatcher) {
        fiscalYearDao.getAll().map { FiscalYearPageMapper.record(it.toDomain()) }
    }

    override suspend fun addPeriod(plan: FiscalNewPeriodPlan) = withContext(ioDispatcher) {
        val rows = plan.periods.mapIndexed { i, year -> FiscalYearWriteMapper.entity(year, i, if (i == 0) plan.closingNotes else null) }
        runner.inTransaction {
            fiscalYearDao.deleteAll()
            fiscalYearDao.insertAll(rows)
            storedValueDao.upsert(StoredValueEntity(KEY_ACTIVE, plan.activeId))
        }
    }

    override suspend fun closeSnapshot(): FiscalCloseSnapshot = withContext(ioDispatcher) {
        val dao = requireNotNull(closeDao) { "fiscal close needs FiscalCloseDao" }
        val years = fiscalYearDao.getAll().map { it.toDomain() }
        val periods = years.map { FiscalYearPageMapper.record(it) }
        val legs = dao.legs().groupBy { it.transactionId }
        val transactions = dao.transactions().map { it.toDomain(legs[it.rowId].orEmpty()) }
        val accounts = dao.accounts(accountsKey).map { it.toDomain() }
        val balances = LedgerBalanceCalculator.balancesForAll(accounts, transactions.map { LedgerDocumentMapper.fromTransaction(it) })
        FiscalCloseSnapshot(
            periods = periods,
            activeIdRaw = storedValueDao.get(KEY_ACTIVE)?.rawValue,
            accounts = accounts,
            transactions = transactions,
            archives = periods.filter { it.isClosed }.associate { it.year.position to FiscalCloseMapper.archive(it.year) },
            balances = balances,
            explicitRoots = accounts.indices.filter { AccountExtraFields.isExplicitRoot(accounts[it]) }.toSet(),
        )
    }

    override suspend fun applyClose(plan: FiscalClosePlan) = withContext(ioDispatcher) {
        val dao = requireNotNull(closeDao) { "fiscal close needs FiscalCloseDao" }
        val rows = rows(plan.periods)
        runner.inTransaction {
            fiscalYearDao.deleteAll()
            fiscalYearDao.insertAll(rows)
            storedValueDao.upsert(StoredValueEntity(KEY_ACTIVE, plan.activeId))
            replaceAccounts(dao, plan.accounts)
            dao.deleteLegs()
            dao.deleteTransactions()
        }
    }

    override suspend fun applyReopen(plan: FiscalReopenPlan) = withContext(ioDispatcher) {
        val dao = requireNotNull(closeDao) { "fiscal reopen needs FiscalCloseDao" }
        val rows = rows(plan.periods)
        runner.inTransaction {
            fiscalYearDao.deleteAll()
            fiscalYearDao.insertAll(rows)
            storedValueDao.upsert(StoredValueEntity(KEY_ACTIVE, plan.activeId))
            replaceAccounts(dao, plan.accounts)
            dao.deleteLegs()
            dao.deleteTransactions()
            for (t in plan.transactions) {
                val rowId = dao.insertTransaction(t.toEntity())
                val legs = t.toLegEntities(rowId)
                if (legs.isNotEmpty()) dao.insertLegs(legs)
            }
            linker?.relinkAll()
        }
    }

    private fun rows(periods: List<FiscalYearWrite>) =
        periods.mapIndexed { i, w -> FiscalCloseMapper.entity(w.copy(year = w.year.copy(position = i))) }

    private suspend fun replaceAccounts(dao: FiscalCloseDao, accounts: List<Account>) {
        dao.deleteAccounts(accountsKey)
        dao.insertAccounts(accounts.mapIndexed { i, a -> a.copy(position = i, sourceKey = accountsKey).toEntity() })
    }

    companion object {
        const val KEY_ACTIVE = "hesabno:active_fiscal_year_id"
    }
}
