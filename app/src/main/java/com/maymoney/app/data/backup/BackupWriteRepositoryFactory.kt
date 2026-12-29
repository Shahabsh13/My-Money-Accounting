package com.maymoney.app.data.backup

import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.migration.RoomNativeSnapshotWriter
import com.maymoney.app.data.repository.BackupWriteRepositoryImpl
import com.maymoney.app.domain.repository.BackupWriteRepository
import com.maymoney.app.domain.repository.ExportedFilesWriteRepository

/**
 * ساخت [BackupWriteRepository] روی پایگاه Room همین ظرف (برش پشتیبان‌گیری نسخهٔ نصبی): خواندن کل پایگاه با [RoomLegacySnapshotReader] و
 * بازنویسی با همان [RoomNativeSnapshotWriter] آزمودهٔ مهاجرت و seed (مثل `LegacyDataMigratorFactory`، DI فقط این کارخانه را می‌شناسد).
 */
object BackupWriteRepositoryFactory {
    fun create(
        database: AppDatabase,
        transactionRunner: TransactionRunner,
        exported: ExportedFilesWriteRepository,
        defaults: () -> Map<String, String>,
    ): BackupWriteRepository {
        val reader = RoomLegacySnapshotReader(database)
        return BackupWriteRepositoryImpl(
            read = reader::read,
            writer = RoomNativeSnapshotWriter(database, transactionRunner),
            transactionRunner = transactionRunner,
            exported = exported,
            defaults = defaults,
        )
    }
}
