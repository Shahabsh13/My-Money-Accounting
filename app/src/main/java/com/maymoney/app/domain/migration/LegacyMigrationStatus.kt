package com.maymoney.app.domain.migration

/** نتیجهٔ یک فراخوانی مهاجرت. */
enum class LegacyMigrationStatus {
    /** داده در همین فراخوانی منتقل شد. */
    MIGRATED,

    /** نشانگر مهاجرت از قبل بود؛ هیچ چیزی نوشته نشد و گزارش قبلی برگشت. */
    ALREADY_MIGRATED,
}
