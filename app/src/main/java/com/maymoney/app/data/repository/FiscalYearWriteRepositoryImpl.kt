package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.FiscalYearWriteMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.domain.model.FiscalNewPeriodPlan
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.repository.FiscalYearWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن Room دوره‌های مالی (فاز C، C-9) فقط در `maymoney_native.db`: جدول `fiscal_years` (جایگزینی کامل به ترتیب آرایه، مثل `Qh`)
 * و `hesabno:active_fiscal_year_id` در `stored_values` (`B2`)، هر دو در یک تراکنش. هرگز `kv_store` و هرگز `hesabno:currency`.
 */
class FiscalYearWriteRepositoryImpl(
    private val fiscalYearDao: FiscalYearDao,
    private val storedValueDao: StoredValueDao,
    private val runner: TransactionRunner,
    /** آزمون‌های ViewModel همان dispatcher اصلی را می‌دهند تا نوشتن هم‌گام بماند. */
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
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

    companion object {
        const val KEY_ACTIVE = "hesabno:active_fiscal_year_id"
    }
}
