package com.maymoney.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.maymoney.app.data.entity.AccountEntity
import com.maymoney.app.data.entity.BankSmsEntity
import com.maymoney.app.data.entity.BudgetEntity
import com.maymoney.app.data.entity.CatalogItemEntity
import com.maymoney.app.data.entity.CatalogMetaEntity
import com.maymoney.app.data.entity.ChequeEntity
import com.maymoney.app.data.entity.FiscalYearEntity
import com.maymoney.app.data.entity.InstallmentEntity
import com.maymoney.app.data.entity.LoanEntity
import com.maymoney.app.data.entity.RecurringRuleEntity
import com.maymoney.app.data.entity.ShortcutEntity
import com.maymoney.app.data.entity.StoredValueEntity
import com.maymoney.app.data.entity.TransactionEntity
import com.maymoney.app.data.entity.UserProfileEntity

/*
 * DAOهای پایه برای لایهٔ دادهٔ Native. فعلاً فقط برای مهاجرت/آزمون آینده‌اند و هیچ UI از آن‌ها نمی‌خواند.
 * خروجی همیشه به ترتیب `position` (ترتیب اصلی آرایهٔ JS) است.
 */

@Dao
interface AccountDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<AccountEntity>): List<Long>

    @Query("SELECT * FROM accounts ORDER BY sourceKey, position")
    suspend fun getAll(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()

    @Query("SELECT * FROM accounts WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun getBySource(sourceKey: String): List<AccountEntity>

}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<TransactionEntity>): List<Long>

    @Query("SELECT * FROM transactions ORDER BY position")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT * FROM transactions WHERE date BETWEEN :fromDate AND :toDate ORDER BY position")
    suspend fun getBetweenDates(fromDate: String, toDate: String): List<TransactionEntity>

}

@Dao
interface ChequeDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<ChequeEntity>): List<Long>

    @Query("SELECT * FROM cheques ORDER BY position")
    suspend fun getAll(): List<ChequeEntity>

    @Query("SELECT COUNT(*) FROM cheques")
    suspend fun count(): Int

    @Query("DELETE FROM cheques")
    suspend fun deleteAll()

}

@Dao
interface LoanDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<LoanEntity>): List<Long>

    @Query("SELECT * FROM loans ORDER BY position")
    suspend fun getAll(): List<LoanEntity>

    @Query("SELECT COUNT(*) FROM loans")
    suspend fun count(): Int

    @Query("DELETE FROM loans")
    suspend fun deleteAll()

}

@Dao
interface InstallmentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<InstallmentEntity>): List<Long>

    @Query("SELECT * FROM installments ORDER BY position")
    suspend fun getAll(): List<InstallmentEntity>

    @Query("SELECT COUNT(*) FROM installments")
    suspend fun count(): Int

    @Query("DELETE FROM installments")
    suspend fun deleteAll()

    @Query("SELECT * FROM installments WHERE loanId = :loanId ORDER BY position")
    suspend fun getForLoan(loanId: String): List<InstallmentEntity>

}

@Dao
interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<BudgetEntity>): List<Long>

    @Query("SELECT * FROM budgets ORDER BY position")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT COUNT(*) FROM budgets")
    suspend fun count(): Int

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()

}

@Dao
interface FiscalYearDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<FiscalYearEntity>): List<Long>

    @Query("SELECT * FROM fiscal_years ORDER BY position")
    suspend fun getAll(): List<FiscalYearEntity>

    @Query("SELECT COUNT(*) FROM fiscal_years")
    suspend fun count(): Int

    @Query("DELETE FROM fiscal_years")
    suspend fun deleteAll()

}

@Dao
interface ShortcutDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<ShortcutEntity>): List<Long>

    @Query("SELECT * FROM shortcuts ORDER BY position")
    suspend fun getAll(): List<ShortcutEntity>

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun count(): Int

    @Query("DELETE FROM shortcuts")
    suspend fun deleteAll()

}

@Dao
interface RecurringRuleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<RecurringRuleEntity>): List<Long>

    @Query("SELECT * FROM recurring_rules ORDER BY position")
    suspend fun getAll(): List<RecurringRuleEntity>

    @Query("SELECT COUNT(*) FROM recurring_rules")
    suspend fun count(): Int

    @Query("DELETE FROM recurring_rules")
    suspend fun deleteAll()

}

@Dao
interface BankSmsDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<BankSmsEntity>): List<Long>

    @Query("SELECT * FROM bank_sms ORDER BY position")
    suspend fun getAll(): List<BankSmsEntity>

    @Query("SELECT COUNT(*) FROM bank_sms")
    suspend fun count(): Int

    @Query("DELETE FROM bank_sms")
    suspend fun deleteAll()

}

@Dao
interface CatalogItemDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<CatalogItemEntity>): List<Long>

    @Query("SELECT * FROM catalog_items ORDER BY sourceKey, position")
    suspend fun getAll(): List<CatalogItemEntity>

    @Query("SELECT COUNT(*) FROM catalog_items")
    suspend fun count(): Int

    @Query("DELETE FROM catalog_items")
    suspend fun deleteAll()

    @Query("SELECT * FROM catalog_items WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun getBySource(sourceKey: String): List<CatalogItemEntity>

}

@Dao
interface CatalogMetaDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<CatalogMetaEntity>): List<Long>

    @Query("SELECT * FROM catalog_meta ORDER BY sourceKey, position")
    suspend fun getAll(): List<CatalogMetaEntity>

    @Query("SELECT COUNT(*) FROM catalog_meta")
    suspend fun count(): Int

    @Query("DELETE FROM catalog_meta")
    suspend fun deleteAll()

    @Query("SELECT * FROM catalog_meta WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun getBySource(sourceKey: String): List<CatalogMetaEntity>

}

@Dao
interface UserProfileDao {
    @Upsert
    suspend fun upsert(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun get(): UserProfileEntity?

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}

@Dao
interface StoredValueDao {
    @Upsert
    suspend fun upsert(value: StoredValueEntity)

    @Query("SELECT * FROM stored_values WHERE storageKey = :storageKey")
    suspend fun get(storageKey: String): StoredValueEntity?

    @Query("SELECT * FROM stored_values ORDER BY storageKey")
    suspend fun getAll(): List<StoredValueEntity>

    @Query("DELETE FROM stored_values")
    suspend fun deleteAll()
}
