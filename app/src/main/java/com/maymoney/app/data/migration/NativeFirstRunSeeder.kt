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
 * فقط یک بار و فقط روی پایگاه بی دادهٔ حسابداری کاربر (پایین: [seedIfEmpty])، با همان [LegacySnapshotParser] و [NativeSnapshotWriter] آزموده‌شدهٔ مهاجرت و
 * در یک تراکنش نوشته می‌شود؛ پس از نوشتن شمارش‌ها تطبیق داده و [LegacyStorageKeys.FIRST_RUN_SEED_MARKER] ثبت می‌شود. اگر
 * پایگاه از قبل سرفصل یا سند داشته باشد هیچ چیز نوشته نمی‌شود (فقط نشانگر)، تا دادهٔ کاربر هرگز بازنویسی نشود. هیچ `kv_store` خوانده
 * یا نوشته نمی‌شود.
 */
class NativeFirstRunSeeder(
    private val writer: NativeSnapshotWriter,
    private val transactionRunner: TransactionRunner,
) {
    /**
     * true فقط وقتی همین فراخوانی داده را نوشت.
     *
     * «خالی» یعنی **بی دادهٔ حسابداری کاربر** (هیچ سرفصل، سند یا ردیف سند)، نه «همهٔ جدول‌ها صفر»: کلیدهای جانبی `stored_values`
     * (مثلاً `hesabno:reports_dateFilter` که ساخته شدن `ReportsViewModel` هنگام شروع می‌نویسد) یا پروفایل، پایگاه را «دارای داده»
     * نمی‌کنند (اشکال اجرای اول نسخهٔ نصبی ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۳). کلید `stored_values` موجود هرگز بازنویسی نمی‌شود و جدولی که
     * از قبل سطر دارد و seed هم برایش سطر دارد مانع نوشتن است (هرگز تکرار یا بازنویسی دادهٔ کاربر).
     *
     * بازیابی نصب خراب: نشانگر قدیمی [MARKER_EXISTING_DATA] (نسخهٔ v1، که با همان کلید جانبی ثبت می‌شد) دوباره سنجیده می‌شود:
     * اگر هنوز هیچ سرفصل و سندی نیست، seed نوشته می‌شود؛ وگرنه [MARKER_USER_DATA] (نهایی).
     */
    suspend fun seedIfEmpty(seedJson: String): Boolean {
        val values = parseSeed(seedJson)
        var seeded = false
        transactionRunner.inTransaction {
            val marker = writer.readValue(LegacyStorageKeys.FIRST_RUN_SEED_MARKER)
            if (marker == MARKER_SEEDED || marker == MARKER_USER_DATA) return@inTransaction
            val snapshot = LegacySnapshotParser.parse(values)
            val before = writer.countAll()
            if (hasUserData(before, snapshot)) {
                writer.writeValue(LegacyStorageKeys.FIRST_RUN_SEED_MARKER, MARKER_USER_DATA)
                return@inTransaction
            }
            val missing = snapshot.storedValues.filter { writer.readValue(it.storageKey) == null }
            val toWrite = snapshot.copy(storedValues = missing)
            writer.writeAll(toWrite)
            val expected = toWrite.expectedCounts()
            val actual = writer.countAll()
            val added = expected.keys.associateWith { (actual[it] ?: 0) - (before[it] ?: 0) }
            check(added == expected) { "row count mismatch after first-run seed: expected +$expected, found +$added" }
            writer.writeValue(LegacyStorageKeys.FIRST_RUN_SEED_MARKER, MARKER_SEEDED)
            seeded = true
        }
        return seeded
    }

    companion object {
        const val MARKER_SEEDED = "seeded"
        /** نشانگر نسخهٔ v1 (پیش از ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸): نهایی نیست و در اجرای بعد دوباره سنجیده می‌شود. */
        const val MARKER_EXISTING_DATA = "skipped-existing-data"

        /** پایگاه هنگام اجرای اول سرفصل یا سند کاربر داشت؛ نهایی (حتی اگر کاربر بعداً همهٔ سرفصل‌ها را حذف کند، seed برنمی‌گردد). */
        const val MARKER_USER_DATA = "skipped-user-data"

        /**
         * دادهٔ حسابداری کاربر: هر سرفصل، سند یا ردیف سند؛ یا جدولی که هم سطر دارد و هم seed برایش سطر می‌آورد. کلیدهای
         * `stored_values` و پروفایل داده نیستند (seed کلید موجود را بازنویسی نمی‌کند و پروفایل ندارد).
         */
        fun hasUserData(counts: Map<String, Int>, seed: LegacySnapshot): Boolean {
            if (USER_DATA_TABLES.any { (counts[it] ?: 0) > 0 }) return true
            val seedRows = seed.expectedCounts()
            return seedRows.any { (table, rows) -> table != NativeTableNames.STORED_VALUES && rows > 0 && (counts[table] ?: 0) > 0 }
        }

        private val USER_DATA_TABLES = listOf(NativeTableNames.ACCOUNTS, NativeTableNames.TRANSACTIONS, NativeTableNames.TRANSACTION_LEGS)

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
