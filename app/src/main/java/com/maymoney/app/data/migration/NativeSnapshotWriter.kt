package com.maymoney.app.data.migration

/**
 * نویسندهٔ دیتابیس Native برای مهاجرت؛ مهاجر همهٔ فراخوانی‌ها را داخل یک تراکنش انجام می‌دهد.
 * جدا بودنش از Room مهاجر را با نسخهٔ جعلی در آزمون JVM قابل بررسی می‌کند.
 */
interface NativeSnapshotWriter {
    /** پاک کردن همهٔ جدول‌های Native (از جمله `stored_values` و نشانگر مهاجرت). */
    suspend fun clearAll()

    /** نوشتن کامل [snapshot] در جدول‌های خالی. */
    suspend fun writeAll(snapshot: LegacySnapshot)

    /** شمارش واقعی سطرهای هر جدول، با کلیدهای [NativeTableNames]. */
    suspend fun countAll(): Map<String, Int>

    /** مقدار خام یک کلید `stored_values` یا null. */
    suspend fun readValue(storageKey: String): String?

    /** نوشتن/جایگزینی یک کلید `stored_values`. */
    suspend fun writeValue(storageKey: String, rawValue: String)
}
