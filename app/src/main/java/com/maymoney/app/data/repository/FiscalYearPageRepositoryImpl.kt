package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.repository.FiscalYearPageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی صفحهٔ «سال مالی و دوره‌ها» (بند ۶): `fiscal_years`، دو کلید `stored_values` و شمار `transactions`.
 * فقط `getAll`/`get`/`count` صدا زده می‌شود؛ هیچ نوشتنی (نه دورهٔ پیش‌فرض `vS`، نه `hesabno:active_fiscal_year_id`) و هیچ
 * خواندن `hesabno:currency` نیست.
 */
class FiscalYearPageRepositoryImpl(
    private val fiscalYearDao: FiscalYearDao,
    private val storedValueDao: StoredValueDao,
    private val transactionDao: TransactionDao,
) : FiscalYearPageRepository {
    override suspend fun getPeriods(): List<FiscalPeriodRecord> = withContext(Dispatchers.IO) {
        fiscalYearDao.getAll().map { FiscalYearPageMapper.record(it.toDomain()) }
    }

    override suspend fun getActiveFiscalYearId(): String? = withContext(Dispatchers.IO) { storedValueDao.get(KEY_ACTIVE)?.rawValue }

    override suspend fun getNumberFormat(): String? = withContext(Dispatchers.IO) {
        storedValueDao.get(KEY_NUM_FORMAT)?.rawValue?.takeIf { it.isNotEmpty() } ?: storedValueDao.get(KEY_NUMBER_FORMAT)?.rawValue
    }

    override suspend fun getDocumentCount(): Int = withContext(Dispatchers.IO) { transactionDao.count() }

    companion object {
        const val KEY_ACTIVE = "hesabno:active_fiscal_year_id"
        const val KEY_NUM_FORMAT = "hesabno:numFormat"
        const val KEY_NUMBER_FORMAT = "hesabno:number_format"
    }
}
