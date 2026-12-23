package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.ChequeWriteMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.ChequeWriteItem
import com.maymoney.app.domain.model.ChequeWritePlan
import com.maymoney.app.domain.repository.ChequeWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی Room [ChequeWriteRepository] (فاز C، برش C-4): فقط جدول `transactions` پایگاه دادهٔ پیش‌نمایش Native. سند چک در
 * ترتیب خودش بازنویسی می‌شود (ستون‌ها و ردیف‌های سند مرکب همان سطر می‌مانند) و سند پرداخت جایگزین مثل `items.push` اسکریپت 134 به
 * انتهای آرایه می‌رود؛ هر دو در یک تراکنش [runner].
 */
class ChequeWriteRepositoryImpl(
    private val dao: TransactionDao,
    private val runner: TransactionRunner,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ChequeWriteRepository {
    override suspend fun load(): List<ChequeWriteItem> = withContext(io) {
        (dao.getWithEmbeddedCheck() + dao.getReferenceCandidates()).distinctBy { it.position }.sortedBy { it.position }
            .map { ChequeWriteMapper.item(it.toDomain()) }
    }

    override suspend fun documentKeys(): List<Pair<String?, String?>> = withContext(io) {
        dao.getSortKeys().map { it.jsId to it.documentNumber }
    }

    override suspend fun apply(plan: ChequeWritePlan) = withContext(io) {
        runner.inTransaction {
            val row = checkNotNull(dao.getAt(plan.position)) { "no document at ${plan.position}" }
            val updated = ChequeWriteMapper.applyPatch(plan.updated.copy(position = plan.position), plan.checkPatch)
            dao.update(
                updated.toEntity().copy(
                    rowId = row.rowId,
                    compoundSourcesLegCount = row.compoundSourcesLegCount,
                    compoundDestinationsLegCount = row.compoundDestinationsLegCount,
                    compoundSourcesJson = row.compoundSourcesJson,
                    compoundDestinationsJson = row.compoundDestinationsJson,
                ),
            )
            plan.payment?.let { draft -> dao.insertAll(listOf(ChequeWriteMapper.payment(draft, dao.count()).toEntity())) }
        }
    }
}
