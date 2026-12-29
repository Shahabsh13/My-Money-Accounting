package com.maymoney.app.data.migration

import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.reports.ReportsPreferencesWriteTestStore
import com.maymoney.app.domain.usecase.reports.ReportsPreferenceRules
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * اشکال نسخهٔ نصبی `nativeApp` (گزارش مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۳: نصب تازهٔ APK `188c3e7` هیچ سرفصلی نداشت).
 *
 * ترتیب واقعی شروع: میزبان در `onCreate` همهٔ ViewModelها را می‌سازد و `ReportsViewModel` در `init` ⇒ `open()` ⇒
 * `EditReportsPreferencesUseCase.openPage()` کلید `hesabno:reports_dateFilter` را در `stored_values` می‌نویسد (C-8b3، مثل WebView).
 * seed اجرای اول در `LaunchedEffect` پس از آن اجرا می‌شد، `countAll()` را > ۰ می‌دید و فقط نشانگر `skipped-existing-data` می‌گذاشت.
 * این آزمون همان ترتیب را با `ReportsViewModel`، `EditReportsPreferencesUseCase` و `ReportsPreferencesWriteRepositoryImpl` واقعی روی
 * همان `stored_values` که seeder می‌بیند اجرا می‌کند؛ پیش از اصلاح `seedIfEmpty` false برمی‌گرداند و هیچ سرفصلی نوشته نمی‌شد.
 * بازیابی نصب خراب مالک (نشانگر v1، بی سرفصل و سند) و نهایی بودن نشانگر «دادهٔ کاربر» هم آزموده می‌شوند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NativeFirstRunStartupOrderTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private class Runner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    /** نویسندهٔ جعلی که `stored_values` آن همان نقشهٔ مشترک با مخزن ترجیح‌های گزارش است (یک پایگاه). */
    private class SharedStoreWriter(
        private val values: MutableMap<String, String>,
        counts: Map<String, Int> = emptyMap(),
    ) : NativeSnapshotWriter {
        private val tables = LinkedHashMap(counts)
        var writes = 0

        override suspend fun clearAll() { error("the first-run seed never clears data") }

        override suspend fun writeAll(snapshot: LegacySnapshot) {
            writes += 1
            snapshot.expectedCounts().forEach { (table, rows) ->
                if (table != NativeTableNames.STORED_VALUES) tables[table] = (tables[table] ?: 0) + rows
            }
            snapshot.storedValues.forEach { values[it.storageKey] = it.rawValue }
        }

        override suspend fun countAll(): Map<String, Int> =
            EMPTY.expectedCounts().keys.associateWith { if (it == NativeTableNames.STORED_VALUES) values.size else tables[it] ?: 0 }

        override suspend fun readValue(storageKey: String): String? = values[storageKey]

        override suspend fun writeValue(storageKey: String, rawValue: String) { values[storageKey] = rawValue }

        fun setAccounts(n: Int) { tables[NativeTableNames.ACCOUNTS] = n }
    }

    private val seed: String by lazy {
        listOf("src/nativeApp/assets/native/first-run-seed.json", "app/src/nativeApp/assets/native/first-run-seed.json")
            .map(::File).first { it.exists() }.readText()
    }

    private val marker = LegacyStorageKeys.FIRST_RUN_SEED_MARKER

    @Test
    fun viewModelCreationWritesStoredValuesBeforeTheSeedAndTheSeedStillApplies() = runBlocking {
        val store = ReportsPreferencesWriteTestStore(emptyMap())
        // ۱) همان چیزی که onCreate پیش از seed می‌کرد: ساختن ReportsViewModel.
        store.viewModel(JalaliDate(1405, 10, 8))
        val early = store.values[ReportsPreferenceRules.KEY_DATE_FILTER]
        assertNotNull("ReportsViewModel writes hesabno:reports_dateFilter while it is created", early)
        // ۲) سپس seed روی همان پایگاه.
        val writer = SharedStoreWriter(store.values)
        assertTrue("an incidental stored value must not block the first-run seed", NativeFirstRunSeeder(writer, Runner()).seedIfEmpty(seed))
        assertEquals(198, writer.countAll()[NativeTableNames.ACCOUNTS])
        assertEquals(NativeFirstRunSeeder.MARKER_SEEDED, store.values[marker])
        assertEquals("an existing stored value is never overwritten", early, store.values[ReportsPreferenceRules.KEY_DATE_FILTER])
        assertEquals("dark", store.values["hesabno:theme"])
        assertFalse(store.values.containsKey("hesabno:currency"))
        assertFalse("seeded once", NativeFirstRunSeeder(writer, Runner()).seedIfEmpty(seed))
        assertEquals(1, writer.writes)
    }

    @Test
    fun brokenInstallWithTheV1MarkerAndNoAccountsIsRecoveredWithoutOverwritingStoredValues() = runBlocking {
        val values = linkedMapOf(
            marker to NativeFirstRunSeeder.MARKER_EXISTING_DATA,
            ReportsPreferenceRules.KEY_DATE_FILTER to "month",
            "hesabno:theme" to "light",
        )
        val writer = SharedStoreWriter(values, mapOf(NativeTableNames.USER_PROFILE to 1))
        assertTrue(NativeFirstRunSeeder(writer, Runner()).seedIfEmpty(seed))
        assertEquals(198, writer.countAll()[NativeTableNames.ACCOUNTS])
        assertEquals("the owner's theme choice stays", "light", values["hesabno:theme"])
        assertEquals("month", values[ReportsPreferenceRules.KEY_DATE_FILTER])
        assertEquals("""{"payamBank":false,"checksCard":false,"quickAccess":false}""", values["hesabno:homeWidgets"])
        assertEquals(1, writer.countAll()[NativeTableNames.USER_PROFILE])
        assertEquals(NativeFirstRunSeeder.MARKER_SEEDED, values[marker])
    }

    @Test
    fun accountsOrDocumentsMakeTheSkipFinal() = runBlocking {
        val values = linkedMapOf<String, String>()
        val writer = SharedStoreWriter(values, mapOf(NativeTableNames.ACCOUNTS to 5))
        assertFalse(NativeFirstRunSeeder(writer, Runner()).seedIfEmpty(seed))
        assertEquals(0, writer.writes)
        assertEquals(NativeFirstRunSeeder.MARKER_USER_DATA, values[marker])
        // کاربر بعداً همهٔ سرفصل‌ها را حذف کرد: سرفصل‌های پیش‌فرض برنمی‌گردند.
        writer.setAccounts(0)
        assertFalse(NativeFirstRunSeeder(writer, Runner()).seedIfEmpty(seed))
        assertEquals(0, writer.writes)

        val withDocs = SharedStoreWriter(linkedMapOf(marker to NativeFirstRunSeeder.MARKER_EXISTING_DATA), mapOf(NativeTableNames.TRANSACTIONS to 1))
        assertFalse("a v1 marker with documents is never re-seeded", NativeFirstRunSeeder(withDocs, Runner()).seedIfEmpty(seed))
        assertEquals(0, withDocs.writes)
    }

    private companion object {
        val EMPTY = LegacySnapshotParser.parse(emptyMap())
    }
}
