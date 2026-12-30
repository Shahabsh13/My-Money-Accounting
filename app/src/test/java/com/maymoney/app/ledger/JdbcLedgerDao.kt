package com.maymoney.app.ledger

import com.maymoney.app.data.local.dao.LedgerDao
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.local.query.BalanceBucketRow
import com.maymoney.app.data.local.query.CompoundSignatureRow
import com.maymoney.app.data.local.query.LedgerSql
import com.maymoney.app.data.local.query.LegSumRow
import com.maymoney.app.data.local.query.SplitBucketRow
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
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
 * [LedgerDao] روی SQLite واقعی (sqlite-jdbc) با جدول‌های ساخته‌شده از شِمای exportشدهٔ Room
 * (`app/schemas/.../3.json (آخرین نسخه)`) و **همان متن کوئری‌های [LedgerSql]**؛ تا SQL تجمیعی بدون دستگاه اندروید آزموده شود.
 * نگاشت ستون⇄فیلد این‌جا دستی است؛ نگاشت خود Room را KSP در زمان کامپایل بررسی می‌کند.
 */
class JdbcLedgerDao(transactions: List<Transaction>, accounts: List<Account> = emptyList()) : LedgerDao {
    private val connection: Connection = DriverManager.getConnection("jdbc:sqlite::memory:")

    init {
        val schema = listOf("schemas", "app/schemas")
            .map { File(it, "com.maymoney.app.data.local.db.AppDatabase/3.json") }.first { it.exists() }.readText()
        val entities = LegacyJson.parseToJsonElement(schema).jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray
        connection.createStatement().use { st ->
            for (entity in entities) {
                val o = entity.jsonObject
                val table = o["tableName"]!!.jsonPrimitive.content
                if (table != "transactions" && table != "transaction_legs" && table != "accounts") continue
                st.execute(o["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                o["indices"]?.jsonArray?.forEach { st.execute(it.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
            }
        }
        accounts.forEachIndexed { index, a -> insert("accounts", a.toEntity().copy(rowId = index + 1L)) }
        transactions.forEachIndexed { index, t ->
            val rowId = index + 1L
            insert("transactions", t.toEntity().copy(rowId = rowId))
            t.toLegEntities(rowId).forEach { insert("transaction_legs", it) }
        }
    }

    private fun fields(type: Class<*>) = type.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }

    private fun insert(table: String, row: Any) {
        val fs = fields(row.javaClass).filter { !(table == "transaction_legs" && it.name == "rowId") }
        fun column(name: String) = if (table == "accounts" && name == "group") "accountGroup" else name
        val sql = "INSERT INTO $table (${fs.joinToString { "`${column(it.name)}`" }}) VALUES (${fs.joinToString { "?" }})"
        connection.prepareStatement(sql).use { ps ->
            fs.forEachIndexed { i, f -> ps.setObject(i + 1, f.get(row)) }
            ps.executeUpdate()
        }
    }

    /** اجرای کوئری Room: هر `:name` به `?` (و فهرست به `?,?,…`) تبدیل و به ترتیب bind می‌شود. */
    private fun <T> query(sql: String, params: Map<String, Any>, map: (ResultSet) -> T): List<T> {
        val values = ArrayList<Any?>()
        val text = Regex(":(\\w+)").replace(sql) { m ->
            when (val value = params[m.groupValues[1]] ?: error("unbound ${m.value}")) {
                is List<*> -> { values.addAll(value); if (value.isEmpty()) "NULL" else value.joinToString(",") { "?" } }
                else -> { values.add(value); "?" }
            }
        }
        connection.prepareStatement(text).use { ps ->
            values.forEachIndexed { i, v -> ps.setObject(i + 1, v) }
            ps.executeQuery().use { rs ->
                val out = ArrayList<T>()
                while (rs.next()) out.add(map(rs))
                return out
            }
        }
    }

    private fun ResultSet.str(c: String): String? = getString(c)
    private fun ResultSet.lng(c: String): Long? = getObject(c)?.let { (it as Number).toLong() }
    private fun ResultSet.bool(c: String): Boolean? = getObject(c)?.let { (it as Number).toInt() != 0 }

    private fun <T> entities(type: Class<T>, rs: ResultSet): T {
        val fs = fields(type)
        val ctor = type.declaredConstructors.first { it.parameterCount == fs.size }
        val args = fs.map { f ->
            val raw = rs.getObject(f.name)
            when {
                raw == null -> null
                f.type == java.lang.Long.TYPE || f.type == java.lang.Long::class.java -> (raw as Number).toLong()
                f.type == Integer.TYPE || f.type == Integer::class.java -> (raw as Number).toInt()
                f.type == java.lang.Boolean.TYPE || f.type == java.lang.Boolean::class.java -> (raw as Number).toInt() != 0
                else -> raw.toString()
            }
        }
        @Suppress("UNCHECKED_CAST")
        return ctor.newInstance(*args.toTypedArray()) as T
    }

    private fun legRow(rs: ResultSet) = LegSumRow(
        rs.str("account"), rs.str("side")!!, rs.bool("reversalFlag")!!, rs.lng("amountSum"), rs.lng("missingAmountCount")!!,
        rs.str("date"), rs.bool("hasCheck") ?: false, rs.str("checkStatus"), rs.bool("checkDebtCanceled"), rs.str("accountId"),
    )

    private fun splitRow(rs: ResultSet) = SplitBucketRow(
        rs.str("date"), rs.str("type"), rs.str("category"), rs.bool("compoundFlag")!!, rs.bool("reversalFlag")!!,
        rs.bool("hasCheck")!!, rs.str("checkStatus"), rs.bool("checkDebtCanceled"), rs.bool("refundFlag")!!,
        rs.str("refundCategoryGroup"), rs.str("reversalOfDocNumber"), rs.bool("reversalOfDocNumberIsNumber"),
        rs.lng("amountSum"), rs.lng("missingAmountCount")!!, rs.lng("feeSum")!!, rs.lng("documentCount")!!, rs.str("categoryId"),
    )

    private fun tx(rs: ResultSet) = entities(TransactionEntity::class.java, rs)

    override suspend fun balanceBuckets() = query(LedgerSql.BALANCE_BUCKETS, emptyMap()) { rs ->
        BalanceBucketRow(
            rs.str("account"), rs.str("category"), rs.str("destinationAccount"), rs.str("feeAccount"), rs.str("type"),
            rs.str("method"), rs.bool("hasCheck")!!, rs.str("checkStatus"), rs.str("checkLinkedBank"),
            rs.bool("checkDebtCanceled"), rs.bool("reversalFlag")!!, rs.lng("amountSum"), rs.lng("missingAmountCount")!!,
            rs.lng("feeSum")!!, rs.lng("documentCount")!!, rs.str("accountId"), rs.str("categoryId"), rs.str("destinationAccountId"),
            rs.str("feeAccountId"), rs.str("checkLinkedBankId"),
        )
    }

    override suspend fun balanceLegSums() = query(LedgerSql.BALANCE_LEG_SUMS, emptyMap(), ::legRow)

    override suspend fun compoundSignatures() = query(LedgerSql.COMPOUND_SIGNATURES, emptyMap()) { rs ->
        CompoundSignatureRow(
            rs.str("legAccounts"), rs.bool("reversalFlag")!!, rs.str("feeAccountRef")!!, rs.lng("positiveFeeSum")!!, rs.lng("documentCount")!!,
            rs.str("legAccountIds"), rs.str("feeAccountRefId"),
        )
    }

    override suspend fun splitBuckets() = query(LedgerSql.SPLIT_BUCKETS, emptyMap(), ::splitRow)
    override suspend fun splitBucketsBetween(fromDate: String, toDate: String) =
        query(LedgerSql.SPLIT_BUCKETS_BETWEEN, mapOf("fromDate" to fromDate, "toDate" to toDate), ::splitRow)
    override suspend fun splitLegSums() = query(LedgerSql.SPLIT_LEG_SUMS, emptyMap(), ::legRow)
    override suspend fun splitLegSumsBetween(fromDate: String, toDate: String) =
        query(LedgerSql.SPLIT_LEG_SUMS_BETWEEN, mapOf("fromDate" to fromDate, "toDate" to toDate), ::legRow)
    override suspend fun irregularDocuments() = query(LedgerSql.IRREGULAR_DOCUMENTS, emptyMap(), ::tx)
    override suspend fun irregularDocumentsBetween(fromDate: String, toDate: String) =
        query(LedgerSql.IRREGULAR_DOCUMENTS_BETWEEN, mapOf("fromDate" to fromDate, "toDate" to toDate), ::tx)
    override suspend fun referencedNames() = query(LedgerSql.REFERENCED_NAMES, emptyMap()) { it.getString(1) }
    override suspend fun documentsReferencing(names: List<String>) = query(LedgerSql.DOCUMENTS_REFERENCING, mapOf("names" to names), ::tx)
    override suspend fun checkDocuments() = query(LedgerSql.CHECK_DOCUMENTS, emptyMap(), ::tx)
    override suspend fun positiveFeeDocuments() = query(LedgerSql.POSITIVE_FEE_DOCUMENTS, emptyMap(), ::tx)
    override suspend fun legsFor(transactionIds: List<Long>) =
        query(LedgerSql.LEGS_FOR, mapOf("transactionIds" to transactionIds)) { entities(TransactionLegEntity::class.java, it) }
    override suspend fun refundSourceCategory(documentNumber: String) =
        query(LedgerSql.REFUND_SOURCE_CATEGORY, mapOf("documentNumber" to documentNumber)) { it.getString(1) }.firstOrNull()

    /** شمار سطرهای جدول (برای اطمینان از اینکه آزمون واقعاً داده دارد). */
    /** B156: پیوند اسناد به سرفصل‌های [accounts] با همان کد مهاجرت (`AppDatabaseMigrations.backfill`، قاعدهٔ `AccountLinkResolver`). */
    fun linkByName() = AppDatabaseMigrations.backfill(
        query = { sql ->
            connection.prepareStatement(sql).use { ps ->
                ps.executeQuery().use { rs ->
                    val out = ArrayList<Array<Any?>>()
                    while (rs.next()) out += Array(rs.metaData.columnCount) { rs.getObject(it + 1) }
                    out
                }
            }
        },
        exec = { sql, args ->
            connection.prepareStatement(sql).use { ps ->
                args.forEachIndexed { i, v -> ps.setObject(i + 1, v) }
                ps.executeUpdate()
            }
        },
    )

    fun count(table: String): Int = connection.createStatement().use { st -> st.executeQuery("SELECT COUNT(*) FROM $table").use { it.next(); it.getInt(1) } }
}
