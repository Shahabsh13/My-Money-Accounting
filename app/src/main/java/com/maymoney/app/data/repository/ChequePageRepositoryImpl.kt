package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.mapper.ChequeRecordMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.domain.model.ChequeRecord
import com.maymoney.app.domain.model.ChequeReplacementPayment
import com.maymoney.app.domain.repository.ChequePageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی صفحهٔ «مدیریت چک‌ها» از جدول `transactions`: فقط سطرهای `hasCheck = 1` و سطرهایی که کلید
 * `isCheckReplacementPayment` دارند (هرگز کل جدول). ردیف‌های سند مرکب لازم نیستند و خوانده نمی‌شوند.
 */
class ChequePageRepositoryImpl(private val dao: TransactionDao) : ChequePageRepository {
    override suspend fun getChequeRecords(): List<ChequeRecord> = withContext(Dispatchers.IO) {
        dao.getWithEmbeddedCheck().mapNotNull { ChequeRecordMapper.record(it.toDomain()) }
    }

    override suspend fun getReplacementPayments(): List<ChequeReplacementPayment> = withContext(Dispatchers.IO) {
        dao.getCheckReplacementCandidates().mapNotNull { ChequeRecordMapper.replacement(it.toDomain()) }
    }
}
