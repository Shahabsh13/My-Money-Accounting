package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity

/**
 * دسترسی Room «بستن/بازگشایی سال مالی» (فاز C، C-9 بخش ۲) فقط در `maymoney_native.db`: خواندن همهٔ اسناد و ردیف‌های مرکب برای بایگانی،
 * پاک کردن اسناد زنده پس از بستن، درج اسناد بایگانی هنگام بازگشایی و جایگزینی سرفصل‌های یک کلید. بی تغییر شِما.
 */
@Dao
interface FiscalCloseDao {
    @Query("SELECT * FROM transactions ORDER BY position")
    suspend fun transactions(): List<TransactionEntity>

    @Query("SELECT * FROM transaction_legs ORDER BY transactionId, side, position")
    suspend fun legs(): List<TransactionLegEntity>

    @Query("DELETE FROM transaction_legs")
    suspend fun deleteLegs()

    @Query("DELETE FROM transactions")
    suspend fun deleteTransactions()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(item: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLegs(items: List<TransactionLegEntity>)

    @Query("SELECT * FROM accounts WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun accounts(sourceKey: String): List<AccountEntity>

    @Query("DELETE FROM accounts WHERE sourceKey = :sourceKey")
    suspend fun deleteAccounts(sourceKey: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccounts(items: List<AccountEntity>)
}
