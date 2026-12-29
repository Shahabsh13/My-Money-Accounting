package com.maymoney.app.data.backup

import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.migration.LegacySnapshot
import com.maymoney.app.data.migration.LegacyStorageKeys

/** کل پایگاه Room ⇒ [LegacySnapshot] (وارون نوشتن `RoomNativeSnapshotWriter`) برای نوشتن‌های پشتیبان روی نگاشت localStorage. */
class RoomLegacySnapshotReader(private val database: AppDatabase) {
    suspend fun read(): LegacySnapshot {
        val legs = database.transactionLegDao().getAll().groupBy { it.transactionId }
        val catalogKeys = listOf(LegacyStorageKeys.PROJECTS, LegacyStorageKeys.FAMILY_MEMBERS, LegacyStorageKeys.FAMILY_MEMBERS_LEGACY)
        val metaKeys = listOf(LegacyStorageKeys.PROJECT_META, LegacyStorageKeys.FAMILY_MEMBER_META)
        return LegacySnapshot(
            accounts = database.accountDao().getAll().map { it.toDomain() },
            transactions = database.transactionDao().getAll().map { it.toDomain(legs[it.rowId].orEmpty()) },
            cheques = database.chequeDao().getAll().map { it.toDomain() },
            loans = database.loanDao().getAll().map { it.toDomain() },
            installments = database.installmentDao().getAll().map { it.toDomain() },
            budgets = database.budgetDao().getAll().map { it.toDomain() },
            fiscalYears = database.fiscalYearDao().getAll().map { it.toDomain() },
            shortcuts = database.shortcutDao().getAll().map { it.toDomain() },
            recurringRules = database.recurringRuleDao().getAll().map { it.toDomain() },
            bankSms = database.bankSmsDao().getAll().map { it.toDomain() },
            userProfile = database.userProfileDao().get()?.toDomain(),
            catalogItems = catalogKeys.flatMap { k -> database.catalogItemDao().getBySource(k).map { it.toDomain() } },
            catalogMeta = metaKeys.flatMap { k -> database.catalogMetaDao().getBySource(k).map { it.toDomain() } },
            storedValues = database.storedValueDao().getAll().map { it.toDomain() },
            rawFallbackKeys = emptyList(),
        )
    }
}
