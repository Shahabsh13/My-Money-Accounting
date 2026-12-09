package com.maymoney.app.transactions

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.query.TransactionListKeyRow
import com.maymoney.app.data.local.query.TransactionListSql
import com.maymoney.app.data.local.query.TransactionSortKeyRow
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.lang.reflect.Modifier
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

/**
 * [TransactionDao] روی SQLite واقعی (sqlite-jdbc) با جدول ساخته‌شده از شِمای exportشدهٔ Room و **همان متن
 * کوئری‌های [TransactionListSql]**؛ مثل `JdbcLedgerDao`. فقط کوئری‌های فهرست تراکنش‌ها و نوشتن سند تازهٔ ۵د پیاده شده‌اند.
 */
class JdbcTransactionDao(transactions: List<Transaction>) : TransactionDao {
    private val connection: Connection = DriverManager.getConnection("jdbc:sqlite::memory:")
    var searches = 0
        private set

    init {
        val schema = listOf("schemas", "app/schemas")
            .map { File(it, "com.maymoney.app.data.local.db.AppDatabase/1.json") }.first { it.exists() }.readText()
        val entities = LegacyJson.parseToJsonElement(schema).jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray
        connection.createStatement().use { st ->
            for (entity in entities) {
                val o = entity.jsonObject
                val table = o["tableName"]!!.jsonPrimitive.content
                if (table != "transactions") continue
                st.execute(o["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            }
        }
        transactions.forEachIndexed { index, t -> insert(t.toEntity().copy(rowId = index + 1L)) }
    }

    private fun insert(row: TransactionEntity) {
        val fs = row.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
        val sql = "INSERT INTO transactions (${fs.joinToString { "`${it.name}`" }}) VALUES (${fs.joinToString { "?" }})"
        connection.prepareStatement(sql).use { ps ->
            fs.forEachIndexed { i, f -> ps.setObject(i + 1, f.get(row)) }
            ps.executeUpdate()
        }
    }

    private fun <T> query(sql: String, params: Map<String, Any>, map: (ResultSet) -> T): List<T> {
        val values = ArrayList<Any?>()
        val text = Regex(":(\\w+)").replace(sql) { m -> values.add(params[m.groupValues[1]] ?: error("unbound ${m.value}")); "?" }
        connection.prepareStatement(text).use { ps ->
            values.forEachIndexed { i, v -> ps.setObject(i + 1, v) }
            ps.executeQuery().use { rs ->
                val out = ArrayList<T>()
                while (rs.next()) out.add(map(rs))
                return out
            }
        }
    }

    private fun ResultSet.bool(column: String): Boolean? = (getObject(column) as Number?)?.let { it.toInt() != 0 }
    private fun ResultSet.long(column: String): Long? = (getObject(column) as Number?)?.toLong()

    override suspend fun getListKeys(): List<TransactionListKeyRow> = query(TransactionListSql.LIST_KEYS, emptyMap()) { rs ->
        TransactionListKeyRow(
            position = rs.getInt("position"), jsId = rs.getString("jsId"), jsIdIsNumber = rs.bool("jsIdIsNumber"),
            documentNumber = rs.getString("documentNumber"), documentNumberIsNumber = rs.bool("documentNumberIsNumber"),
            date = rs.getString("date"), time = rs.getString("time"), type = rs.getString("type"), amount = rs.long("amount"),
            feeAmount = rs.long("feeAmount"), method = rs.getString("method"), isReversal = rs.bool("isReversal"),
            hasCheck = rs.bool("hasCheck") == true, checkStatus = rs.getString("checkStatus"), checkDebtCanceled = rs.bool("checkDebtCanceled"),
        )
    }

    override suspend fun searchPositions(raw: String, ascii: String, num: String): List<Int> {
        searches++
        return query(TransactionListSql.SEARCH, mapOf("raw" to raw, "ascii" to ascii, "num" to num)) { it.getInt(1) }
    }

    /** فقط برای آزمون نوشتن ۵د؛ rowId را SQLite می‌سازد. */
    override suspend fun insertAll(items: List<TransactionEntity>): List<Long> = items.map { item ->
        val next = query("SELECT COALESCE(MAX(rowId), 0) + 1 FROM transactions", emptyMap()) { it.getLong(1) }.single()
        insert(item.copy(rowId = next))
        next
    }
    override suspend fun getAll(): List<TransactionEntity> = error("the list must never load every document")
    override suspend fun count(): Int = query("SELECT COUNT(*) FROM transactions", emptyMap()) { it.getInt(1) }.single()
    override suspend fun deleteAll() = error("read-only")
    override suspend fun getBetweenDates(fromDate: String, toDate: String): List<TransactionEntity> = error("not used")
    override suspend fun getWithEmbeddedCheck(): List<TransactionEntity> = error("not used")
    override suspend fun getCheckReplacementCandidates(): List<TransactionEntity> = error("not used")
    override suspend fun findFirstNonReversalByDocumentKey(key: String): TransactionEntity? = error("not used")
    override suspend fun getSortKeys(): List<TransactionSortKeyRow> = error("not used")
    override suspend fun getByPositions(positions: List<Int>): List<TransactionEntity> = error("not used")
}
