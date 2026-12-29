package com.maymoney.app.data.migration

import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.json.LegacyJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * دادهٔ اجرای اول نسخهٔ نصبی مالک (variant `nativeApp`؛ تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۵۵، گزینهٔ A).
 *
 * [seedJson] همان کلیدهایی است که WebView در نصب تازه (پیش از هر ورود کاربر) می‌سازد — ۱۹۸ سرفصل پیش‌فرض
 * (`hesabno:accounts_v5`)، پیش‌فرض ویجت‌های خانه، پرچم‌های اسکریپت‌های اجرای اول، فهرست‌های خالی و تم «dark» — به شکل
 * شیء JSON «کلید ← رشتهٔ خام» (فایل `src/nativeApp/assets/native/first-run-seed.json`، ساخته و بررسی‌شده با
 * `tools/js/native-first-run-seed.cjs`). بدون دورهٔ مالی (WebView هم نمی‌سازد) و بدون `hesabno:currency`.
 *
 * فقط یک بار و فقط روی پایگاه کاملاً خالی، با همان [LegacySnapshotParser] و [NativeSnapshotWriter] آزموده‌شدهٔ مهاجرت و
 * در یک تراکنش نوشته می‌شود؛ پس از نوشتن شمارش‌ها تطبیق داده و [LegacyStorageKeys.FIRST_RUN_SEED_MARKER] ثبت می‌شود. اگر
 * پایگاه از قبل داده داشته باشد هیچ چیز نوشته نمی‌شود (فقط نشانگر)، تا دادهٔ کاربر هرگز بازنویسی نشود. هیچ `kv_store` خوانده
 * یا نوشته نمی‌شود.
 */
class NativeFirstRunSeeder(
    private val writer: NativeSnapshotWriter,
    private val transactionRunner: TransactionRunner,
) {
    /** true فقط وقتی همین فراخوانی داده را نوشت. */
    suspend fun seedIfEmpty(seedJson: String): Boolean {
        val values = parseSeed(seedJson)
        var seeded = false
        transactionRunner.inTransaction {
            if (writer.readValue(LegacyStorageKeys.FIRST_RUN_SEED_MARKER) != null) return@inTransaction
            if (writer.countAll().values.any { it > 0 }) {
                writer.writeValue(LegacyStorageKeys.FIRST_RUN_SEED_MARKER, MARKER_EXISTING_DATA)
                return@inTransaction
            }
            val snapshot = LegacySnapshotParser.parse(values)
            writer.writeAll(snapshot)
            val expected = snapshot.expectedCounts()
            val actual = writer.countAll()
            check(actual == expected) { "row count mismatch after first-run seed: expected $expected, found $actual" }
            writer.writeValue(LegacyStorageKeys.FIRST_RUN_SEED_MARKER, MARKER_SEEDED)
            seeded = true
        }
        return seeded
    }

    companion object {
        const val MARKER_SEEDED = "seeded"
        const val MARKER_EXISTING_DATA = "skipped-existing-data"

        /** نمونهٔ Room روی [database] (فقط پایگاه دائمی نسخهٔ نصبی؛ ظرف وابستگی این را تضمین می‌کند). */
        fun forRoom(database: AppDatabase, transactionRunner: TransactionRunner): NativeFirstRunSeeder =
            NativeFirstRunSeeder(RoomNativeSnapshotWriter(database, transactionRunner), transactionRunner)

        /** شیء JSON «کلید ← رشتهٔ خام»؛ `hesabno:currency` همیشه کنار گذاشته می‌شود (Native کاملاً ریالی). */
        fun parseSeed(seedJson: String): Map<String, String> {
            val root = LegacyJson.parseToJsonElement(seedJson) as JsonObject
            return root.entries
                .filter { it.key != LegacyStorageKeys.CURRENCY }
                .associate { (key, value) -> key to (value as JsonPrimitive).content }
        }
    }
}
