package com.maymoney.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.maymoney.app.data.dao.AccountDao
import com.maymoney.app.data.dao.BankSmsDao
import com.maymoney.app.data.dao.BudgetDao
import com.maymoney.app.data.dao.CatalogItemDao
import com.maymoney.app.data.dao.CatalogMetaDao
import com.maymoney.app.data.dao.ChequeDao
import com.maymoney.app.data.dao.FiscalYearDao
import com.maymoney.app.data.dao.InstallmentDao
import com.maymoney.app.data.dao.LoanDao
import com.maymoney.app.data.dao.RecurringRuleDao
import com.maymoney.app.data.dao.ShortcutDao
import com.maymoney.app.data.dao.StoredValueDao
import com.maymoney.app.data.dao.TransactionDao
import com.maymoney.app.data.dao.UserProfileDao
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

/**
 * دیتابیس Room لایهٔ Native.
 *
 * عمداً فایل جداگانهٔ [DATABASE_NAME] دارد و هرگز `hesabno_native_store.db` (SQLite فعلی WebView با
 * جدول‌های kv_store/attachments_store) را باز یا تغییر نمی‌دهد. هنوز هیچ Activity آن را نمی‌سازد و
 * هیچ داده‌ای به آن منتقل نشده است؛ مهاجرت یک‌باره و قابل rollback مرحلهٔ بعدی است.
 */
@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        ChequeEntity::class,
        LoanEntity::class,
        InstallmentEntity::class,
        BudgetEntity::class,
        FiscalYearEntity::class,
        ShortcutEntity::class,
        CatalogItemEntity::class,
        CatalogMetaEntity::class,
        RecurringRuleEntity::class,
        BankSmsEntity::class,
        UserProfileEntity::class,
        StoredValueEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun chequeDao(): ChequeDao
    abstract fun loanDao(): LoanDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun budgetDao(): BudgetDao
    abstract fun fiscalYearDao(): FiscalYearDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun catalogItemDao(): CatalogItemDao
    abstract fun catalogMetaDao(): CatalogMetaDao
    abstract fun recurringRuleDao(): RecurringRuleDao
    abstract fun bankSmsDao(): BankSmsDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun storedValueDao(): StoredValueDao

    companion object {
        /** نام فایل جدید؛ با `hesabno_native_store.db` نسخهٔ WebView هیچ اشتراکی ندارد. */
        const val DATABASE_NAME = "maymoney_native.db"

        /** نام دیتابیس فعلی WebView؛ فقط برای آزمونِ «تداخل نداشتن» نگه داشته شده است. */
        const val LEGACY_WEBVIEW_DATABASE_NAME = "hesabno_native_store.db"

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
                .build()
                .also { instance = it }
        }
    }
}
