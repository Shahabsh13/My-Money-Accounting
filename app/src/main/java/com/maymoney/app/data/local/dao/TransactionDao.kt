package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.maymoney.app.data.local.query.TransactionFilterRow
import com.maymoney.app.data.local.query.TransactionListKeyRow
import com.maymoney.app.data.local.query.TransactionListSql
import com.maymoney.app.data.local.query.TransactionSortKeyRow
import com.maymoney.app.data.local.entity.TransactionEntity

/** دسترسی Room به جدول `transactions`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface TransactionDao {
    /** rowIdهای تازه را به همان ترتیب [items] برمی‌گرداند (برای وصل کردن ردیف‌های سند مرکب). */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<TransactionEntity>): List<Long>

    @Query("SELECT * FROM transactions ORDER BY position")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    /** مقایسهٔ رشته‌ای؛ فقط وقتی درست است که تاریخ‌ها دو رقمی (yyyy/MM/dd) باشند. */
    @Query("SELECT * FROM transactions WHERE date BETWEEN :fromDate AND :toDate ORDER BY position")
    suspend fun getBetweenDates(fromDate: String, toDate: String): List<TransactionEntity>

    /** اسناد دارای شیء چک (`hasCheck`)؛ برای کارت‌های خانه. */
    @Query("SELECT * FROM transactions WHERE hasCheck = 1 ORDER BY position")
    suspend fun getWithEmbeddedCheck(): List<TransactionEntity>

    /** اسنادی که کلید `isCheckReplacementPayment` در extraJson دارند (نامزد «پرداخت جایگزین» چک، ۵i). */
    @Query("SELECT * FROM transactions WHERE extraJson LIKE '%\"isCheckReplacementPayment\"%' ORDER BY position")
    suspend fun getCheckReplacementCandidates(): List<TransactionEntity>

    /** اولین سند غیربرگشتی با `documentNumber ?? jsId` برابر [key] (به ترتیب اصلی). */
    @Query(
        "SELECT * FROM transactions WHERE (isReversal IS NULL OR isReversal = 0) AND " +
            "((documentNumber IS NOT NULL AND documentNumber = :key) OR (documentNumber IS NULL AND jsId = :key)) " +
            "ORDER BY position LIMIT 1",
    )
    suspend fun findFirstNonReversalByDocumentKey(key: String): TransactionEntity?

    /** ستون‌هایی که مرتب‌سازی `Qr` لازم دارد. */
    @Query("SELECT position, jsId, jsIdIsNumber, documentNumber, documentNumberIsNumber, date, time FROM transactions ORDER BY position")
    suspend fun getSortKeys(): List<TransactionSortKeyRow>

    @Query("SELECT * FROM transactions WHERE position IN (:positions) ORDER BY position")
    suspend fun getByPositions(positions: List<Int>): List<TransactionEntity>

    /** ستون‌های سبک فهرست تراکنش‌ها (بدون متن و JSON). */
    @Query(TransactionListSql.LIST_KEYS)
    suspend fun getListKeys(): List<TransactionListKeyRow>

    /** فاز C (C-1c): ستون‌های فیلتر پیشرفتهٔ فهرست تراکنش‌ها. */
    @Query(TransactionListSql.FILTER_FIELDS)
    suspend fun getFilterFields(): List<TransactionFilterRow>

    /**
     * جست‌وجوی سراسری صفحهٔ تراکنش‌ها؛ الگوها `%…%` با گریز `\` هستند ([TransactionListSql]).
     * [num] همان `qNum` است.
     */
    @Query(TransactionListSql.SEARCH)
    suspend fun searchPositions(raw: String, ascii: String, num: String): List<Int>

    /** فاز C (C-1): یک سند با ترتیب [position]. */
    @Query("SELECT * FROM transactions WHERE position = :position LIMIT 1")
    suspend fun getAt(position: Int): TransactionEntity?

    /** نامزدهای قفل اسناد مرتبط 201: فقط اسنادی که کلید مرجع یا `reversedByDocNumber` یا کلید اضافه دارند. */
    @Query(
        "SELECT * FROM transactions WHERE reversalOfDocNumber IS NOT NULL OR reversedByDocNumber IS NOT NULL " +
            "OR extraJson IS NOT NULL ORDER BY position",
    )
    suspend fun getReferenceCandidates(): List<TransactionEntity>

    /** اسنادی که `documentNumber` یکی از [numbers] یا `jsId` یکی از [ids] است (نامزدهای سند اصلی؛ هر دو همان فهرست). */
    @Query("SELECT * FROM transactions WHERE documentNumber IN (:numbers) OR jsId IN (:ids) ORDER BY position")
    suspend fun getByDocumentKeys(numbers: List<String>, ids: List<String>): List<TransactionEntity>

    /** جایگزینی یک سطر با همان rowId. */
    @Update
    suspend fun update(item: TransactionEntity)

    /** ترتیب اسناد از [from] به بعد را [delta] جابه‌جا می‌کند (درج در ابتدا ‎+1، حذف ‎-1). */
    @Query("UPDATE transactions SET position = position + :delta WHERE position >= :from")
    suspend fun shiftPositions(from: Int, delta: Int)

    @Query("DELETE FROM transactions WHERE position = :position")
    suspend fun deleteAt(position: Int)
}
