package com.maymoney.app.data.migration

import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.domain.migration.LegacyKeyValueSource
import com.maymoney.app.domain.migration.LegacyMigrationStatus
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * مهاجرت یک‌بارهٔ kv_store با منبع و نویسندهٔ جعلی (بدون Android): نمونهٔ کامل، تکرارپذیری، برگشت با شکست و گزارش.
 * نویسندهٔ جعلی همان نگاشت‌گرهای Entity و ردیف‌های سند مرکب را به کار می‌برد تا رفت‌وبرگشت واقعی بررسی شود.
 */
class LegacyDataMigratorImplTest {

    private class FakeSource(private val values: Map<String, String>) : LegacyKeyValueSource {
        var reads = 0
        override suspend fun readAll(): Map<String, String> { reads += 1; return values }
    }

    private class FakeWriter : NativeSnapshotWriter {
        var tables: Map<String, List<Any>> = emptyMap()
        var values: Map<String, String> = emptyMap()
        var failAfterAccounts = false
        var dropLegs = false
        var writeAllCalls = 0

        override suspend fun clearAll() { tables = emptyMap(); values = emptyMap() }

        override suspend fun writeAll(snapshot: LegacySnapshot) {
            writeAllCalls += 1
            val out = LinkedHashMap<String, List<Any>>()
            out[NativeTableNames.ACCOUNTS] = snapshot.accounts.map { it.toEntity() }
            tables = out.toMap()
            if (failAfterAccounts) error("disk full")
            val txRows = snapshot.transactions.mapIndexed { i, t -> t.toEntity().copy(rowId = i + 1L) }
            out[NativeTableNames.TRANSACTIONS] = txRows
            out[NativeTableNames.TRANSACTION_LEGS] =
                if (dropLegs) emptyList() else snapshot.transactions.flatMapIndexed { i, t -> t.toLegEntities(i + 1L) }
            out[NativeTableNames.CHEQUES] = snapshot.cheques.map { it.toEntity() }
            out[NativeTableNames.LOANS] = snapshot.loans.map { it.toEntity() }
            out[NativeTableNames.INSTALLMENTS] = snapshot.installments.map { it.toEntity() }
            out[NativeTableNames.BUDGETS] = snapshot.budgets.map { it.toEntity() }
            out[NativeTableNames.FISCAL_YEARS] = snapshot.fiscalYears.map { it.toEntity() }
            out[NativeTableNames.SHORTCUTS] = snapshot.shortcuts.map { it.toEntity() }
            out[NativeTableNames.RECURRING_RULES] = snapshot.recurringRules.map { it.toEntity() }
            out[NativeTableNames.BANK_SMS] = snapshot.bankSms.map { it.toEntity() }
            out[NativeTableNames.USER_PROFILE] = listOfNotNull(snapshot.userProfile?.toEntity())
            out[NativeTableNames.CATALOG_ITEMS] = snapshot.catalogItems.map { it.toEntity() }
            out[NativeTableNames.CATALOG_META] = snapshot.catalogMeta.map { it.toEntity() }
            tables = out.toMap()
            values = values + snapshot.storedValues.associate { it.storageKey to it.rawValue }
        }

        override suspend fun countAll(): Map<String, Int> = ALL_TABLES.associateWith { name ->
            if (name == NativeTableNames.STORED_VALUES) values.size else tables[name]?.size ?: 0
        }

        override suspend fun readValue(storageKey: String): String? = values[storageKey]

        override suspend fun writeValue(storageKey: String, rawValue: String) { values = values + (storageKey to rawValue) }

        @Suppress("UNCHECKED_CAST")
        fun rebuiltTransactions() = (tables[NativeTableNames.TRANSACTIONS] as List<TransactionEntity>).let { rows ->
            val legs = (tables[NativeTableNames.TRANSACTION_LEGS] as List<TransactionLegEntity>).groupBy { it.transactionId }
            rows.map { it.toDomain(legs[it.rowId].orEmpty()) }
        }
    }

    /** مثل تراکنش SQLite: با هر استثنا وضعیت قبل از بلوک برمی‌گردد. */
    private class SnapshotRunner(private val writer: FakeWriter) : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) {
            val savedTables = writer.tables
            val savedValues = writer.values
            try {
                block()
            } catch (e: Throwable) {
                writer.tables = savedTables
                writer.values = savedValues
                throw e
            }
        }
    }

    private val defaultAccounts: String by lazy {
        val script = listOf(
            "../webview-reference/assets/src/scripts/000-default-accounts.js",
            "webview-reference/assets/src/scripts/000-default-accounts.js",
        ).map(::File).first { it.exists() }.readText()
        val start = script.indexOf("var DEFAULTS = ") + "var DEFAULTS = ".length
        script.substring(start, script.indexOf("];", start) + 1)
    }

    private val compoundTransactions = """[
        {"id":1,"documentNumber":1,"title":"خرید","amount":250000,"date":"1404/01/05","type":"expense","account":"بانک ملی","category":"خرید روزانه و سوپرمارکت"},
        {"id":77,"documentNumber":"12","amount":3000000,"date":"1404/05/01","type":"expense","isCompound":true,
         "compoundSources":[{"id":"src-1","account":"خرید روزانه و سوپرمارکت","amount":1000000,"description":"برگشت وجه"},
                            {"id":"src-2","account":"رستوران و فست‌فود","amount":2000000}],
         "compoundDestinations":[{"id":"dst-1","account":"بانک ملی","amount":3000000}],"reversedByDocNumber":null},
        {"id":"tx-3","amount":850000,"date":"1404/02/02","type":"income","method":"check","check":{"number":"55","status":"pending"}}
    ]"""

    private fun sample(): Map<String, String> = linkedMapOf(
        "hesabno:accounts_v5" to defaultAccounts,
        "hesabno:accounts" to """[{"id":"acc-gd","name":"بانک پاسارگاد","parentId":null}]""",
        "hesabno:transactions" to compoundTransactions,
        "hesabno:loans" to """[{"id":9,"type":"purchase","name":"یخچال","amount":90000000,"installmentsCount":2}]""",
        "hesabno:installments" to """[{"id":901,"loanId":9,"installmentNumber":1,"amount":45000000,"dueDate":"1404/03/01","status":"paid"},
                                      {"id":902,"loanId":9,"installmentNumber":2,"amount":45000000,"dueDate":"1404/04/01","status":"pending"}]""",
        "hesabno:checks" to """[{"id":"c1","amount":5000000,"dueDate":"1404/02/01"}]""",
        "hesabno:budgets" to """[{"id":1,"category":"رستوران و فست‌فود","amount":1000000}]""",
        "hesabno:fiscal_years" to """[{"id":"fy-1","name":"1404"}]""",
        "hesabno:shortcuts" to """[{"id":1,"title":"قهوه"}]""",
        "hesabno:recurring_rules" to "[]",
        "hesabno:payambank:inbox" to """[{"id":"s1","date":"1404/01/01","body":"برداشت"}]""",
        "hesabno:user_profile" to """{"fullName":"کاربر آزمایشی","plan":"free"}""",
        "hesabno:projects" to """["خانه","سفر"]""",
        "hesabno:familyMembers" to """["سارا"]""",
        "hesabno:family_members" to """["علی"]""",
        "hesabno:projectMeta" to """{"خانه":{"icon":"🏠"}}""",
        "hesabno:active_fiscal_year_id" to "fy-1",
        "hesabno:currency" to "toman",
    )

    private val expectedCounts = mapOf(
        "accounts" to 198, "transactions" to 3, "transaction_legs" to 3, "cheques" to 1, "loans" to 1,
        "installments" to 2, "budgets" to 1, "fiscal_years" to 1, "shortcuts" to 1, "recurring_rules" to 0,
        "bank_sms" to 1, "user_profile" to 1, "catalog_items" to 4, "catalog_meta" to 1, "stored_values" to 2,
    )

    @Test
    fun fullSampleMigratesEveryKeyLosslesslyWithCountsAndContentHash() = runBlocking {
        val values = sample()
        val original = LinkedHashMap(values)
        val source = FakeSource(values)
        val writer = FakeWriter()
        val migrator = LegacyDataMigratorImpl(source, writer, SnapshotRunner(writer)) { 1_700_000_000_000L }

        val report = migrator.migrate()

        assertEquals(LegacyMigrationStatus.MIGRATED, report.status)
        assertEquals(expectedCounts, report.tableCounts)
        assertEquals(18, report.sourceKeyCount)
        assertTrue(report.rawFallbackKeys.isEmpty())
        assertEquals(LegacyContentHasher.sha256Hex(original), report.sourceSha256)
        assertTrue(Regex("[0-9a-f]{64}").matches(report.sourceSha256))
        assertEquals(1_700_000_000_000L, report.migratedAtMillis)
        assertEquals(report, migrator.lastReport())
        assertEquals(1, source.reads)
        assertEquals(original, values)

        val rebuilt = writer.rebuiltTransactions().map(TransactionJsonMapper::toJson)
        assertEquals(LegacyJson.parseToJsonElement(compoundTransactions), JsonArray(rebuilt))

        @Suppress("UNCHECKED_CAST")
        val accounts = (writer.tables.getValue("accounts") as List<com.maymoney.app.data.local.entity.AccountEntity>)
            .map { it.toDomain() }
        val v5 = accounts.filter { it.sourceKey == "hesabno:accounts_v5" }.sortedBy { it.position }
        assertEquals(197, v5.size)
        assertEquals(LegacyJson.parseToJsonElement(defaultAccounts), JsonArray(v5.map(AccountJsonMapper::toJson)))
        assertEquals(listOf("hesabno:accounts"), accounts.filter { it.name == "بانک پاسارگاد" }.map { it.sourceKey })
        assertEquals("fy-1", writer.values["hesabno:active_fiscal_year_id"])
    }

    @Test
    fun rerunIsIdempotentAndForceReimportsWithoutDuplicates() = runBlocking {
        val source = FakeSource(sample())
        val writer = FakeWriter()
        val migrator = LegacyDataMigratorImpl(source, writer, SnapshotRunner(writer)) { 1L }

        val first = migrator.migrate()
        val second = migrator.migrate()
        assertEquals(LegacyMigrationStatus.ALREADY_MIGRATED, second.status)
        assertEquals(first.copy(status = LegacyMigrationStatus.ALREADY_MIGRATED), second)
        assertEquals(1, writer.writeAllCalls)
        assertEquals(1, source.reads)

        val forced = migrator.migrate(force = true)
        assertEquals(LegacyMigrationStatus.MIGRATED, forced.status)
        assertEquals(first.tableCounts, forced.tableCounts)
        assertEquals(first.sourceSha256, forced.sourceSha256)
        assertEquals(expectedCounts, writer.countAll().minus("stored_values").plus("stored_values" to writer.values.size - 1))
    }

    @Test
    fun anyFailureRollsBackEverythingAndRecordsNoMarker() = runBlocking {
        val writer = FakeWriter()
        writer.failAfterAccounts = true
        val freshSource = FakeSource(sample())
        val migrator = LegacyDataMigratorImpl(freshSource, writer, SnapshotRunner(writer))
        try {
            migrator.migrate()
            fail("migration should fail")
        } catch (expected: IllegalStateException) {
            assertEquals("disk full", expected.message)
        }
        assertTrue(writer.countAll().values.all { it == 0 })
        assertNull(migrator.lastReport())

        writer.failAfterAccounts = false
        val good = migrator.migrate()
        val before = writer.tables to writer.values
        val changed = sample() + ("hesabno:currency" to "rial")
        writer.failAfterAccounts = true
        val second = LegacyDataMigratorImpl(FakeSource(changed), writer, SnapshotRunner(writer))
        try {
            second.migrate(force = true)
            fail("forced migration should fail")
        } catch (expected: IllegalStateException) {
            assertEquals("disk full", expected.message)
        }
        assertEquals(before, writer.tables to writer.values)
        assertEquals(good, second.lastReport())
    }

    @Test
    fun rowCountMismatchAbortsTheTransaction() = runBlocking {
        val writer = FakeWriter()
        writer.dropLegs = true
        val migrator = LegacyDataMigratorImpl(FakeSource(sample()), writer, SnapshotRunner(writer))
        try {
            migrator.migrate()
            fail("count mismatch must abort")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("row count mismatch"))
        }
        assertTrue(writer.countAll().values.all { it == 0 })
        assertNull(migrator.lastReport())
    }

    @Test
    fun malformedOrPartiallyMappableKeysAreKeptRawAndTheHashTracksContent() = runBlocking {
        val values = sample() + mapOf(
            "hesabno:transactions" to "{not json",
            "hesabno:checks" to """[{"id":"c1","amount":5},null,7]""",
            "hesabno:user_profile" to "null",
        )
        val writer = FakeWriter()
        val report = LegacyDataMigratorImpl(FakeSource(values), writer, SnapshotRunner(writer)).migrate()

        assertEquals(listOf("hesabno:checks", "hesabno:transactions", "hesabno:user_profile"), report.rawFallbackKeys.sorted())
        assertEquals(0, report.tableCounts["transactions"])
        assertEquals(1, report.tableCounts["cheques"])
        assertEquals(0, report.tableCounts["user_profile"])
        assertEquals("{not json", writer.values["hesabno:transactions"])
        assertEquals("null", writer.values["hesabno:user_profile"])
        assertEquals("""[{"id":"c1","amount":5},null,7]""", writer.values["native:legacy_raw:hesabno:checks"])
        assertEquals(5, report.tableCounts["stored_values"])

        assertNotEquals(LegacyContentHasher.sha256Hex(sample()), report.sourceSha256)
        assertEquals(LegacyContentHasher.sha256Hex(sample()), LegacyContentHasher.sha256Hex(sample().toList().reversed().toMap()))
        assertNotEquals(
            LegacyContentHasher.sha256Hex(mapOf("ab" to "c")),
            LegacyContentHasher.sha256Hex(mapOf("a" to "bc")),
        )
    }

    @Test
    fun clearNativeDataUndoesTheMigrationAndLeavesTheSourceUntouched() = runBlocking {
        val values = sample()
        val original = LinkedHashMap(values)
        val writer = FakeWriter()
        val migrator = LegacyDataMigratorImpl(FakeSource(values), writer, SnapshotRunner(writer))
        migrator.migrate()

        migrator.clearNativeData()
        assertTrue(writer.countAll().values.all { it == 0 })
        assertNull(migrator.lastReport())
        assertEquals(original, values)

        assertEquals(LegacyMigrationStatus.MIGRATED, migrator.migrate().status)
        assertEquals(expectedCounts, migrator.lastReport()!!.tableCounts)
    }

    @Test
    fun reportSurvivesItsJsonEncoding() = runBlocking {
        val writer = FakeWriter()
        val report = LegacyDataMigratorImpl(FakeSource(sample()), writer, SnapshotRunner(writer)) { 42L }.migrate()
        val encoded = writer.values.getValue(LegacyStorageKeys.MIGRATION_MARKER)
        assertEquals(report, LegacyMigrationReportCodec.decode(encoded))
        assertEquals(15, LegacyJson.parseToJsonElement(encoded).let { it as kotlinx.serialization.json.JsonObject }
            .getValue("tableCounts").let { (it as kotlinx.serialization.json.JsonObject).size })
    }

    private companion object {
        val ALL_TABLES = listOf(
            NativeTableNames.ACCOUNTS, NativeTableNames.TRANSACTIONS, NativeTableNames.TRANSACTION_LEGS,
            NativeTableNames.CHEQUES, NativeTableNames.LOANS, NativeTableNames.INSTALLMENTS, NativeTableNames.BUDGETS,
            NativeTableNames.FISCAL_YEARS, NativeTableNames.SHORTCUTS, NativeTableNames.RECURRING_RULES,
            NativeTableNames.BANK_SMS, NativeTableNames.USER_PROFILE, NativeTableNames.CATALOG_ITEMS,
            NativeTableNames.CATALOG_META, NativeTableNames.STORED_VALUES,
        )
    }
}
