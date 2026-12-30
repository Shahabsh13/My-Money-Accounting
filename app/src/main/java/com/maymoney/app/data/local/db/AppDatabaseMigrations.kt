package com.maymoney.app.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.maymoney.app.data.local.query.AccountLinkSql
import com.maymoney.app.data.local.query.SideLinkRow
import com.maymoney.app.domain.model.AccountLinkCounts
import com.maymoney.app.domain.model.AccountLinkTarget
import com.maymoney.app.domain.model.DocumentAccountRefs
import com.maymoney.app.domain.model.LegAccountRef
import com.maymoney.app.domain.usecase.ledger.AccountLinkResolver

/**
 * مهاجرت‌های صریح [AppDatabase] (هرگز `fallbackToDestructiveMigration`؛ `maymoney.db` دادهٔ واقعی مالک است).
 *
 * **۱ ⇒ ۲ (B155):** ستون‌های شناسهٔ سرفصل کنار نام‌ها (`transactions.accountId`، `destinationAccountId`، `categoryId`، `feeAccountId`،
 * `checkLinkedBankId` و `transaction_legs.accountId`) با ایندکس، سپس پرکردن آن‌ها از نام‌ها با همان قاعدهٔ زمان اجرا
 * ([AccountLinkResolver]: نام تکراری با فیلد و نوع سند جدا می‌شود؛ اگر باز مبهم بود شناسه null می‌ماند و رفتار با نام است). هیچ
 * ستون یا سطری حذف یا عوض نمی‌شود؛ نام‌ها دست نمی‌خورند.
 *
 * **۲ ⇒ ۳ (B156):** ستون شناسهٔ سرفصل کنار نام‌های سرفصل بیرون از اسناد (`budgets.categoryId`؛ `recurring_rules.categoryId`،
 * `fromAccountId`، `toAccountId`؛ `shortcuts.fromAccountId`، `toAccountId`؛ `loans.destinationAccountId`، `downPaymentAccountId`،
 * `lotteryReceivedAccountId`، `upfrontFeeAccountId`؛ `installments.paidFromAccountId`) و `fiscal_years.archivedAccountLinksJson` برای اسناد
 * بایگانی سال‌های بسته، سپس پرکردن با همان [AccountLinkResolver] ([SideLinkFields]، [ArchivedDocumentLinks]). هیچ ستون یا سطری حذف یا
 * عوض نمی‌شود؛ نام‌ها و JSON بایگانی دست نمی‌خورند.
 *
 * **۳ ⇒ ۴ (فاز D، D-1):** فقط جدول تازهٔ `device_preferences` (تنظیم‌های همین دستگاه که پیش‌تر SharedPreferences بودند). هیچ جدول، ستون
 * یا سطر موجودی دست نمی‌خورد؛ مقدارهای SharedPreferences پس از باز شدن پایگاه یک‌بار منتقل می‌شوند (`AppContainer.devicePreferences`).
 */
object AppDatabaseMigrations {
    /** آخرین شمارش پرکردن شناسه‌ها در این فرایند (فقط برای آزمون/گزارش؛ ذخیره نمی‌شود). */
    @Volatile
    var lastLinkCounts: AccountLinkCounts? = null
        private set

    private val TRANSACTION_COLUMNS = listOf("accountId", "destinationAccountId", "categoryId", "feeAccountId", "checkLinkedBankId")

    /** دستورهای شِمای ۱ ⇒ ۲ (ستون‌ها و ایندکس‌ها با همان نام‌های Room؛ آزمون JVM همین فهرست را با شِمای `2.json` می‌سنجد). */
    val SCHEMA_1_2: List<String> = TRANSACTION_COLUMNS.flatMap { column ->
        listOf(
            "ALTER TABLE `transactions` ADD COLUMN `$column` TEXT",
            "CREATE INDEX IF NOT EXISTS `index_transactions_$column` ON `transactions` (`$column`)",
        )
    } + listOf(
        "ALTER TABLE `transaction_legs` ADD COLUMN `accountId` TEXT",
        "CREATE INDEX IF NOT EXISTS `index_transaction_legs_accountId` ON `transaction_legs` (`accountId`)",
    )

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            SCHEMA_1_2.forEach(db::execSQL)
            lastLinkCounts = backfill(db)
        }
    }

    /** ستون‌های تازهٔ نسخهٔ ۳ (جدول ⇒ ستون‌ها). */
    val SIDE_COLUMNS_3: List<Pair<String, String>> = listOf(
        "budgets" to "categoryId",
        "recurring_rules" to "categoryId",
        "recurring_rules" to "fromAccountId",
        "recurring_rules" to "toAccountId",
        "shortcuts" to "fromAccountId",
        "shortcuts" to "toAccountId",
        "loans" to "destinationAccountId",
        "loans" to "downPaymentAccountId",
        "loans" to "lotteryReceivedAccountId",
        "loans" to "upfrontFeeAccountId",
        "installments" to "paidFromAccountId",
        "fiscal_years" to "archivedAccountLinksJson",
    )

    /** دستورهای شِمای ۲ ⇒ ۳ (آزمون JVM همین فهرست را با شِمای `3.json` می‌سنجد). */
    val SCHEMA_2_3: List<String> = SIDE_COLUMNS_3.map { (table, column) -> "ALTER TABLE `$table` ADD COLUMN `$column` TEXT" }

    /** آخرین شمارش پرکردن شناسه‌های نسخهٔ ۳ (فقط برای آزمون/گزارش). */
    @Volatile
    var lastSideLinkCounts: AccountLinkCounts? = null
        private set

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            SCHEMA_2_3.forEach(db::execSQL)
            lastSideLinkCounts = backfillSide(rawQuery(db)) { sql, args -> db.execSQL(sql, args) }
        }
    }

    /** دستورهای شِمای ۳ ⇒ ۴ (همان متن Room در شِمای `4.json`؛ آزمون JVM می‌سنجد). */
    val SCHEMA_3_4: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `device_preferences` (`prefKey` TEXT NOT NULL, `prefValue` TEXT NOT NULL, `extraJson` TEXT, PRIMARY KEY(`prefKey`))",
    )

    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            SCHEMA_3_4.forEach(db::execSQL)
        }
    }

    /** همهٔ مهاجرت‌ها به ترتیب، برای `Room.databaseBuilder(...).addMigrations(...)`. */
    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

    private fun rawQuery(db: SupportSQLiteDatabase): (String) -> List<Array<Any?>> = { sql ->
        db.query(sql).use { c ->
            val rows = ArrayList<Array<Any?>>()
            while (c.moveToNext()) {
                rows += Array(c.columnCount) { i ->
                    when (c.getType(i)) {
                        android.database.Cursor.FIELD_TYPE_NULL -> null
                        android.database.Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                        else -> c.getString(i)
                    }
                }
            }
            rows
        }
    }

    /**
     * B156: پرکردن شناسه‌های نام‌های بیرون از اسناد و اسناد بایگانی سال‌های بسته با همان متن SQL و همان قاعده (مستقل از رابط پایگاه، تا
     * آزمون JVM همین کد را روی SQLite واقعی اجرا کند). شمارش فقط نام‌های بیرون از اسناد است.
     */
    fun backfillSide(query: (String) -> List<Array<Any?>>, exec: (String, Array<Any?>) -> Unit): AccountLinkCounts {
        fun Any?.text(): String? = this?.toString()
        fun Any?.long(): Long = (this as? Number)?.toLong() ?: this.toString().toLong()
        val resolver = AccountLinkResolver(query(AccountLinkSql.TARGETS).map { AccountLinkTarget(it[0].text(), it[1].text(), it[2].text()) })
        val rows = query(AccountLinkSql.SIDE_LINKS).map { r -> SideLinkRow(r[0].long(), r[1].text().orEmpty(), r[2].text(), r[3].text(), r[4].text()) }
        val plan = resolver.relinkFields(SideLinkFields.refs(rows))
        for (ref in plan.changed) {
            val sql = AccountLinkSql.SIDE_SET_BY_SLOT[ref.slot] ?: error("unknown link slot: ${ref.slot}")
            exec(AccountLinkSql.positional(sql), arrayOf(ref.id, ref.rowId))
        }
        for (r in query(AccountLinkSql.ARCHIVES)) {
            val linksJson = r[2].text()
            val (links, _) = ArchivedDocumentLinks.link(r[1].text(), linksJson, resolver)
            if (links != linksJson) exec(AccountLinkSql.positional(AccountLinkSql.SET_ARCHIVE_LINKS), arrayOf(links, r[0].long()))
        }
        return plan.counts
    }

    /** پرکردن شناسه‌ها روی پایگاه خام اندروید. */
    fun backfill(db: SupportSQLiteDatabase): AccountLinkCounts = backfill(query = rawQuery(db), exec = { sql, args -> db.execSQL(sql, args) })

    /**
     * پرکردن شناسه‌ها با همان متن SQL و همان قاعدهٔ [AccountLinker] ([AccountLinkResolver])، مستقل از رابط پایگاه ([query] سطرها را
     * به ترتیب ستون‌ها، [exec] دستور با پارامترهای جایگاهی) تا آزمون JVM همین کد را روی SQLite واقعی اجرا کند.
     */
    fun backfill(query: (String) -> List<Array<Any?>>, exec: (String, Array<Any?>) -> Unit): AccountLinkCounts {
        fun Any?.text(): String? = this?.toString()
        fun Any?.long(): Long = (this as? Number)?.toLong() ?: this.toString().toLong()
        val targets = query(AccountLinkSql.TARGETS).map { AccountLinkTarget(it[0].text(), it[1].text(), it[2].text()) }
        val documents = query(AccountLinkSql.DOCUMENTS).map { r ->
            DocumentAccountRefs(
                rowId = r[0].long(), type = r[1].text(), hasCheck = r[2] != null && r[2].long() != 0L,
                account = r[3].text(), destinationAccount = r[4].text(), category = r[5].text(), feeAccount = r[6].text(), checkLinkedBank = r[7].text(),
                accountId = r[8].text(), destinationAccountId = r[9].text(), categoryId = r[10].text(), feeAccountId = r[11].text(), checkLinkedBankId = r[12].text(),
            )
        }
        val legs = query(AccountLinkSql.LEGS).map { r -> LegAccountRef(r[0].long(), r[1].text().orEmpty(), r[2].text(), r[3].text(), r[4].text()) }
        val plan = AccountLinkResolver(targets).relink(documents, legs)
        for (d in plan.documents) {
            exec(AccountLinkSql.SET_DOCUMENT_POSITIONAL, arrayOf(d.accountId, d.destinationAccountId, d.categoryId, d.feeAccountId, d.checkLinkedBankId, d.rowId))
        }
        for (l in plan.legs) exec(AccountLinkSql.SET_LEG_POSITIONAL, arrayOf(l.accountId, l.rowId))
        return plan.counts
    }
}
