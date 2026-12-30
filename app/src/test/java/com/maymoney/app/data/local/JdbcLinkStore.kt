package com.maymoney.app.data.local

import com.maymoney.app.data.local.dao.AccountLinkDao
import com.maymoney.app.data.local.dao.AccountWriteDao
import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.dao.TransactionLegDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.local.query.AccountLinkSql
import com.maymoney.app.data.local.query.ArchiveLinkRow
import com.maymoney.app.data.local.query.SideLinkRow
import com.maymoney.app.data.local.query.TransactionFilterRow
import com.maymoney.app.data.local.query.TransactionListKeyRow
import com.maymoney.app.data.local.query.TransactionSortKeyRow
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.AccountLinkTarget
import com.maymoney.app.domain.model.DocumentAccountRefs
import com.maymoney.app.domain.model.LegAccountRef
import java.io.File
import java.lang.reflect.Modifier
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * B155: پایگاه SQLite واقعی (sqlite-jdbc) با جدول‌های `accounts`، `transactions` و `transaction_legs` ساخته‌شده از شِمای exportشدهٔ Room
 * (نسخهٔ [version]) و پیاده‌سازی DAOهایی که پیوند با شناسه لازم دارد. [AccountLinkDao] **همان متن** [AccountLinkSql] را اجرا می‌کند؛ بقیه
 * کوئری‌های سادهٔ همان معنای Room‌اند (مثل `JdbcTransactionDao`). برای آزمون‌هایی که بی Robolectric (و روی هر معماری) اجرا می‌شوند.
 */
class JdbcLinkStore(val version: Int) {
    val connection: Connection = DriverManager.getConnection("jdbc:sqlite::memory:")

    init {
        Class.forName("org.sqlite.JDBC")
        val db = schema(version)
        // B156: همهٔ جدول‌های شِما (نام‌های سرفصل بیرون از اسناد و بایگانی سال‌های بسته هم پیوند می‌خورند).
        for (table in db["entities"]!!.jsonArray.map { it.jsonObject["tableName"]!!.jsonPrimitive.content }) {
            val e = entity(db, table)
            exec(e["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            for (i in e["indices"]?.jsonArray.orEmpty()) exec(i.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
        }
    }

    fun exec(sql: String, args: Array<Any?> = emptyArray()) {
        connection.prepareStatement(sql).use { ps ->
            args.forEachIndexed { i, v -> ps.setObject(i + 1, v) }
            ps.executeUpdate()
        }
    }

    fun rows(sql: String): List<Array<Any?>> = connection.prepareStatement(sql).use { ps ->
        ps.executeQuery().use { rs ->
            val out = ArrayList<Array<Any?>>()
            while (rs.next()) out += Array(rs.metaData.columnCount) { rs.getObject(it + 1) }
            out
        }
    }

    /** ستون‌های جدول در پایگاه (`PRAGMA table_info`). */
    fun columnsOf(table: String): Set<String> = rows("PRAGMA table_info(`$table`)").map { it[1].toString() }.toSet()

    /** نام ایندکس‌های جدول (جز ایندکس خودکار SQLite). */
    fun indicesOf(table: String): Set<String> = rows("PRAGMA index_list(`$table`)").map { it[1].toString() }.filterNot { it.startsWith("sqlite_") }.toSet()

    private fun <T> query(sql: String, params: Map<String, Any?>, map: (ResultSet) -> T): List<T> {
        val values = ArrayList<Any?>()
        val text = Regex("(?<=[\\s(=,]):(\\w+)").replace(sql) { m ->
            when (val v = params.getValue(m.groupValues[1])) {
                is List<*> -> { values.addAll(v); v.joinToString { "?" }.ifEmpty { "NULL" } }
                else -> { values += v; "?" }
            }
        }
        connection.prepareStatement(text).use { ps ->
            values.forEachIndexed { i, v -> ps.setObject(i + 1, v) }
            if (!text.trimStart().startsWith("SELECT", ignoreCase = true)) {
                ps.executeUpdate()
                return emptyList()
            }
            ps.executeQuery().use { rs ->
                val out = ArrayList<T>()
                while (rs.next()) out += map(rs)
                return out
            }
        }
    }

    private fun update(sql: String, params: Map<String, Any?>) { query(sql, params) { } }

    private fun ResultSet.str(c: String): String? = getString(c)

    private fun <T : Any> read(rs: ResultSet, type: Class<T>): T {
        val fields = type.declaredFields.filter { !Modifier.isStatic(it.modifiers) }
        val ctor = type.declaredConstructors.first { it.parameterCount == fields.size }
        val args = fields.map { f ->
            val column = if (type == AccountEntity::class.java && f.name == "group") "accountGroup" else f.name
            val v = rs.getObject(column)
            when (f.type) {
                java.lang.Long::class.java, java.lang.Long.TYPE -> (v as Number?)?.toLong()
                java.lang.Integer::class.java, java.lang.Integer.TYPE -> (v as Number?)?.toInt()
                java.lang.Boolean::class.java, java.lang.Boolean.TYPE -> (v as Number?)?.let { it.toInt() != 0 }
                else -> v
            }
        }
        return type.cast(ctor.newInstance(*args.toTypedArray()))
    }

    /** درج سطر با بازتاب فیلدهای entity، فقط ستون‌هایی که در جدول هستند؛ rowId صفر ⇒ SQLite می‌سازد. */
    fun insert(table: String, row: Any): Long {
        val present = columnsOf(table)
        val fields = row.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
        val pairs = fields.mapNotNull { f ->
            val column = if (f.name == "group") "accountGroup" else f.name
            val value = f.get(row)
            if (column !in present || (column == "rowId" && value == 0L)) null else column to when (value) {
                is Boolean -> if (value) 1 else 0
                else -> value
            }
        }
        exec("INSERT INTO `$table` (${pairs.joinToString { "`${it.first}`" }}) VALUES (${pairs.joinToString { "?" }})", pairs.map { it.second }.toTypedArray())
        return rows("SELECT last_insert_rowid()").single()[0].let { (it as Number).toLong() }
    }

    fun transactions(): List<TransactionEntity> = query("SELECT * FROM transactions ORDER BY position", emptyMap()) { read(it, TransactionEntity::class.java) }
    fun legs(): List<TransactionLegEntity> =
        query("SELECT * FROM transaction_legs ORDER BY transactionId, side, position", emptyMap()) { read(it, TransactionLegEntity::class.java) }
    fun accounts(): List<AccountEntity> = query("SELECT * FROM accounts ORDER BY sourceKey, position", emptyMap()) { read(it, AccountEntity::class.java) }

    val runner: TransactionRunner = object : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) {
            connection.autoCommit = false
            try {
                block()
                connection.commit()
            } catch (e: Throwable) {
                connection.rollback()
                throw e
            } finally {
                connection.autoCommit = true
            }
        }
    }

    val linkDao: AccountLinkDao = object : AccountLinkDao {
        private fun doc(rs: ResultSet) = DocumentAccountRefs(
            rs.getLong("rowId"), rs.str("type"), rs.getInt("hasCheck") != 0, rs.str("account"), rs.str("destinationAccount"), rs.str("category"),
            rs.str("feeAccount"), rs.str("checkLinkedBank"), rs.str("accountId"), rs.str("destinationAccountId"), rs.str("categoryId"),
            rs.str("feeAccountId"), rs.str("checkLinkedBankId"),
        )
        private fun leg(rs: ResultSet) = LegAccountRef(rs.getLong("rowId"), rs.getString("side"), rs.str("type"), rs.str("account"), rs.str("accountId"))

        override suspend fun targets() = query(AccountLinkSql.TARGETS, emptyMap()) { AccountLinkTarget(it.str("id"), it.str("name"), it.str("group")) }
        override suspend fun allDocuments() = query(AccountLinkSql.DOCUMENTS, emptyMap(), ::doc)
        override suspend fun documents(rowIds: List<Long>) = query(AccountLinkSql.DOCUMENTS + " WHERE rowId IN (:rowIds)", mapOf("rowIds" to rowIds), ::doc)
        override suspend fun allLegs() = query(AccountLinkSql.LEGS, emptyMap(), ::leg)
        override suspend fun legs(rowIds: List<Long>) = query(AccountLinkSql.LEGS + " WHERE l.transactionId IN (:rowIds)", mapOf("rowIds" to rowIds), ::leg)
        override suspend fun setDocumentLinks(rowId: Long, accountId: String?, destinationAccountId: String?, categoryId: String?, feeAccountId: String?, checkLinkedBankId: String?) =
            update(AccountLinkSql.SET_DOCUMENT, mapOf("rowId" to rowId, "accountId" to accountId, "destinationAccountId" to destinationAccountId,
                "categoryId" to categoryId, "feeAccountId" to feeAccountId, "checkLinkedBankId" to checkLinkedBankId))
        override suspend fun setLegLink(rowId: Long, accountId: String?) = update(AccountLinkSql.SET_LEG, mapOf("rowId" to rowId, "accountId" to accountId))
        override suspend fun renameAccountField(id: String, name: String) = update(AccountLinkSql.RENAME_ACCOUNT, mapOf("id" to id, "name" to name))
        override suspend fun renameDestinationField(id: String, name: String) = update(AccountLinkSql.RENAME_DESTINATION, mapOf("id" to id, "name" to name))
        override suspend fun renameCategoryField(id: String, name: String) = update(AccountLinkSql.RENAME_CATEGORY, mapOf("id" to id, "name" to name))
        override suspend fun renameFeeAccountField(id: String, name: String) = update(AccountLinkSql.RENAME_FEE_ACCOUNT, mapOf("id" to id, "name" to name))
        override suspend fun renameCheckLinkedBankField(id: String, name: String) = update(AccountLinkSql.RENAME_CHECK_LINKED_BANK, mapOf("id" to id, "name" to name))
        override suspend fun renameLegs(id: String, name: String) = update(AccountLinkSql.RENAME_LEGS, mapOf("id" to id, "name" to name))
        override suspend fun compoundDocumentsLinkedTo(id: String) = query(AccountLinkSql.COMPOUND_LINKED_TO, mapOf("id" to id)) { read(it, TransactionEntity::class.java) }
        override suspend fun legsOf(transactionId: Long) = query(AccountLinkSql.LEGS_OF, mapOf("transactionId" to transactionId)) { read(it, TransactionLegEntity::class.java) }
        override suspend fun setCompoundLabels(rowId: Long, account: String?, destinationAccount: String?) =
            update(AccountLinkSql.SET_COMPOUND_LABELS, mapOf("rowId" to rowId, "account" to account, "destinationAccount" to destinationAccount))

        // ── B156: همان متن AccountLinkSql ──
        private fun rename(sql: String, id: String, name: String) = update(sql, mapOf("id" to id, "name" to name))
        private fun set(sql: String, rowId: Long, id: String?) = update(sql, mapOf("rowId" to rowId, "id" to id))
        override suspend fun renameAutoTitleCategory(id: String, name: String) = rename(AccountLinkSql.RENAME_AUTO_TITLE_CATEGORY, id, name)
        override suspend fun renameAutoTitleTransfer(id: String, name: String) = rename(AccountLinkSql.RENAME_AUTO_TITLE_TRANSFER, id, name)
        override suspend fun setCompoundLabelsAndTitle(rowId: Long, account: String?, destinationAccount: String?, title: String?) = update(
            AccountLinkSql.SET_COMPOUND_LABELS_AND_TITLE,
            mapOf("rowId" to rowId, "account" to account, "destinationAccount" to destinationAccount, "title" to title),
        )
        override suspend fun sideLinks() = query(AccountLinkSql.SIDE_LINKS, emptyMap()) {
            SideLinkRow(it.getLong("rowId"), it.getString("slot"), it.str("type"), it.str("name"), it.str("id"))
        }
        override suspend fun setBudgetCategory(rowId: Long, id: String?) = set(AccountLinkSql.SET_BUDGET_CATEGORY, rowId, id)
        override suspend fun setRecurringCategory(rowId: Long, id: String?) = set(AccountLinkSql.SET_RECURRING_CATEGORY, rowId, id)
        override suspend fun setRecurringFrom(rowId: Long, id: String?) = set(AccountLinkSql.SET_RECURRING_FROM, rowId, id)
        override suspend fun setRecurringTo(rowId: Long, id: String?) = set(AccountLinkSql.SET_RECURRING_TO, rowId, id)
        override suspend fun setShortcutFrom(rowId: Long, id: String?) = set(AccountLinkSql.SET_SHORTCUT_FROM, rowId, id)
        override suspend fun setShortcutTo(rowId: Long, id: String?) = set(AccountLinkSql.SET_SHORTCUT_TO, rowId, id)
        override suspend fun setLoanDestination(rowId: Long, id: String?) = set(AccountLinkSql.SET_LOAN_DESTINATION, rowId, id)
        override suspend fun setLoanDownPayment(rowId: Long, id: String?) = set(AccountLinkSql.SET_LOAN_DOWN_PAYMENT, rowId, id)
        override suspend fun setLoanLottery(rowId: Long, id: String?) = set(AccountLinkSql.SET_LOAN_LOTTERY, rowId, id)
        override suspend fun setLoanUpfrontFee(rowId: Long, id: String?) = set(AccountLinkSql.SET_LOAN_UPFRONT_FEE, rowId, id)
        override suspend fun setInstallmentPaidFrom(rowId: Long, id: String?) = set(AccountLinkSql.SET_INSTALLMENT_PAID_FROM, rowId, id)
        override suspend fun renameBudgets(id: String, name: String) = rename(AccountLinkSql.RENAME_BUDGETS, id, name)
        override suspend fun renameRecurring(id: String, name: String) = rename(AccountLinkSql.RENAME_RECURRING, id, name)
        override suspend fun renameShortcuts(id: String, name: String) = rename(AccountLinkSql.RENAME_SHORTCUTS, id, name)
        override suspend fun renameLoans(id: String, name: String) = rename(AccountLinkSql.RENAME_LOANS, id, name)
        override suspend fun renameInstallments(id: String, name: String) = rename(AccountLinkSql.RENAME_INSTALLMENTS, id, name)
        override suspend fun archives() = query(AccountLinkSql.ARCHIVES, emptyMap()) {
            ArchiveLinkRow(it.getLong("rowId"), it.str("transactionsJson"), it.str("linksJson"))
        }
        override suspend fun setArchiveLinks(rowId: Long, linksJson: String?) =
            update(AccountLinkSql.SET_ARCHIVE_LINKS, mapOf("rowId" to rowId, "linksJson" to linksJson))
        override suspend fun setArchive(rowId: Long, transactionsJson: String?, linksJson: String?) =
            update(AccountLinkSql.SET_ARCHIVE, mapOf("rowId" to rowId, "transactionsJson" to transactionsJson, "linksJson" to linksJson))
    }

    val transactionDao: TransactionDao = object : TransactionDao {
        override suspend fun insertAll(items: List<TransactionEntity>): List<Long> = items.map { insert("transactions", it) }
        override suspend fun getAll() = transactions()
        override suspend fun count() = rows("SELECT COUNT(*) FROM transactions").single()[0].let { (it as Number).toInt() }
        override suspend fun deleteAll() = exec("DELETE FROM transactions")
        override suspend fun getBetweenDates(fromDate: String, toDate: String): List<TransactionEntity> = error("not used")
        override suspend fun getWithEmbeddedCheck(): List<TransactionEntity> = error("not used")
        override suspend fun getCheckReplacementCandidates(): List<TransactionEntity> = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String): TransactionEntity? = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKeyRow> = error("not used")
        override suspend fun getByPositions(positions: List<Int>): List<TransactionEntity> = error("not used")
        override suspend fun getListKeys(): List<TransactionListKeyRow> = error("not used")
        override suspend fun getFilterFields(): List<TransactionFilterRow> = error("not used")
        override suspend fun searchPositions(raw: String, ascii: String, num: String): List<Int> = error("not used")
        override suspend fun getAt(position: Int) =
            query("SELECT * FROM transactions WHERE position = :position LIMIT 1", mapOf("position" to position)) { read(it, TransactionEntity::class.java) }.firstOrNull()
        override suspend fun getReferenceCandidates(): List<TransactionEntity> = error("not used")
        override suspend fun getByDocumentKeys(numbers: List<String>, ids: List<String>): List<TransactionEntity> = error("not used")
        override suspend fun update(item: TransactionEntity) {
            val fields = TransactionEntity::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) && it.name != "rowId" }.onEach { it.isAccessible = true }
            exec(
                "UPDATE transactions SET ${fields.joinToString { "`${it.name}` = ?" }} WHERE rowId = ?",
                (fields.map { f -> f.get(item).let { if (it is Boolean) (if (it) 1 else 0) else it } } + item.rowId).toTypedArray(),
            )
        }
        override suspend fun shiftPositions(from: Int, delta: Int) = exec("UPDATE transactions SET position = position + ? WHERE position >= ?", arrayOf(delta, from))
        override suspend fun deleteAt(position: Int) = exec("DELETE FROM transactions WHERE position = ?", arrayOf(position))
    }

    val legDao: TransactionLegDao = object : TransactionLegDao {
        override suspend fun insertAll(items: List<TransactionLegEntity>) { items.forEach { insert("transaction_legs", it) } }
        override suspend fun getAll() = legs()
        override suspend fun getForTransactions(transactionIds: List<Long>) = legs().filter { it.transactionId in transactionIds }
        override suspend fun count() = legs().size
        override suspend fun deleteAll() = exec("DELETE FROM transaction_legs")
        override suspend fun deleteForTransaction(transactionId: Long) = exec("DELETE FROM transaction_legs WHERE transactionId = ?", arrayOf(transactionId))
    }

    val accountWriteDao: AccountWriteDao = object : AccountWriteDao {
        override suspend fun getBySource(sourceKey: String) = accounts().filter { it.sourceKey == sourceKey }.sortedBy { it.position }
        override suspend fun getAt(sourceKey: String, position: Int) = getBySource(sourceKey).firstOrNull { it.position == position }
        override suspend fun countBySource(sourceKey: String) = getBySource(sourceKey).size
        override suspend fun insert(item: AccountEntity) { insert("accounts", item) }
        override suspend fun insertAll(items: List<AccountEntity>) { items.forEach { insert("accounts", it) } }
        override suspend fun update(item: AccountEntity) {
            exec("DELETE FROM accounts WHERE rowId = ?", arrayOf(item.rowId))
            insert("accounts", item)
        }
        override suspend fun deleteBySource(sourceKey: String) = exec("DELETE FROM accounts WHERE sourceKey = ?", arrayOf(sourceKey))
        override suspend fun usedNames(): List<String> = rows(
            "SELECT account FROM transactions WHERE account IS NOT NULL AND account != '' " +
                "UNION SELECT destinationAccount FROM transactions WHERE destinationAccount IS NOT NULL AND destinationAccount != '' " +
                "UNION SELECT category FROM transactions WHERE category IS NOT NULL AND category != '' " +
                "UNION SELECT checkLinkedBank FROM transactions WHERE checkLinkedBank IS NOT NULL AND checkLinkedBank != '' " +
                "UNION SELECT feeAccount FROM transactions WHERE feeAccount IS NOT NULL AND feeAccount != '' " +
                "UNION SELECT account FROM transaction_legs WHERE account IS NOT NULL AND account != ''",
        ).map { it[0].toString() }
    }

    companion object {
        fun schema(version: Int): JsonObject {
            val path = "com.maymoney.app.data.local.db.AppDatabase/$version.json"
            val text = listOf("schemas", "app/schemas").map { File(it, path) }.first { it.exists() }.readText()
            return LegacyJson.parseToJsonElement(text).jsonObject["database"]!!.jsonObject
        }

        fun entity(db: JsonObject, table: String): JsonObject =
            db["entities"]!!.jsonArray.map { it.jsonObject }.first { it["tableName"]!!.jsonPrimitive.content == table }

        fun columns(db: JsonObject, table: String): Set<String> =
            entity(db, table)["fields"]!!.jsonArray.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }.toSet()

        fun indices(db: JsonObject, table: String): Set<String> =
            entity(db, table)["indices"]?.jsonArray.orEmpty().map { it.jsonObject["name"]!!.jsonPrimitive.content }.toSet()
    }
}
