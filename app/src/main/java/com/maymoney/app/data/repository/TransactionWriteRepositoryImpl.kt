package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.AccountDao
import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.dao.TransactionLegDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.LinkedCancelApplier
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedCancelPlan
import com.maymoney.app.domain.model.RefundSavePlan
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.CorrectionWriteRepository
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی Room [TransactionWriteRepository] و [TransactionEditRepository] (۵د و فاز C): فقط جدول `transactions` پایگاه دادهٔ
 * Native؛ سند ساده ردیف `transaction_legs` ندارد و سند مرکب (C-2) ردیف‌هایش را آن‌جا می‌نویسد. هر تغییر چندسطری در یک تراکنش [runner] است. [legDao] ردیف‌های سند مرکب را
 * هنگام حذف/لغو/«برگرداندن» (C-1b) می‌نویسد یا پاک می‌کند (null فقط در آزمون‌های JVM بی جدول ردیف‌ها).
 */
class TransactionWriteRepositoryImpl(
    private val dao: TransactionDao,
    private val runner: TransactionRunner = DirectRunner,
    private val legDao: TransactionLegDao? = null,
    private val accountDao: AccountDao? = null,
) : TransactionWriteRepository, TransactionEditRepository, CorrectionWriteRepository {
    /**
     * سند تازه مثل `Fe` در `App` (`re(se => [L, ...se])`) **در ابتدای** آرایه می‌نشیند: ترتیب بقیه یکی زیاد و سند تازه ترتیب ۰
     * می‌گیرد (۵د آن را به انتها می‌افزود؛ اصلاح C-1).
     */
    override suspend fun append(transaction: Transaction): Transaction = withContext(Dispatchers.IO) {
        val placed = transaction.copy(position = 0)
        runner.inTransaction {
            dao.shiftPositions(0, 1)
            insertWithLegs(placed)
        }
        placed
    }

    /** درج سطر سند و (C-2) ردیف‌های سند مرکبش در `transaction_legs`. */
    private suspend fun insertWithLegs(t: Transaction) {
        val rowId = dao.insertAll(listOf(t.toEntity())).single()
        val legs = t.toLegEntities(rowId)
        if (legs.isNotEmpty()) checkNotNull(legDao) { "compound legs need the legs table" }.insertAll(legs)
    }

    /** بدون ردیف‌های سند مرکب (C-1 فقط سند ساده را ویرایش یا حذف می‌کند). */
    override suspend fun getAt(position: Int): Transaction? = withContext(Dispatchers.IO) { dao.getAt(position)?.toDomain() }

    override suspend fun getReferenceCandidates(): List<Transaction> = withContext(Dispatchers.IO) {
        dao.getReferenceCandidates().map { it.toDomain() }
    }

    override suspend fun getByDocumentKeys(keys: List<String>): List<Transaction> = withContext(Dispatchers.IO) {
        keys.distinct().chunked(MAX_KEYS).flatMap { dao.getByDocumentKeys(it, it) }.distinctBy { it.rowId }.sortedBy { it.position }.map { it.toDomain() }
    }

    override suspend fun replaceAt(position: Int, transaction: Transaction): Transaction = withContext(Dispatchers.IO) {
        val placed = transaction.copy(position = position)
        runner.inTransaction { replaceWithLegs(position, placed) }
        placed
    }

    /** C-2: جایگزینی سند [position] با ردیف‌های مرکب تازه (ردیف‌های پیشین پاک می‌شوند). */
    private suspend fun replaceWithLegs(position: Int, placed: Transaction) {
        val existing = checkNotNull(dao.getAt(position)) { "no document at $position" }
        if (existing.compoundSourcesLegCount != null || existing.compoundDestinationsLegCount != null) {
            checkNotNull(legDao) { "compound legs need the legs table" }.deleteForTransaction(existing.rowId)
        }
        dao.update(placed.toEntity().copy(rowId = existing.rowId))
        val legs = placed.toLegEntities(existing.rowId)
        if (legs.isNotEmpty()) checkNotNull(legDao) { "compound legs need the legs table" }.insertAll(legs)
    }

    override suspend fun saveCorrection(
        correction: Transaction,
        replacePosition: Int?,
        targetPositions: List<Int>,
        reversedBy: LegacyId?,
    ): Transaction = withContext(Dispatchers.IO) {
        val placed = correction.copy(position = replacePosition ?: 0)
        runner.inTransaction {
            if (replacePosition == null) {
                dao.shiftPositions(0, 1)
                insertWithLegs(placed)
            } else {
                replaceWithLegs(replacePosition, placed)
            }
            val shift = if (replacePosition == null) 1 else 0
            for (p in targetPositions) {
                val row = dao.getAt(p + shift) ?: continue
                rewriteKeepingLegs(row.toDomain().copy(reversedByDocNumber = reversedBy))
            }
        }
        placed
    }

    override suspend fun saveRefund(plan: RefundSavePlan): Transaction = withContext(Dispatchers.IO) {
        var saved = plan.receipt
        runner.inTransaction {
            plan.createdAccount?.let { insertAccount(it) }
            val set = LinkedHashMap<String, JsonElement>()
            plan.categoryAccountId?.let { set["categoryAccountId"] = jsonOf(it) }
            plan.refundOfDocNumber?.let { set["refundOfDocNumber"] = jsonOf(it) }
            val receipt = plan.receipt.copy(extraJson = LinkedCancelApplier.patch(plan.receipt.extraJson, set, emptyList()))
            if (plan.isNew) {
                saved = receipt.copy(position = dao.count())
                insertWithLegs(saved)
            } else {
                saved = receipt
                rewriteKeepingLegs(receipt)
            }
            val row = dao.getAt(plan.original.position)
            if (row != null) rewriteKeepingLegs(LinkedCancelApplier.apply(row.toDomain(), plan.original))
        }
        saved
    }

    /** سرفصل «برگشت وجه» به انتهای `hesabno:accounts_v5` (و نسخهٔ `hesabno:accounts` اگر در پایگاه داده هست، مثل نوشتن هر دو کلید). */
    private suspend fun insertAccount(account: Account) {
        val accounts = checkNotNull(accountDao) { "refund account needs the accounts table" }
        for (key in listOf(ACCOUNTS_V5, ACCOUNTS_LEGACY)) {
            val existing = accounts.getBySource(key)
            if (key == ACCOUNTS_LEGACY && existing.isEmpty()) continue
            val position = (existing.maxOfOrNull { it.position } ?: -1) + 1
            accounts.insertAll(listOf(account.copy(sourceKey = key, position = position).toEntity()))
        }
    }

    private fun jsonOf(id: LegacyId): JsonElement =
        if (id.isNumber) (runCatching { LegacyJson.parseToJsonElement(id.text) as? JsonPrimitive }.getOrNull() ?: JsonPrimitive(id.text)) else JsonPrimitive(id.text)

    override suspend fun deleteAt(position: Int, updated: List<Transaction>) = withContext(Dispatchers.IO) {
        runner.inTransaction {
            for (t in updated) rewriteKeepingLegs(t)
            removeAt(position)
        }
    }

    override suspend fun getWithLegsAt(position: Int): Transaction? = withContext(Dispatchers.IO) {
        val row = dao.getAt(position) ?: return@withContext null
        val legs = if (row.compoundSourcesLegCount != null || row.compoundDestinationsLegCount != null) {
            legDao?.getForTransactions(listOf(row.rowId)).orEmpty()
        } else {
            emptyList()
        }
        row.toDomain(legs)
    }

    override suspend fun restoreDeleted(deleted: Transaction, previous: List<Transaction>) = withContext(Dispatchers.IO) {
        runner.inTransaction {
            dao.shiftPositions(deleted.position, 1)
            val rowId = dao.insertAll(listOf(deleted.toEntity())).single()
            val legs = deleted.toLegEntities(rowId)
            if (legs.isNotEmpty()) checkNotNull(legDao) { "compound legs need the legs table" }.insertAll(legs)
            for (t in previous) rewriteKeepingLegs(t)
        }
    }

    override suspend fun cancelLinked(plan: LinkedCancelPlan) = withContext(Dispatchers.IO) {
        runner.inTransaction {
            for (change in plan.parents) {
                val row = dao.getAt(change.position) ?: continue
                rewriteKeepingLegs(LinkedCancelApplier.apply(row.toDomain(), change))
            }
            removeAt(plan.childPosition)
        }
    }

    /** سند [t] را در ترتیب خودش بازنویسی می‌کند؛ ستون‌ها و ردیف‌های سند مرکب همان سطر می‌مانند. */
    private suspend fun rewriteKeepingLegs(t: Transaction) {
        val row = dao.getAt(t.position) ?: return
        dao.update(t.toEntity().copy(rowId = row.rowId, compoundSourcesLegCount = row.compoundSourcesLegCount,
            compoundDestinationsLegCount = row.compoundDestinationsLegCount, compoundSourcesJson = row.compoundSourcesJson,
            compoundDestinationsJson = row.compoundDestinationsJson))
    }

    /** حذف سند [position] با ردیف‌های مرکبش و یکی کم شدن ترتیب اسناد بعدی (`filter` آرایهٔ JS). */
    private suspend fun removeAt(position: Int) {
        val row = dao.getAt(position)
        if (row != null && (row.compoundSourcesLegCount != null || row.compoundDestinationsLegCount != null)) legDao?.deleteForTransaction(row.rowId)
        dao.deleteAt(position)
        dao.shiftPositions(position + 1, -1)
    }

    /** اجرای مستقیم (آزمون‌های JVM بدون Room). */
    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    private companion object {
        /** دو فهرست هم‌اندازه در یک کوئری؛ زیر سقف ۹۹۹ پارامتر SQLite. */
        const val MAX_KEYS = 400
        const val ACCOUNTS_V5 = "hesabno:accounts_v5"
        const val ACCOUNTS_LEGACY = "hesabno:accounts"
    }
}
