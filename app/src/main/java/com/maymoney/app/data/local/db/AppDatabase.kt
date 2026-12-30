package com.maymoney.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.maymoney.app.data.local.dao.AccountDao
import com.maymoney.app.data.local.dao.AccountLinkDao
import com.maymoney.app.data.local.dao.AccountWriteDao
import com.maymoney.app.data.local.dao.BankSmsDao
import com.maymoney.app.data.local.dao.BudgetDao
import com.maymoney.app.data.local.dao.CatalogItemDao
import com.maymoney.app.data.local.dao.CatalogMetaDao
import com.maymoney.app.data.local.dao.ChequeDao
import com.maymoney.app.data.local.dao.DataHealthDao
import com.maymoney.app.data.local.dao.DevicePreferenceDao
import com.maymoney.app.data.local.dao.FiscalCloseDao
import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.dao.InstallmentDao
import com.maymoney.app.data.local.dao.LedgerDao
import com.maymoney.app.data.local.dao.LoanDao
import com.maymoney.app.data.local.dao.ProjectFamilyDao
import com.maymoney.app.data.local.dao.RecurringRuleDao
import com.maymoney.app.data.local.dao.ShortcutDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.dao.TransactionLegDao
import com.maymoney.app.data.local.dao.UserProfileDao
import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.data.local.entity.BankSmsEntity
import com.maymoney.app.data.local.entity.BudgetEntity
import com.maymoney.app.data.local.entity.CatalogItemEntity
import com.maymoney.app.data.local.entity.CatalogMetaEntity
import com.maymoney.app.data.local.entity.ChequeEntity
import com.maymoney.app.data.local.entity.DevicePreferenceEntity
import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.data.local.entity.InstallmentEntity
import com.maymoney.app.data.local.entity.LoanEntity
import com.maymoney.app.data.local.entity.RecurringRuleEntity
import com.maymoney.app.data.local.entity.ShortcutEntity
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.local.entity.UserProfileEntity

/**
 * دیتابیس Room لایهٔ Native.
 *
 * عمداً فایل جداگانهٔ [DATABASE_NAME] دارد و هرگز [LEGACY_WEBVIEW_DATABASE_NAME] (SQLite فعلی WebView با
 * جدول‌های kv_store/attachments_store) را باز یا تغییر نمی‌دهد. ساخت نمونه فقط در `di.AppContainer` است و
 * هنوز هیچ Activity آن را نمی‌سازد.
 *
 * نسخهٔ ۱ = شِمای مرحلهٔ ۳ (جدول `transaction_legs` و ایندکس‌ها) که نسخهٔ نصبی `nativeApp` (`maymoney.db`) با آن ساخته شد. هر تغییر
 * شِما نسخه را بالا می‌برد و `Migration` صریح در [AppDatabaseMigrations] دارد (هرگز مهاجرت ویرانگر). **نسخهٔ ۲ (B155):** شناسهٔ
 * سرفصل کنار نام‌ها در `transactions`/`transaction_legs`، پرشده از نام‌ها با [AppDatabaseMigrations.MIGRATION_1_2]. **نسخهٔ ۳ (B156):**
 * شناسهٔ سرفصل کنار نام‌های بودجه، دوره‌ای، میانبر، وام و قسط و شناسه‌های اسناد بایگانی سال‌های بسته
 * ([AppDatabaseMigrations.MIGRATION_2_3]). **نسخهٔ ۴ (فاز D، D-1):** جدول `device_preferences` برای تنظیم‌های همین دستگاه که پیش‌تر در
 * SharedPreferences بودند ([AppDatabaseMigrations.MIGRATION_3_4]؛ انتقال یک‌بارهٔ مقدارها در `AppContainer.devicePreferences`).
 */
@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        TransactionLegEntity::class,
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
        DevicePreferenceEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    /** فاز C (C-3): نوشتن سرفصل‌ها و نام‌های به‌کاررفته در اسناد (بدون تغییر شِما). */
    abstract fun accountWriteDao(): AccountWriteDao
    abstract fun transactionDao(): TransactionDao

    /** B155: پیوند اسناد به سرفصل با شناسه و هم‌گام کردن نام‌ها پس از تغییر نام سرفصل. */
    abstract fun accountLinkDao(): AccountLinkDao
    abstract fun transactionLegDao(): TransactionLegDao

    /** کوئری‌های تجمیعی دفترکل (بدون تغییر شِما). */
    abstract fun ledgerDao(): LedgerDao
    abstract fun chequeDao(): ChequeDao
    abstract fun loanDao(): LoanDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun budgetDao(): BudgetDao
    abstract fun fiscalYearDao(): FiscalYearDao

    /** فاز C (C-9 بخش ۲): بستن/بازگشایی سال مالی (بدون تغییر شِما). */
    abstract fun fiscalCloseDao(): FiscalCloseDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun catalogItemDao(): CatalogItemDao
    abstract fun catalogMetaDao(): CatalogMetaDao

    /** نام‌های پروژه/عضو به‌کاررفته در اسناد (بند ۴؛ بدون تغییر شِما). */
    abstract fun projectFamilyDao(): ProjectFamilyDao

    abstract fun recurringRuleDao(): RecurringRuleDao
    abstract fun bankSmsDao(): BankSmsDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun storedValueDao(): StoredValueDao

    /** فاز D (D-1): تنظیم‌های همین دستگاه (اتصال درایو، حالت یادآورها)؛ بیرون از پشتیبان. */
    abstract fun devicePreferenceDao(): DevicePreferenceDao

    /** بند ۷: شمارش‌های فقط-خواندنی «بررسی سلامت داده‌ها» (بدون تغییر شِما). */
    abstract fun dataHealthDao(): DataHealthDao

    companion object {
        /** نام فایل جدید؛ با دیتابیس نسخهٔ WebView هیچ اشتراکی ندارد. */
        const val DATABASE_NAME = "maymoney_native.db"

        /**
         * نسخهٔ نصبی مالک (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۴۰، variant `nativeApp` با شناسهٔ `com.maymoney.app`): پایگاه دادهٔ
         * دائمی Native، جدا از [DATABASE_NAME] پیش‌نمایش debug. فاز D باید همین فایل را ادامه دهد (دادهٔ واقعی مالک در آن است).
         */
        const val APP_DATABASE_NAME = "maymoney.db"

        /** نام دیتابیس فعلی WebView؛ فقط برای سند/آزمونِ «تداخل نداشتن». */
        const val LEGACY_WEBVIEW_DATABASE_NAME = "hesabno_native_store.db"
    }
}
