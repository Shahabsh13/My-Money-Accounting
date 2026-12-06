package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.local.query.BalanceBucketRow
import com.maymoney.app.data.local.query.CompoundSignatureRow
import com.maymoney.app.data.local.query.LedgerSql
import com.maymoney.app.data.local.query.LegSumRow
import com.maymoney.app.data.local.query.SplitBucketRow

/** کوئری‌های تجمیعی و هدفمند دفترکل (متن در [LedgerSql])؛ هیچ‌کدام کل جدول اسناد را برنمی‌گرداند. */
@Dao
interface LedgerDao {
    @Query(LedgerSql.BALANCE_BUCKETS)
    suspend fun balanceBuckets(): List<BalanceBucketRow>

    @Query(LedgerSql.BALANCE_LEG_SUMS)
    suspend fun balanceLegSums(): List<LegSumRow>

    @Query(LedgerSql.COMPOUND_SIGNATURES)
    suspend fun compoundSignatures(): List<CompoundSignatureRow>

    @Query(LedgerSql.SPLIT_BUCKETS)
    suspend fun splitBuckets(): List<SplitBucketRow>

    @Query(LedgerSql.SPLIT_BUCKETS_BETWEEN)
    suspend fun splitBucketsBetween(fromDate: String, toDate: String): List<SplitBucketRow>

    @Query(LedgerSql.SPLIT_LEG_SUMS)
    suspend fun splitLegSums(): List<LegSumRow>

    @Query(LedgerSql.SPLIT_LEG_SUMS_BETWEEN)
    suspend fun splitLegSumsBetween(fromDate: String, toDate: String): List<LegSumRow>

    @Query(LedgerSql.IRREGULAR_DOCUMENTS)
    suspend fun irregularDocuments(): List<TransactionEntity>

    @Query(LedgerSql.IRREGULAR_DOCUMENTS_BETWEEN)
    suspend fun irregularDocumentsBetween(fromDate: String, toDate: String): List<TransactionEntity>

    @Query(LedgerSql.REFERENCED_NAMES)
    suspend fun referencedNames(): List<String>

    /** اسناد ارجاع‌دهنده به [names]؛ چون هر نام شش بار bind می‌شود، فهرست را تکه‌تکه (≤۱۵۰) بفرستید. */
    @Query(LedgerSql.DOCUMENTS_REFERENCING)
    suspend fun documentsReferencing(names: List<String>): List<TransactionEntity>

    @Query(LedgerSql.CHECK_DOCUMENTS)
    suspend fun checkDocuments(): List<TransactionEntity>

    @Query(LedgerSql.POSITIVE_FEE_DOCUMENTS)
    suspend fun positiveFeeDocuments(): List<TransactionEntity>

    @Query(LedgerSql.LEGS_FOR)
    suspend fun legsFor(transactionIds: List<Long>): List<TransactionLegEntity>

    @Query(LedgerSql.REFUND_SOURCE_CATEGORY)
    suspend fun refundSourceCategory(documentNumber: String): String?
}
