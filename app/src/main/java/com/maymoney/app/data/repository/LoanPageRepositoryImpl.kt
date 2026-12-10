package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.InstallmentDao
import com.maymoney.app.data.local.dao.LoanDao
import com.maymoney.app.data.mapper.LoanPageMapper
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.repository.LoanPageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی جدول‌های `loans` و `installments` برای صفحهٔ «وام‌ها و تسهیلات» (۵j). هیچ متد نوشتنی DAO صدا
 * زده نمی‌شود؛ دیتابیس روی `Dispatchers.IO`.
 */
class LoanPageRepositoryImpl(
    private val loans: LoanDao,
    private val installments: InstallmentDao,
) : LoanPageRepository {
    override suspend fun getLoans(): List<Loan> = withContext(Dispatchers.IO) { loans.getAll().map(LoanPageMapper::loan) }

    override suspend fun getInstallments(): List<Installment> =
        withContext(Dispatchers.IO) { installments.getAll().map(LoanPageMapper::installment) }
}
