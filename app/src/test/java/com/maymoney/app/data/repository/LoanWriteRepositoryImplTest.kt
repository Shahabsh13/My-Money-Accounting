package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.InstallmentDao
import com.maymoney.app.data.local.dao.LoanDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.InstallmentEntity
import com.maymoney.app.data.local.entity.LoanEntity
import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.usecase.loans.EditLoansUseCase
import com.maymoney.app.domain.usecase.loans.LoanWriteRules
import com.maymoney.app.transactions.JdbcTransactionDao
import com.maymoney.app.ui.feature.loans.LoansTestData
import java.io.File
import java.lang.reflect.Modifier
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * [LoanWriteRepositoryImpl] (فاز C، C-5) روی SQLite واقعی (sqlite-jdbc) با جدول‌های ساخته‌شده از شِمای exportشدهٔ Room: جایگزینی
 * کامل `loans`/`installments` با ترتیب تازه و `extraJson` دست‌نخورده، حذف سند پیوندی و فشرده‌سازی ترتیب، و درج سند تازه در ابتدای
 * `transactions` (`[L, ...se]`)؛ همه از راه [EditLoansUseCase] با دادهٔ مرجع ۵j.
 */
class LoanWriteRepositoryImplTest {
    /** درایور در classloader همین آزمون (و سندباکس Robolectric، اگر روزی زیر آن اجرا شود) ثبت شود. */
    @Before fun setUp() {
        Class.forName("org.sqlite.JDBC")
    }

    private object DirectRunner : TransactionRunner {
        var calls = 0
        override suspend fun inTransaction(block: suspend () -> Unit) {
            calls++
            block()
        }
    }

    /** یک جدول Room روی sqlite-jdbc؛ سطر با بازتاب فیلدهای entity نوشته/خوانده می‌شود و `rowId` را SQLite می‌سازد. */
    private class JdbcTable<T : Any>(private val connection: Connection, private val table: String, private val type: Class<T>) {
        private val fields = type.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }

        init {
            val schema = listOf("schemas", "app/schemas")
                .map { File(it, "com.maymoney.app.data.local.db.AppDatabase/1.json") }.first { it.exists() }.readText()
            val entity = LegacyJson.parseToJsonElement(schema).jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray
                .map { it.jsonObject }.first { it["tableName"]!!.jsonPrimitive.content == table }
            connection.createStatement().use { it.execute(entity["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
        }

        fun insertAll(items: List<T>) {
            val fs = fields.filter { it.name != "rowId" }
            val sql = "INSERT INTO $table (${fs.joinToString { "`${it.name}`" }}) VALUES (${fs.joinToString { "?" }})"
            for (item in items) connection.prepareStatement(sql).use { ps ->
                fs.forEachIndexed { i, f -> ps.setObject(i + 1, f.get(item)) }
                ps.executeUpdate()
            }
        }

        private fun read(rs: ResultSet): T {
            val ctor = type.declaredConstructors.first { it.parameterCount == fields.size }
            val args = fields.map { f ->
                val v = rs.getObject(f.name)
                when (f.type) {
                    java.lang.Long::class.java, java.lang.Long.TYPE -> (v as Number?)?.toLong()
                    java.lang.Integer::class.java, java.lang.Integer.TYPE -> (v as Number?)?.toInt()
                    java.lang.Boolean::class.java, java.lang.Boolean.TYPE -> (v as Number?)?.let { it.toInt() != 0 }
                    else -> v
                }
            }
            @Suppress("UNCHECKED_CAST")
            return ctor.newInstance(*args.toTypedArray()) as T
        }

        fun getAll(): List<T> = connection.prepareStatement("SELECT * FROM $table ORDER BY position").use { ps ->
            ps.executeQuery().use { rs -> buildList { while (rs.next()) add(read(rs)) } }
        }

        fun count(): Int = connection.prepareStatement("SELECT COUNT(*) FROM $table").use { ps -> ps.executeQuery().use { it.next(); it.getInt(1) } }

        fun deleteAll() {
            connection.prepareStatement("DELETE FROM $table").use { it.executeUpdate() }
        }
    }

    private class Db {
        val connection: Connection = DriverManager.getConnection("jdbc:sqlite::memory:")
        val loanTable = JdbcTable(connection, "loans", LoanEntity::class.java)
        val installmentTable = JdbcTable(connection, "installments", InstallmentEntity::class.java)
        val loans = object : LoanDao {
            override suspend fun insertAll(items: List<LoanEntity>) = loanTable.insertAll(items)
            override suspend fun getAll() = loanTable.getAll()
            override suspend fun count() = loanTable.count()
            override suspend fun deleteAll() = loanTable.deleteAll()
        }
        val installments = object : InstallmentDao {
            override suspend fun insertAll(items: List<InstallmentEntity>) = installmentTable.insertAll(items)
            override suspend fun getAll() = installmentTable.getAll()
            override suspend fun count() = installmentTable.count()
            override suspend fun deleteAll() = installmentTable.deleteAll()
            override suspend fun getForLoan(loanId: String, loanIdIsNumber: Boolean) =
                installmentTable.getAll().filter { it.loanId == loanId && it.loanIdIsNumber == loanIdIsNumber }
        }
    }

    private fun doc(json: String, position: Int) = TransactionJsonMapper.fromJson(LegacyJson.parseToJsonElement(json) as JsonObject, position)

    /** سه سند: دو سند عادی و در میانه هزینهٔ «قسط ۱» وام مسکن (پیوند 194 با `loanId`/`installmentId`). */
    private val documents = listOf(
        doc("""{"id":501,"documentNumber":3,"amount":250000,"type":"expense","account":"صندوق","category":"خوراک","date":"1405/09/10","description":"نان"}""", 0),
        doc(
            """{"id":9001,"documentNumber":2,"amount":10000000,"type":"expense","account":"بانک ملی","category":"پرداخت قسط وام","date":"1405/02/08",
               "description":"پرداخت قسط ۱ از ۱۲ وام مسکن","title":"پرداخت قسط ۱ از ۱۲ وام مسکن","isLoanTransaction":true,"loanId":1,"installmentId":1000}""",
            1,
        ),
        doc("""{"id":500,"documentNumber":1,"amount":900000,"type":"income","account":"بانک ملی","category":"حقوق","date":"1405/09/01","description":"حقوق"}""", 2),
    )

    private fun setUpDb(): Triple<Db, JdbcTransactionDao, EditLoansUseCase> {
        val db = Db()
        val fixture = LoansTestData.fixture
        db.loanTable.insertAll(fixture["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i).toEntity() })
        db.installmentTable.insertAll(fixture["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i).toEntity() })
        val tx = JdbcTransactionDao(documents, allowGetAll = true)
        val repo = LoanWriteRepositoryImpl(db.loans, db.installments, tx, DirectRunner, Dispatchers.Unconfined)
        return Triple(db, tx, EditLoansUseCase(repo, { "" }, { 1_796_977_805_000L }))
    }

    @Test
    fun payInsertsTheDocumentFirstAndRewritesTheInstallmentRow() = runBlocking {
        val (db, tx, edit) = setUpDb()
        val before = db.installmentTable.getAll()
        val loansBefore = db.loanTable.getAll().map { it.copy(rowId = 0) }
        val outcome = edit.pay(5, "1405/09/18", "بانک ملی", "کارت")
        assertTrue(outcome is LoanWriteOutcome.Saved)
        val rows = tx.rows()
        assertEquals(listOf(0, 1, 2, 3), rows.map { it.position })
        assertEquals("پرداخت قسط ۶ از ۱۲ وام مسکن", rows[0].description)
        assertEquals("expense", rows[0].type)
        assertEquals(10_000_000L, rows[0].amount)
        assertTrue(rows[0].extraJson!!.contains("\"installmentId\":1005"))
        assertEquals(listOf("نان", "پرداخت قسط ۱ از ۱۲ وام مسکن", "حقوق"), rows.drop(1).map { it.description })
        val after = db.installmentTable.getAll()
        assertEquals(before.size, after.size)
        assertEquals((before.indices).toList(), after.map { it.position })
        assertEquals("paid", after[5].status)
        assertEquals("1405/09/18", after[5].paidDate)
        assertEquals("بانک ملی", after[5].paidFromAccount)
        // ردیف‌های دیگر و کلیدهای ناشناخته (extraJson) دست‌نخورده.
        before.indices.filter { it != 5 }.forEach { assertEquals(before[it].copy(rowId = 0), after[it].copy(rowId = 0)) }
        assertEquals(loansBefore, db.loanTable.getAll().map { it.copy(rowId = 0) })
    }

    @Test
    fun cancelPaymentRemovesTheLinkedDocumentAndCompactsPositions() = runBlocking {
        val (db, tx, edit) = setUpDb()
        assertTrue(edit.cancelPayment(0) is LoanWriteOutcome.Saved)
        val rows = tx.rows()
        assertEquals(listOf(0, 1), rows.map { it.position })
        assertEquals(listOf("نان", "حقوق"), rows.map { it.description })
        val first = db.installmentTable.getAll()[0]
        assertEquals("pending", first.status)
        assertNull(first.paidDate)
    }

    @Test
    fun deleteRewritesLoansAndInstallmentsInOrderAndKeepsDocuments() = runBlocking {
        val (db, tx, edit) = setUpDb()
        val position = db.loanTable.getAll().indexOfFirst { it.name == "قرض از علی" }
        val installmentsBefore = db.installmentTable.count()
        val ofLoan3 = db.installmentTable.getAll().count { it.loanId == "3" }
        assertTrue(edit.delete(position) is LoanWriteOutcome.Saved)
        val loans = db.loanTable.getAll()
        assertTrue(loans.none { it.name == "قرض از علی" })
        assertEquals(loans.indices.toList(), loans.map { it.position })
        val installments = db.installmentTable.getAll()
        assertEquals(installmentsBefore - ofLoan3, installments.size)
        assertEquals(installments.indices.toList(), installments.map { it.position })
        assertEquals(3, tx.rows().size)
        // قفل 194: وام مسکن با سند پیوندی حذف نمی‌شود و چیزی نوشته نمی‌شود.
        val calls = DirectRunner.calls
        val locked = edit.delete(loans.indexOfFirst { it.name == "وام مسکن" })
        assertEquals(LoanWriteOutcome.Locked(LoanWriteRules.DELETE_LOCKED), locked)
        assertEquals(calls, DirectRunner.calls)
        assertEquals(loans.size, db.loanTable.count())
    }

    /** C-5b: فرم «ثبت وام جدید» با کارمزد: وام اول آرایه، ۱۲ قسط در انتها و دو سند (واریز وام، سپس کارمزد) هر دو اول آرایه. */
    @Test
    fun loanFormSavePrependsLoanAppendsScheduleAndBothDocuments() = runBlocking {
        val (db, tx, edit) = setUpDb()
        val loansBefore = db.loanTable.count()
        val installmentsBefore = db.installmentTable.count()
        var d = com.maymoney.app.domain.usecase.loans.LoanFormRules.openNew("loans", null, "بانک ملی", "1405/09/19")
        d = com.maymoney.app.domain.usecase.loans.LoanFormRules.principal(d.copy(name = "وام خودرو", destination = "بانک ملی", hasFee = true, feeText = "2000000"), "120000000")
        d = com.maymoney.app.domain.usecase.loans.LoanFormRules.settle(d, "بانک ملی")
        val result = edit.submitForm(d, "1405/09/19", "5")
        assertTrue(result is com.maymoney.app.domain.model.LoanFormResult.Written)
        val loans = db.loanTable.getAll()
        assertEquals(loansBefore + 1, loans.size)
        assertEquals("وام خودرو", loans[0].name)
        assertEquals(loans.indices.toList(), loans.map { it.position })
        val installments = db.installmentTable.getAll()
        assertEquals(installmentsBefore + 12, installments.size)
        assertTrue(installments.takeLast(12).all { it.loanName == "وام خودرو" && it.amount == 10_000_000L })
        val rows = tx.rows()
        assertEquals(listOf(0, 1, 2, 3, 4), rows.map { it.position })
        assertEquals(listOf("کارمزد اولیه دریافت وام خودرو", "وام خودرو - وام دریافتی", "نان"), rows.take(3).map { it.description })
        assertEquals(listOf("5", "4"), rows.take(2).map { it.documentNumber })
    }
}
