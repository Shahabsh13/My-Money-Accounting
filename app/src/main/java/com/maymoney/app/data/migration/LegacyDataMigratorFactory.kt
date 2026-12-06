package com.maymoney.app.data.migration

import android.content.Context
import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.legacy.SqliteLegacyKeyValueSource
import com.maymoney.app.domain.migration.LegacyDataMigrator

/**
 * ساخت مهاجر یک‌باره با منبع واقعی نسخهٔ WebView.
 *
 * دیتابیس WebView ([AppDatabase.LEGACY_WEBVIEW_DATABASE_NAME]) فقط با [SqliteLegacyKeyValueSource] و فقط-خواندنی
 * باز می‌شود؛ همهٔ نوشتن‌ها در دیتابیس Native ([AppDatabase.DATABASE_NAME]) و در یک تراکنش انجام می‌شوند.
 */
object LegacyDataMigratorFactory {
    /** مهاجر را برای [context] می‌سازد؛ مسیر دیتابیس WebView همان مسیر پیش‌فرض `getDatabasePath` است. */
    fun create(context: Context, database: AppDatabase, transactionRunner: TransactionRunner): LegacyDataMigrator =
        LegacyDataMigratorImpl(
            source = SqliteLegacyKeyValueSource(context.getDatabasePath(AppDatabase.LEGACY_WEBVIEW_DATABASE_NAME)),
            writer = RoomNativeSnapshotWriter(database, transactionRunner),
            transactionRunner = transactionRunner,
        )
}
