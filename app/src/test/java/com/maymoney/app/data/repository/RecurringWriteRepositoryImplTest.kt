package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.RecurringRuleDao
import com.maymoney.app.data.local.dao.ShortcutDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.RecurringRuleEntity
import com.maymoney.app.data.local.entity.ShortcutEntity
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.RecurringRegisterResult
import com.maymoney.app.domain.model.RecurringSaveResult
import com.maymoney.app.domain.model.ShortcutSaveResult
import com.maymoney.app.domain.usecase.recurring.EditRecurringUseCase
import com.maymoney.app.domain.usecase.recurring.EditShortcutsUseCase
import com.maymoney.app.domain.usecase.recurring.RecurringWriteRules
import com.maymoney.app.domain.usecase.recurring.ShortcutWriteRules
import com.maymoney.app.transactions.JdbcTransactionDao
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
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * [RecurringWriteRepositoryImpl] و [ShortcutWriteRepositoryImpl] (فاز C، C-7) روی SQLite واقعی (sqlite-jdbc) با جدول‌های ساخته‌شده از
 * شِمای exportشدهٔ Room، از راه [EditRecurringUseCase]/[EditShortcutsUseCase] با دادهٔ fixture `js-recurring-write-fixtures.json`: درج در
 * ابتدا/انتها، جایگزینی و کلید فقط همان قلم (B103)، نگه‌داشت `project`/کلیدهای ناشناخته (B104)، حذف با ترتیب پیوسته، «ثبت نوبت» با سند
 * در ابتدای `transactions` و شمارهٔ سند بعدی (B98) در یک تراکنش، و رد سال مالی/مبلغ نامعتبر بی هیچ نوشتن (B99/B101).
 */
class RecurringWriteRepositoryImplTest {
    @Before fun setUp() {
        Class.forName("org.sqlite.JDBC")
    }

    private class CountingRunner : TransactionRunner {
        var calls = 0
        override suspend fun inTransaction(block: suspend () -> Unit) {
            calls++
            block()
        }
    }

    private class JdbcTable<T : Any>(private val connection: Connection, private val table: String, private val type: Class<T>) {
        private val fields = type.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }

        init {
            val schema = listOf("schemas", "app/schemas")
                .map { File(it, "com.maymoney.app.data.local.db.AppDatabase/1.json") }.first { it.exists() }.readText()
            val entity = LegacyJson.parseToJsonElement(schema).jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray
                .map { it.jsonObject }.first { it["tableName"]!!.jsonPrimitive.content == table }
            connection.createStatement().use { it.execute(entity["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
        }

        private val writable get() = fields.filter { it.name != "rowId" }
        private val rowIdField get() = fields.first { it.name == "rowId" }

        fun insertAll(items: List<T>) {
            val fs = writable
            val sql = "INSERT INTO $table (${fs.joinToString { "`${it.name}`" }}) VALUES (${fs.joinToString { "?" }})"
            for (item in items) connection.prepareStatement(sql).use { ps ->
                fs.forEachIndexed { i, f -> ps.setObject(i + 1, f.get(item)) }
                ps.executeUpdate()
            }
        }

        fun update(item: T) {
            val fs = writable
            connection.prepareStatement("UPDATE $table SET ${fs.joinToString { "`${it.name}` = ?" }} WHERE rowId = ?").use { ps ->
                fs.forEachIndexed { i, f -> ps.setObject(i + 1, f.get(item)) }
                ps.setLong(fs.size + 1, rowIdField.get(item) as Long)
                check(ps.executeUpdate() == 1) { "no row" }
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

        private fun select(where: String, vararg params: Any): List<T> =
            connection.prepareStatement("SELECT * FROM $table $where ORDER BY position, rowId").use { ps ->
                params.forEachIndexed { i, p -> ps.setObject(i + 1, p) }
                ps.executeQuery().use { rs -> buildList { while (rs.next()) add(read(rs)) } }
            }

        fun getAll(): List<T> = select("")
        fun getAt(position: Int): T? = select("WHERE position = ?", position).firstOrNull()
        fun count(): Int = getAll().size
        fun execute(sql: String, vararg params: Any) {
            connection.prepareStatement(sql).use { ps -> params.forEachIndexed { i, p -> ps.setObject(i + 1, p) }; ps.executeUpdate() }
        }
    }

    private val fixture by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/recurring/js-recurring-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }
    private val today get() = fixture["today"]!!.jsonPrimitive.content

    private class Db {
        val connection: Connection = DriverManager.getConnection("jdbc:sqlite::memory:")
        val ruleTable = JdbcTable(connection, "recurring_rules", RecurringRuleEntity::class.java)
        val shortcutTable = JdbcTable(connection, "shortcuts", ShortcutEntity::class.java)
        val rules = object : RecurringRuleDao {
            override suspend fun insertAll(items: List<RecurringRuleEntity>) = ruleTable.insertAll(items)
            override suspend fun getAll() = ruleTable.getAll()
            override suspend fun count() = ruleTable.count()
            override suspend fun deleteAll() = ruleTable.execute("DELETE FROM recurring_rules")
            override suspend fun insert(item: RecurringRuleEntity) = ruleTable.insertAll(listOf(item))
            override suspend fun update(item: RecurringRuleEntity) = ruleTable.update(item)
            override suspend fun getAt(position: Int) = ruleTable.getAt(position)
            override suspend fun shiftPositions(from: Int, delta: Int) =
                ruleTable.execute("UPDATE recurring_rules SET position = position + ? WHERE position >= ?", delta, from)
            override suspend fun deleteAt(position: Int) = ruleTable.execute("DELETE FROM recurring_rules WHERE position = ?", position)
        }
        val shortcuts = object : ShortcutDao {
            override suspend fun insertAll(items: List<ShortcutEntity>) = shortcutTable.insertAll(items)
            override suspend fun getAll() = shortcutTable.getAll()
            override suspend fun count() = shortcutTable.count()
            override suspend fun deleteAll() = shortcutTable.execute("DELETE FROM shortcuts")
            override suspend fun insert(item: ShortcutEntity) = shortcutTable.insertAll(listOf(item))
            override suspend fun update(item: ShortcutEntity) = shortcutTable.update(item)
            override suspend fun getAt(position: Int) = shortcutTable.getAt(position)
            override suspend fun shiftPositions(from: Int, delta: Int) =
                shortcutTable.execute("UPDATE shortcuts SET position = position + ? WHERE position >= ?", delta, from)
            override suspend fun deleteAt(position: Int) = shortcutTable.execute("DELETE FROM shortcuts WHERE position = ?", position)
        }
    }

    private fun doc(json: String, position: Int) = TransactionJsonMapper.fromJson(LegacyJson.parseToJsonElement(json) as JsonObject, position)

    private val documents = listOf(
        doc("""{"id":501,"documentNumber":7,"amount":250000,"type":"expense","account":"صندوق","category":"خوراک","date":"1405/09/10"}""", 0),
        doc("""{"id":500,"documentNumber":3,"amount":900000,"type":"income","account":"بانک ملت","category":"حقوق و دستمزد","date":"1405/09/01"}""", 1),
    )

    private class Setup(val db: Db, val tx: JdbcTransactionDao, val runner: CountingRunner, val rules: EditRecurringUseCase, val shortcuts: EditShortcutsUseCase)

    private fun setUpDb(fiscalEnd: String = ""): Setup {
        val db = Db()
        db.ruleTable.insertAll(fixture["rules"]!!.jsonArray.mapIndexed { i, o -> RecurringRuleJsonMapper.fromJson(o.jsonObject, i).toEntity() })
        db.shortcutTable.insertAll(fixture["shortcuts"]!!.jsonArray.mapIndexed { i, o -> ShortcutJsonMapper.fromJson(o.jsonObject, i).toEntity() })
        val tx = JdbcTransactionDao(documents)
        val runner = CountingRunner()
        val accounts = fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
        val repo = RecurringWriteRepositoryImpl(db.rules, tx, runner, Dispatchers.Unconfined)
        val rules = EditRecurringUseCase(repo, TransactionListRepositoryImpl(tx), { accounts }, { 1_796_977_805_000L }, { "10:15:00" }, { fiscalEnd })
        val shortcuts = EditShortcutsUseCase(ShortcutWriteRepositoryImpl(db.shortcuts, runner, Dispatchers.Unconfined), { 1_796_977_805_000L })
        return Setup(db, tx, runner, rules, shortcuts)
    }

    private fun ruleJson(e: RecurringRuleEntity) = RecurringRuleJsonMapper.toJson(e.toDomain())
    private fun shortcutJson(e: ShortcutEntity) = ShortcutJsonMapper.toJson(e.toDomain())

    @Test
    fun newRuleIsInsertedFirstAndOthersStayUntouched() = runBlocking {
        val s = setUpDb()
        val before = s.db.ruleTable.getAll().map(::ruleJson)
        val draft = RecurringWriteRules.newDraft(s.rules.accounts(), today).copy(title = "اینترنت", amountDigits = "450000")
        val result = s.rules.save(draft, null, today)
        assertTrue(result is RecurringSaveResult.Saved)
        val after = s.db.ruleTable.getAll()
        assertEquals(after.indices.toList(), after.map { it.position })
        assertEquals("اینترنت", after[0].title)
        assertEquals("1405/10/20", after[0].nextDueDate)
        assertEquals(before, after.drop(1).map(::ruleJson))
        // نامعتبر ⇒ هیچ نوشتن.
        val calls = s.runner.calls
        assertTrue(s.rules.save(draft.copy(title = " "), null, today) is RecurringSaveResult.Invalid)
        assertEquals(calls, s.runner.calls)
    }

    @Test
    fun editKeepsProjectAndUnknownKeysAndTouchesOnlyThatRow() = runBlocking {
        val s = setUpDb()
        val before = s.db.ruleTable.getAll().map(::ruleJson)
        val draft = RecurringWriteRules.editDraft(s.rules.ruleAt(0)!!, today).copy(title = "اجاره ۱۴۰۶")
        assertTrue(s.rules.save(draft, 0, today) is RecurringSaveResult.Saved)
        val after = s.db.ruleTable.getAll()
        assertEquals("اجاره ۱۴۰۶", after[0].title)
        assertEquals("خانه", after[0].toDomain().project)
        assertEquals(8L, after[0].totalExecutions)
        assertEquals(before.drop(1), after.drop(1).map(::ruleJson))
        assertTrue(s.rules.save(draft, 99, today) is RecurringSaveResult.Missing)
    }

    @Test
    fun toggleAndDeleteActOnlyOnTheTappedRuleEvenWithDuplicateIds() = runBlocking {
        val s = setUpDb()
        val before = s.db.ruleTable.getAll().map(::ruleJson)
        assertEquals("تراکنش دوره‌ای «هم‌شناسه» موقتاً متوقف شد", s.rules.toggle(4))
        var after = s.db.ruleTable.getAll()
        assertEquals("paused", after[4].status)
        assertEquals("active", after[2].status)
        assertEquals(before.take(4), after.take(4).map(::ruleJson))
        // B102: قاعدهٔ بی‌وضعیت ⇒ متوقف.
        s.rules.toggle(3)
        assertEquals("paused", s.db.ruleTable.getAt(3)!!.status)
        assertTrue(s.rules.delete(2))
        after = s.db.ruleTable.getAll()
        assertEquals(listOf(0, 1, 2, 3), after.map { it.position })
        assertEquals(listOf("اجاره", "حقوق", "بی‌وضعیت", "هم‌شناسه"), after.map { it.title })
        assertFalse(s.rules.delete(9))
        assertNull(s.rules.toggle(9))
    }

    @Test
    fun registerWritesTheNumberedDocumentFirstAndAdvancesTheRuleInOneTransaction() = runBlocking {
        val s = setUpDb()
        val calls = s.runner.calls
        val result = s.rules.register(0, today)
        assertTrue(result is RecurringRegisterResult.Registered)
        assertEquals(calls + 1, s.runner.calls)
        val rows = s.tx.rows()
        assertEquals(listOf(0, 1, 2), rows.map { it.position })
        val first = rows[0].toDomain()
        assertEquals("اجاره (نوبت دوره‌ای ۹)", first.title)
        // `ie`: کوچک‌ترین شمارهٔ آزاد (۳ و ۷ گرفته‌اند).
        assertEquals("1", first.documentNumber?.text)
        assertEquals(25_000_000L, first.amount)
        assertEquals("بانک ملت", first.account)
        assertEquals("خانه", first.project)
        val rule = s.db.ruleTable.getAt(0)!!
        assertEquals(9L, rule.totalExecutions)
        assertEquals("1405/10/05", rule.nextDueDate)
        assertEquals(today, rule.lastExecutionDate)
        // سقف اجرا ⇒ تکمیل‌شده؛ قاعدهٔ متوقف ثبت نمی‌شود.
        assertTrue(s.rules.register(2, today) is RecurringRegisterResult.Registered)
        assertEquals("completed", s.db.ruleTable.getAt(2)!!.status)
        assertEquals(RecurringRegisterResult.Missing, s.rules.register(1, today))
        assertEquals(RecurringRegisterResult.Missing, s.rules.register(2, today))
        // B100: شمار گم‌شده صفر.
        assertTrue(s.rules.register(3, today) is RecurringRegisterResult.Registered)
        assertEquals("بی‌وضعیت (نوبت دوره‌ای ۱)", s.tx.rows()[0].toDomain().title)
        assertEquals(1L, s.db.ruleTable.getAt(3)!!.totalExecutions)
    }

    @Test
    fun registerRefusalsWriteNothing() = runBlocking {
        val s = setUpDb(fiscalEnd = "1405/06/30")
        val before = s.db.ruleTable.getAll().map(::ruleJson)
        val calls = s.runner.calls
        val refused = s.rules.register(0, today)
        assertTrue(refused is RecurringRegisterResult.Refused)
        assertEquals(calls, s.runner.calls)
        assertEquals(2, s.tx.rows().size)
        assertEquals(before, s.db.ruleTable.getAll().map(::ruleJson))
        // B101: بی مبلغ.
        val t = setUpDb()
        t.db.ruleTable.execute("UPDATE recurring_rules SET amount = NULL WHERE position = 0")
        val noAmount = t.rules.register(0, today)
        assertEquals(RecurringRegisterResult.Refused(RecurringWriteRules.invalidAmountMessage(t.rules.ruleAt(0)!!)), noAmount)
        assertEquals(2, t.tx.rows().size)
    }

    // ── میانبرها ─────────────────────────────────────────────────────────────────────────────────────────────────────

    private fun expectedShortcuts(o: JsonObject) = o["result"]!!.jsonArray.mapIndexed { i, e ->
        ShortcutJsonMapper.toJson(ShortcutJsonMapper.fromJson(e.jsonObject, i))
    }

    @Test
    fun shortcutMovesMatchTheWebViewSwap() = runBlocking {
        for (c in fixture["shortcutMoves"]!!.jsonArray.map { it.jsonObject }) {
            val s = setUpDb()
            val index = c["index"]!!.jsonPrimitive.long.toInt()
            val delta = c["delta"]!!.jsonPrimitive.long.toInt()
            val moved = s.shortcuts.move(index, delta)
            val rows = s.db.shortcutTable.getAll()
            assertEquals(rows.indices.toList(), rows.map { it.position })
            assertEquals(c["name"]!!.jsonPrimitive.content, expectedShortcuts(c), rows.map(::shortcutJson))
            assertEquals(index + delta in rows.indices, moved)
        }
    }

    @Test
    fun shortcutToggleDeleteAndSaveTouchOnlyThatRow() = runBlocking {
        val s = setUpDb()
        val base = s.db.shortcutTable.getAll().map(::shortcutJson)
        // کلید: WebView با `id` (۲۱ ⇒ جای ۰ و ۳)؛ Native فقط جای ۰ (B103).
        val toggle21 = fixture["shortcutToggles"]!!.jsonArray.map { it.jsonObject }.first { it["id"]!!.jsonPrimitive.long == 21L }
        assertTrue(s.shortcuts.toggle(0))
        val toggled = s.db.shortcutTable.getAll().map(::shortcutJson)
        assertEquals(expectedShortcuts(toggle21)[0], toggled[0])
        assertEquals(base.drop(1), toggled.drop(1))
        assertTrue(s.shortcuts.toggle(0))
        assertEquals(base, s.db.shortcutTable.getAll().map(::shortcutJson))
        // حذف قلم ۱ (WebView `id` ۲۲).
        val delete22 = fixture["shortcutDeletes"]!!.jsonArray.map { it.jsonObject }.first { it["id"]!!.jsonPrimitive.long == 22L }
        assertTrue(s.shortcuts.delete(1))
        val deleted = s.db.shortcutTable.getAll()
        assertEquals(listOf(0, 1, 2), deleted.map { it.position })
        assertEquals(expectedShortcuts(delete22), deleted.map(::shortcutJson))
        // ویرایش جای ۰: پروژه و `enabled` می‌مانند؛ مبلغ پاک ⇒ بی‌کلید.
        val draft = ShortcutWriteRules.editDraft(s.shortcuts.shortcutAt(0)!!).copy(name = "نان بربری", amountDigits = "")
        assertTrue(s.shortcuts.save(draft, 0) is ShortcutSaveResult.Saved)
        val edited = s.db.shortcutTable.getAt(0)!!.toDomain()
        assertEquals("نان بربری", edited.name)
        assertNull(edited.amount)
        assertEquals("خانه", edited.project)
        assertEquals(true, edited.enabled)
        // تازه ⇒ انتها با `enabled: true`.
        val fresh = ShortcutWriteRules.newDraft().copy(name = "قهوه", from = "صندوق", to = "خوراک", amountDigits = "45000")
        assertTrue(s.shortcuts.save(fresh, null) is ShortcutSaveResult.Saved)
        val rows = s.db.shortcutTable.getAll()
        assertEquals(listOf(0, 1, 2, 3), rows.map { it.position })
        assertEquals("قهوه", rows[3].name)
        assertEquals(true, rows[3].toDomain().enabled)
        // نامعتبر ⇒ هیچ.
        assertTrue(s.shortcuts.save(fresh.copy(to = null), null) is ShortcutSaveResult.Invalid)
        assertEquals(4, s.db.shortcutTable.count())
    }

    /** B106: مبلغ عددی قدیمی (در `extraJson`) در فرم ویرایش رشتهٔ ارقام است و ذخیره آن را رشته می‌نویسد. */
    @Test
    fun legacyNumericShortcutAmountRoundTrips() = runBlocking {
        val s = setUpDb()
        val legacy = ShortcutJsonMapper.fromJson(
            LegacyJson.parseToJsonElement("""{"id":30,"name":"قدیمی","type":"expense","amount":50000,"from":"صندوق","to":"خوراک"}""") as JsonObject, 4,
        )
        s.db.shortcutTable.insertAll(listOf(legacy.toEntity()))
        val form = s.shortcuts.shortcutAt(4)!!
        assertEquals("50000", form.amount)
        assertTrue(s.shortcuts.save(ShortcutWriteRules.editDraft(form).copy(name = "قدیمی ۲"), 4) is ShortcutSaveResult.Saved)
        val saved = ShortcutJsonMapper.toJson(s.db.shortcutTable.getAt(4)!!.toDomain())
        assertEquals("\"50000\"", saved["amount"].toString())
    }
}
