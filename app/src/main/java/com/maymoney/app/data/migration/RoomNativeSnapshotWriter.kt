package com.maymoney.app.data.migration

import com.maymoney.app.data.local.dao.LinkingTransactionDao
import com.maymoney.app.data.local.dao.LinkingTransactionLegDao
import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.TransactionRepositoryImpl

/** پیاده‌سازی Room برای [NativeSnapshotWriter]؛ فقط روی `maymoney_native.db` کار می‌کند. */
class RoomNativeSnapshotWriter(
    private val database: AppDatabase,
    transactionRunner: TransactionRunner,
) : NativeSnapshotWriter {
    private val linker = AccountLinker(database.accountLinkDao())

    /** B155: اسناد با پیوند شناسهٔ سرفصل نوشته می‌شوند (سرفصل‌ها پیش از اسناد در همان تراکنش نوشته می‌شوند). */
    private val transactions = TransactionRepositoryImpl(
        LinkingTransactionDao(database.transactionDao(), database.accountLinkDao(), linker),
        LinkingTransactionLegDao(database.transactionLegDao(), linker),
        transactionRunner,
    )

    override suspend fun clearAll() {
        database.transactionLegDao().deleteAll()
        database.transactionDao().deleteAll()
        database.accountDao().deleteAll()
        database.chequeDao().deleteAll()
        database.loanDao().deleteAll()
        database.installmentDao().deleteAll()
        database.budgetDao().deleteAll()
        database.fiscalYearDao().deleteAll()
        database.shortcutDao().deleteAll()
        database.recurringRuleDao().deleteAll()
        database.bankSmsDao().deleteAll()
        database.userProfileDao().deleteAll()
        database.catalogItemDao().deleteAll()
        database.catalogMetaDao().deleteAll()
        database.storedValueDao().deleteAll()
    }

    override suspend fun writeAll(snapshot: LegacySnapshot) {
        database.accountDao().insertAll(snapshot.accounts.map { it.toEntity() })
        transactions.replaceAll(snapshot.transactions)
        database.chequeDao().insertAll(snapshot.cheques.map { it.toEntity() })
        database.loanDao().insertAll(snapshot.loans.map { it.toEntity() })
        database.installmentDao().insertAll(snapshot.installments.map { it.toEntity() })
        database.budgetDao().insertAll(snapshot.budgets.map { it.toEntity() })
        database.fiscalYearDao().insertAll(snapshot.fiscalYears.map { it.toEntity() })
        database.shortcutDao().insertAll(snapshot.shortcuts.map { it.toEntity() })
        database.recurringRuleDao().insertAll(snapshot.recurringRules.map { it.toEntity() })
        database.bankSmsDao().insertAll(snapshot.bankSms.map { it.toEntity() })
        snapshot.userProfile?.let { database.userProfileDao().upsert(it.toEntity()) }
        database.catalogItemDao().insertAll(snapshot.catalogItems.map { it.toEntity() })
        database.catalogMetaDao().insertAll(snapshot.catalogMeta.map { it.toEntity() })
        database.storedValueDao().upsertAll(snapshot.storedValues.map { it.toEntity() })
        // B156: نام‌های سرفصل بیرون از اسناد (بودجه، دوره‌ای، میانبر، وام، قسط) و اسناد بایگانی سال‌های بسته هم با شناسه.
        linker.relinkSideTables()
        linker.relinkArchives()
    }

    override suspend fun countAll(): Map<String, Int> = linkedMapOf(
        NativeTableNames.ACCOUNTS to database.accountDao().count(),
        NativeTableNames.TRANSACTIONS to database.transactionDao().count(),
        NativeTableNames.TRANSACTION_LEGS to database.transactionLegDao().count(),
        NativeTableNames.CHEQUES to database.chequeDao().count(),
        NativeTableNames.LOANS to database.loanDao().count(),
        NativeTableNames.INSTALLMENTS to database.installmentDao().count(),
        NativeTableNames.BUDGETS to database.budgetDao().count(),
        NativeTableNames.FISCAL_YEARS to database.fiscalYearDao().count(),
        NativeTableNames.SHORTCUTS to database.shortcutDao().count(),
        NativeTableNames.RECURRING_RULES to database.recurringRuleDao().count(),
        NativeTableNames.BANK_SMS to database.bankSmsDao().count(),
        NativeTableNames.USER_PROFILE to database.userProfileDao().count(),
        NativeTableNames.CATALOG_ITEMS to database.catalogItemDao().count(),
        NativeTableNames.CATALOG_META to database.catalogMetaDao().count(),
        NativeTableNames.STORED_VALUES to database.storedValueDao().count(),
    )

    override suspend fun readValue(storageKey: String): String? = database.storedValueDao().get(storageKey)?.rawValue

    override suspend fun writeValue(storageKey: String, rawValue: String) =
        database.storedValueDao().upsert(StoredValueEntity(storageKey, rawValue))
}
