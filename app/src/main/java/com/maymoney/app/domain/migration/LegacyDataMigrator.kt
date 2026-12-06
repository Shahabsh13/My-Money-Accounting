package com.maymoney.app.domain.migration

/**
 * مهاجرت یک‌باره، تکرارپذیر و برگشت‌پذیر دادهٔ نسخهٔ WebView به دیتابیس Native.
 *
 * منبع فقط خوانده می‌شود؛ همهٔ نوشتن‌ها در یک تراکنش‌اند و با هر شکست کامل برمی‌گردند.
 */
interface LegacyDataMigrator {
    /**
     * منتقل کردن همهٔ کلیدها. اگر نشانگر مهاجرت موجود باشد و [force] false باشد، چیزی نوشته نمی‌شود و گزارش
     * قبلی با وضعیت [LegacyMigrationStatus.ALREADY_MIGRATED] برمی‌گردد. با [force] دادهٔ Native پاک و از نو منتقل می‌شود.
     */
    suspend fun migrate(force: Boolean = false): LegacyMigrationReport

    /** گزارش آخرین مهاجرت موفق یا null. */
    suspend fun lastReport(): LegacyMigrationReport?

    /** برگرداندن مهاجرت: پاک کردن همهٔ دادهٔ Native (از جمله نشانگر) در یک تراکنش؛ منبع قدیمی دست نمی‌خورد. */
    suspend fun clearNativeData()
}
