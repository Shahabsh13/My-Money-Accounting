package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query

/**
 * شمارش‌های فقط-خواندنی کارت «بررسی سلامت داده‌ها» (بند ۷): آیا جدول Native هر کلید ردیف دارد. فقط `COUNT(*)`؛ هیچ ردیفی
 * لود و هیچ چیزی نوشته نمی‌شود.
 */
@Dao
interface DataHealthDao {
    @Query("SELECT COUNT(*) FROM accounts WHERE sourceKey = :sourceKey")
    suspend fun countAccounts(sourceKey: String): Int

    @Query("SELECT COUNT(*) FROM catalog_items WHERE sourceKey = :sourceKey")
    suspend fun countCatalogItems(sourceKey: String): Int

    @Query("SELECT COUNT(*) FROM catalog_meta WHERE sourceKey = :sourceKey")
    suspend fun countCatalogMeta(sourceKey: String): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countTransactions(): Int

    @Query("SELECT COUNT(*) FROM cheques")
    suspend fun countCheques(): Int

    @Query("SELECT COUNT(*) FROM loans")
    suspend fun countLoans(): Int

    @Query("SELECT COUNT(*) FROM installments")
    suspend fun countInstallments(): Int

    @Query("SELECT COUNT(*) FROM recurring_rules")
    suspend fun countRecurringRules(): Int

    @Query("SELECT COUNT(*) FROM budgets")
    suspend fun countBudgets(): Int

    @Query("SELECT COUNT(*) FROM fiscal_years")
    suspend fun countFiscalYears(): Int

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun countShortcuts(): Int

    @Query("SELECT COUNT(*) FROM bank_sms")
    suspend fun countBankSms(): Int

    @Query("SELECT COUNT(*) FROM user_profile")
    suspend fun countUserProfile(): Int
}
