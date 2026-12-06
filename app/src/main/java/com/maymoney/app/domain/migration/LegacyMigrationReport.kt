package com.maymoney.app.domain.migration

/**
 * گزارش مهاجرت یک‌بارهٔ `kv_store` به دیتابیس Native.
 *
 * [tableCounts] تعداد سطرهای هر جدول پس از نوشتن است (با شمارش واقعی دیتابیس تطبیق داده شده) و
 * [sourceSha256] هش محتوای همهٔ کلید/مقدارهای منبع؛ با آن می‌توان فهمید منبع از آخرین مهاجرت تغییر کرده یا نه.
 * [rawFallbackKeys] کلیدهای شناخته‌شده‌ای است که تمام یا بخشی از آن‌ها قابل تفکیک نبود و مقدار خامشان در
 * `stored_values` نگه داشته شد.
 */
data class LegacyMigrationReport(
    val status: LegacyMigrationStatus,
    val migratedAtMillis: Long,
    val sourceKeyCount: Int,
    val sourceSha256: String,
    val tableCounts: Map<String, Int>,
    val rawFallbackKeys: List<String>,
)
