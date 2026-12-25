package com.maymoney.app.transactions

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.query.TransactionFilterRow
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
class JdbcTransactionDao(
    transactions: List<Transaction>,
    /** فاز C (C-5): نوشتن وام/قسط مثل WebView همهٔ اسناد را برای قفل 194 می‌خواند؛ فهرست تراکنش‌ها هرگز. */
    private val allowGetAll: Boolean = false,
) : TransactionDao {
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

    /** فاز C (C-1c): همان متن [TransactionListSql.FILTER_FIELDS]. */
    override suspend fun getFilterFields(): List<TransactionFilterRow> = query(TransactionListSql.FILTER_FIELDS, emptyMap()) { rs ->
        TransactionFilterRow(
            position = rs.getInt("position"), type = rs.getString("type"), method = rs.getString("method"),
            hasCheck = rs.bool("hasCheck") == true, account = rs.getString("account"), destinationAccount = rs.getString("destinationAccount"),
            category = rs.getString("category"), date = rs.getString("date"), amount = rs.long("amount"), title = rs.getString("title"),
            description = rs.getString("description"), project = rs.getString("project"), familyMember = rs.getString("familyMember"),
            attachment = rs.getString("attachment"), extraJson = rs.getString("extraJson"),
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
    override suspend fun getAll(): List<TransactionEntity> =
        if (allowGetAll) rows() else error("the list must never load every document")
    override suspend fun count(): Int = query("SELECT COUNT(*) FROM transactions", emptyMap()) { it.getInt(1) }.single()
    override suspend fun deleteAll() = error("read-only")
    override suspend fun getBetweenDates(fromDate: String, toDate: String): List<TransactionEntity> = error("not used")
    // فاز C (C-4): کنش‌های چک — همان متن کوئری‌های Room.
    override suspend fun getWithEmbeddedCheck(): List<TransactionEntity> =
        query("SELECT * FROM transactions WHERE hasCheck = 1 ORDER BY position", emptyMap(), ::entity)
    override suspend fun getCheckReplacementCandidates(): List<TransactionEntity> = error("not used")
    override suspend fun findFirstNonReversalByDocumentKey(key: String): TransactionEntity? = error("not used")
    override suspend fun getSortKeys(): List<TransactionSortKeyRow> = query(
        "SELECT position, jsId, jsIdIsNumber, documentNumber, documentNumberIsNumber, date, time FROM transactions ORDER BY position", emptyMap(),
    ) { rs ->
        TransactionSortKeyRow(rs.getInt("position"), rs.getString("jsId"), rs.bool("jsIdIsNumber"), rs.getString("documentNumber"),
            rs.bool("documentNumberIsNumber"), rs.getString("date"), rs.getString("time"))
    }
    override suspend fun getByPositions(positions: List<Int>): List<TransactionEntity> = error("not used")

    // فاز C (C-1): ویرایش و حذف؛ همان متن کوئری‌های Room روی SQLite واقعی، سطرها با بازتاب ستون‌های [TransactionEntity].
    private val entityFields = TransactionEntity::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }

    private fun entity(rs: ResultSet): TransactionEntity {
        val ctor = TransactionEntity::class.java.declaredConstructors.first { it.parameterCount == entityFields.size }
        val args = entityFields.map { f ->
            val v = rs.getObject(f.name)
            when (f.type) {
                java.lang.Long::class.java, java.lang.Long.TYPE -> (v as Number?)?.toLong()
                java.lang.Integer::class.java, java.lang.Integer.TYPE -> (v as Number?)?.toInt()
                java.lang.Boolean::class.java, java.lang.Boolean.TYPE -> (v as Number?)?.let { it.toInt() != 0 }
                else -> v
            }
        }
        return ctor.newInstance(*args.toTypedArray()) as TransactionEntity
    }

    /** خواندن همهٔ سطرها برای بررسی آزمون (فقط آزمون؛ فهرست هرگز آن را صدا نمی‌زند). */
    fun rows(): List<TransactionEntity> = query("SELECT * FROM transactions ORDER BY position", emptyMap(), ::entity)

    override suspend fun getAt(position: Int): TransactionEntity? =
        query("SELECT * FROM transactions WHERE position = :position LIMIT 1", mapOf("position" to position), ::entity).firstOrNull()

    override suspend fun getReferenceCandidates(): List<TransactionEntity> = query(
        "SELECT * FROM transactions WHERE reversalOfDocNumber IS NOT NULL OR reversedByDocNumber IS NOT NULL OR extraJson IS NOT NULL ORDER BY position",
        emptyMap(), ::entity,
    )

    override suspend fun getByDocumentKeys(numbers: List<String>, ids: List<String>): List<TransactionEntity> {
        if (numbers.isEmpty() && ids.isEmpty()) return emptyList()
        val n = numbers.joinToString { "?" }
        val i = ids.joinToString { "?" }
        connection.prepareStatement("SELECT * FROM transactions WHERE documentNumber IN ($n) OR jsId IN ($i) ORDER BY position").use { ps ->
            (numbers + ids).forEachIndexed { index, v -> ps.setString(index + 1, v) }
            ps.executeQuery().use { rs ->
                val out = ArrayList<TransactionEntity>()
                while (rs.next()) out.add(entity(rs))
                return out
            }
        }
    }

    override suspend fun update(item: TransactionEntity) {
        val fs = entityFields.filter { it.name != "rowId" }
        connection.prepareStatement("UPDATE transactions SET ${fs.joinToString { "`${it.name}` = ?" }} WHERE rowId = ?").use { ps ->
            fs.forEachIndexed { i, f -> ps.setObject(i + 1, f.get(item)) }
            ps.setLong(fs.size + 1, item.rowId)
            check(ps.executeUpdate() == 1) { "no row ${item.rowId}" }
        }
    }

    override suspend fun shiftPositions(from: Int, delta: Int) {
        connection.prepareStatement("UPDATE transactions SET position = position + ? WHERE position >= ?").use { ps ->
            ps.setInt(1, delta)
            ps.setInt(2, from)
            ps.executeUpdate()
        }
    }

    override suspend fun deleteAt(position: Int) {
        connection.prepareStatement("DELETE FROM transactions WHERE position = ?").use { ps ->
            ps.setInt(1, position)
            ps.executeUpdate()
        }
    }
}
