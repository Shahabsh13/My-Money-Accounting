package com.maymoney.app.data.migration

import com.maymoney.app.data.local.db.TransactionRunner
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * دادهٔ اجرای اول نسخهٔ نصبی مالک (variant `nativeApp`، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۵۵): فایل واقعی
 * `src/nativeApp/assets/native/first-run-seed.json` (برابری‌اش با خروجی اسکریپت‌های اجرای اول WebView را آزمون Node
 * `tests/native-app-variant.test.cjs` بررسی می‌کند) با همان پارسر مهاجرت: ۱۹۸ سرفصل، بی دورهٔ مالی، بی ارز، فقط یک بار و
 * هرگز روی پایگاهی که داده دارد.
 */
class NativeFirstRunSeederTest {

    private class Runner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    /** نویسندهٔ جعلی: فقط شمارش‌ها و `stored_values`، مثل [RoomNativeSnapshotWriter]. */
    private class CountingWriter(private var counts: Map<String, Int> = emptyMap()) : NativeSnapshotWriter {
        var values: Map<String, String> = emptyMap()
        var last: LegacySnapshot? = null
        var writes = 0

        override suspend fun clearAll() { error("the first-run seed never clears data") }

        override suspend fun writeAll(snapshot: LegacySnapshot) {
            writes += 1
            last = snapshot
            counts = snapshot.expectedCounts() - NativeTableNames.STORED_VALUES
            values = values + snapshot.storedValues.associate { it.storageKey to it.rawValue }
        }

        override suspend fun countAll(): Map<String, Int> =
            snapshotTables().associateWith { counts[it] ?: 0 } + (NativeTableNames.STORED_VALUES to values.size)

        override suspend fun readValue(storageKey: String): String? = values[storageKey]

        override suspend fun writeValue(storageKey: String, rawValue: String) { values = values + (storageKey to rawValue) }

        private fun snapshotTables() = EMPTY.expectedCounts().keys - NativeTableNames.STORED_VALUES
    }

    private val seed: String by lazy {
        listOf("src/nativeApp/assets/native/first-run-seed.json", "app/src/nativeApp/assets/native/first-run-seed.json")
            .map(::File).first { it.exists() }.readText()
    }

    @Test
    fun seedHoldsTheWebViewFirstRunDataWithoutCurrencyOnboardingOrFiscalYear() {
        val values = NativeFirstRunSeeder.parseSeed(seed)
        assertFalse(values.containsKey("hesabno:currency"))
        assertFalse(values.containsKey("hesabno:first_run_profile_in_progress"))
        assertFalse(values.containsKey(LegacyStorageKeys.FISCAL_YEARS))
        val snapshot = LegacySnapshotParser.parse(values)
        assertEquals(198, snapshot.accounts.size)
        assertTrue(snapshot.rawFallbackKeys.isEmpty())
        assertTrue(snapshot.fiscalYears.isEmpty() && snapshot.transactions.isEmpty() && snapshot.userProfile == null)
        assertEquals(1, snapshot.accounts.count { it.group == "cash" && it.name == "صندوق اصلی" })
        assertEquals(setOf("اسناد دریافتنی", "اسناد پرداختنی"), snapshot.accounts.filter { it.system == true }.mapNotNull { it.name }.toSet())
        assertEquals("""{"payamBank":false,"checksCard":false,"quickAccess":false}""",
            snapshot.storedValues.single { it.storageKey == "hesabno:homeWidgets" }.rawValue)
        assertEquals("dark", snapshot.storedValues.single { it.storageKey == "hesabno:theme" }.rawValue)
    }

    @Test
    fun currencyIsDroppedEvenIfASeedCarriedIt() {
        val values = NativeFirstRunSeeder.parseSeed("""{"hesabno:currency":"toman","hesabno:theme":"dark"}""")
        assertEquals(mapOf("hesabno:theme" to "dark"), values)
    }

    @Test
    fun seedsAnEmptyDatabaseOnceAndRecordsTheMarker() = runBlocking {
        val writer = CountingWriter()
        val seeder = NativeFirstRunSeeder(writer, Runner())
        assertTrue(seeder.seedIfEmpty(seed))
        assertEquals(198, writer.countAll()[NativeTableNames.ACCOUNTS])
        assertEquals(NativeFirstRunSeeder.MARKER_SEEDED, writer.values[LegacyStorageKeys.FIRST_RUN_SEED_MARKER])
        assertNull(writer.values["hesabno:currency"])
        assertFalse(seeder.seedIfEmpty(seed))
        assertEquals(1, writer.writes)
    }

    @Test
    fun neverWritesOverExistingData() = runBlocking {
        val writer = CountingWriter(mapOf(NativeTableNames.TRANSACTIONS to 3))
        assertFalse(NativeFirstRunSeeder(writer, Runner()).seedIfEmpty(seed))
        assertEquals(0, writer.writes)
        assertEquals(NativeFirstRunSeeder.MARKER_EXISTING_DATA, writer.values[LegacyStorageKeys.FIRST_RUN_SEED_MARKER])
    }

    private companion object {
        val EMPTY = LegacySnapshotParser.parse(emptyMap())
    }
}
