package com.maymoney.app.data.migration

import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.domain.migration.LegacyDataMigrator
import com.maymoney.app.domain.migration.LegacyKeyValueSource
import com.maymoney.app.domain.migration.LegacyMigrationReport
import com.maymoney.app.domain.migration.LegacyMigrationStatus

/**
 * پیاده‌سازی [LegacyDataMigrator]: منبع را فقط می‌خواند، همه را با [LegacySnapshotParser] تفکیک می‌کند و در یک
 * تراکنش ([TransactionRunner]) پاک‌سازی، نوشتن، تطبیق شمارش‌ها و ثبت نشانگر/گزارش را انجام می‌دهد. هر استثنا
 * (از جمله ناهمخوانی شمارش) کل تراکنش را برمی‌گرداند و نشانگری ثبت نمی‌شود.
 *
 * هنوز به هیچ Activity یا UI وصل نیست.
 */
class LegacyDataMigratorImpl(
    private val source: LegacyKeyValueSource,
    private val writer: NativeSnapshotWriter,
    private val transactionRunner: TransactionRunner,
    private val clock: () -> Long = System::currentTimeMillis,
) : LegacyDataMigrator {

    override suspend fun migrate(force: Boolean): LegacyMigrationReport {
        if (!force) lastReport()?.let { return it.copy(status = LegacyMigrationStatus.ALREADY_MIGRATED) }

        val values = source.readAll()
        val sourceHash = LegacyContentHasher.sha256Hex(values)
        val snapshot = LegacySnapshotParser.parse(values)
        var result: LegacyMigrationReport? = null

        transactionRunner.inTransaction {
            val previous = writer.readValue(LegacyStorageKeys.MIGRATION_MARKER)
            if (previous != null && !force) {
                result = LegacyMigrationReportCodec.decode(previous).copy(status = LegacyMigrationStatus.ALREADY_MIGRATED)
                return@inTransaction
            }
            writer.clearAll()
            writer.writeAll(snapshot)
            val expected = snapshot.expectedCounts()
            val actual = writer.countAll()
            check(actual == expected) { "row count mismatch after legacy migration: expected $expected, found $actual" }
            val report = LegacyMigrationReport(
                status = LegacyMigrationStatus.MIGRATED,
                migratedAtMillis = clock(),
                sourceKeyCount = values.size,
                sourceSha256 = sourceHash,
                tableCounts = actual,
                rawFallbackKeys = snapshot.rawFallbackKeys,
            )
            writer.writeValue(LegacyStorageKeys.MIGRATION_MARKER, LegacyMigrationReportCodec.encode(report))
            result = report
        }
        return checkNotNull(result)
    }

    override suspend fun lastReport(): LegacyMigrationReport? =
        writer.readValue(LegacyStorageKeys.MIGRATION_MARKER)?.let(LegacyMigrationReportCodec::decode)

    override suspend fun clearNativeData() = transactionRunner.inTransaction { writer.clearAll() }
}
