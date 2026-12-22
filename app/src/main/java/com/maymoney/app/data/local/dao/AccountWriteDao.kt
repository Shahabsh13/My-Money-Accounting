package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.maymoney.app.data.local.entity.AccountEntity

/**
 * نوشتن جدول `accounts` پایگاه پیش‌نمایش Native (فاز C، C-3) و نام حساب‌هایی که در اسناد آمده‌اند. جدا از [AccountDao] تا
 * پیاده‌سازی‌های ساختگی آن در آزمون‌ها دست نخورند؛ بی تغییر شِما.
 */
@Dao
interface AccountWriteDao {
    @Query("SELECT * FROM accounts WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun getBySource(sourceKey: String): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE sourceKey = :sourceKey AND position = :position LIMIT 1")
    suspend fun getAt(sourceKey: String, position: Int): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts WHERE sourceKey = :sourceKey")
    suspend fun countBySource(sourceKey: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<AccountEntity>)

    @Update
    suspend fun update(item: AccountEntity)

    @Query("DELETE FROM accounts WHERE sourceKey = :sourceKey")
    suspend fun deleteBySource(sourceKey: String)

    /**
     * نام‌های به‌کاررفته در اسناد: `account`، `destinationAccount`، `category`، `check.linkedBank` (`usedAccountNames` App) و در
     * Native همچنین `feeAccount` و حساب ردیف‌های سند مرکب (B72).
     */
    @Query(
        "SELECT account FROM transactions WHERE account IS NOT NULL AND account != '' " +
            "UNION SELECT destinationAccount FROM transactions WHERE destinationAccount IS NOT NULL AND destinationAccount != '' " +
            "UNION SELECT category FROM transactions WHERE category IS NOT NULL AND category != '' " +
            "UNION SELECT checkLinkedBank FROM transactions WHERE checkLinkedBank IS NOT NULL AND checkLinkedBank != '' " +
            "UNION SELECT feeAccount FROM transactions WHERE feeAccount IS NOT NULL AND feeAccount != '' " +
            "UNION SELECT account FROM transaction_legs WHERE account IS NOT NULL AND account != ''",
    )
    suspend fun usedNames(): List<String>
}
