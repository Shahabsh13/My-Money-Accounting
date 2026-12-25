package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.InstallmentDao
import com.maymoney.app.data.local.dao.LoanDao
import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.LoanWriteMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.LoanWritePlan
import com.maymoney.app.domain.model.LoanWriteSnapshot
import com.maymoney.app.domain.repository.LoanWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی Room [LoanWriteRepository] (فاز C، C-5): فقط پایگاه پیش‌نمایش Native. جدول‌های `loans` و `installments` مثل
 * `setLoans`/`setInstallments` با آرایهٔ کامل تازه جایگزین می‌شوند (کلیدهای ناشناخته در `extraJson` می‌مانند)؛ اسناد حذف‌شده از
 * `transactions` برداشته و بقیه فشرده می‌شوند و هر سند تازه مثل `Fe` (`[L, ...se]`) به ابتدای آرایه می‌رود؛ همه در یک تراکنش [runner].
 */
class LoanWriteRepositoryImpl(
    private val loans: LoanDao,
    private val installments: InstallmentDao,
    private val transactions: TransactionDao,
    private val runner: TransactionRunner,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : LoanWriteRepository {
    override suspend fun load(): LoanWriteSnapshot = withContext(io) {
        LoanWriteSnapshot(
            loans = loans.getAll().map { it.toDomain() },
            installments = installments.getAll().map { it.toDomain() },
            documents = transactions.getAll().map { LoanWriteMapper.ref(it.toDomain()) },
        )
    }

    override suspend fun apply(plan: LoanWritePlan) = withContext(io) {
        runner.inTransaction {
            loans.deleteAll()
            if (plan.loans.isNotEmpty()) loans.insertAll(plan.loans.mapIndexed { i, l -> l.copy(position = i).toEntity() })
            installments.deleteAll()
            if (plan.installments.isNotEmpty()) installments.insertAll(plan.installments.mapIndexed { i, x -> x.copy(position = i).toEntity() })
            for (position in plan.removeDocuments.distinct().sortedDescending()) {
                transactions.deleteAt(position)
                transactions.shiftPositions(position + 1, -1)
            }
            for (draft in plan.newDocuments) {
                transactions.shiftPositions(0, 1)
                transactions.insertAll(listOf(LoanWriteMapper.transaction(draft, 0).toEntity()))
            }
        }
    }
}
