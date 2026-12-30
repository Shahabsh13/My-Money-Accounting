package com.maymoney.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.maymoney.app.data.backup.LegacyStorageEncoder
import com.maymoney.app.data.backup.RoomLegacySnapshotReader
import com.maymoney.app.data.local.dao.LinkingBudgetDao
import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.local.db.ArchivedDocumentLinks
import com.maymoney.app.data.local.db.RoomTransactionRunner
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.migration.LegacySnapshotParser
import com.maymoney.app.data.migration.LegacyStorageKeys
import com.maymoney.app.data.migration.RoomNativeSnapshotWriter
import com.maymoney.app.data.repository.AccountWriteRepositoryImpl
import java.io.File
import java.lang.reflect.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/**
 * B156 — مهاجرت ۲ ⇒ ۳ پایگاه دائمی (`maymoney.db`) روی SQLite واقعی اندروید (Robolectric) با Room واقعی:
 *
 * - فایل نسخهٔ ۲ دقیقاً از شِمای commitشدهٔ `2.json` (همهٔ جدول‌ها) ساخته می‌شود و Room آن را با [AppDatabaseMigrations.MIGRATION_2_3] باز
 *   می‌کند و شِمای حاصل را با شِمای کامپایل‌شدهٔ نسخهٔ ۳ می‌سنجد (ناهمخوانی ⇒ `IllegalStateException`).
 * - هیچ داده‌ای از بین نمی‌رود: همهٔ ستون‌های نسخهٔ ۲ همهٔ جدول‌ها عیناً همان‌اند.
 * - شناسهٔ نام‌های بودجه، دوره‌ای، میانبر، وام، قسط و اسناد بایگانی سال بسته از نام‌ها پر می‌شود؛ تغییر نام سرفصل همه را با شناسه نگه
 *   می‌دارد؛ نوشتن بودجهٔ تازه از DAO پیونددار شناسه می‌گیرد؛ بازیابی پشتیبان همه را پیوند می‌دهد و خروجی همان قالب WebView است.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
// بی TLS؛ Conscrypt خاموش. SQLite بومی Robolectric فقط روی x86_64 (CI)؛ همتای JVM آن B156SideLinkSqlTest است.
@ConscryptMode(ConscryptMode.Mode.OFF)
class B156SideLinkMigrationTest {
    private val context = RuntimeEnvironment.getApplication()
    private lateinit var file: File
    private var room: AppDatabase? = null

    @Before fun setUp() {
        file = context.getDatabasePath("b156-migration.db")
        file.parentFile?.mkdirs()
        file.delete()
    }

    @After fun tearDown() {
        room?.close()
        file.delete()
    }

    private fun schema(version: Int): JsonObject {
        val path = "com.maymoney.app.data.local.db.AppDatabase/$version.json"
        val text = listOf("schemas", "app/schemas").map { File(it, path) }.first { it.exists() }.readText()
        return LegacyJson.parseToJsonElement(text).jsonObject["database"]!!.jsonObject
    }

    private fun tables(schema: JsonObject): List<String> = schema["entities"]!!.jsonArray.map { it.jsonObject["tableName"]!!.jsonPrimitive.content }

    private fun columns(schema: JsonObject, table: String): List<String> =
        schema["entities"]!!.jsonArray.map { it.jsonObject }.first { it["tableName"]!!.jsonPrimitive.content == table }["fields"]!!.jsonArray
            .map { it.jsonObject["columnName"]!!.jsonPrimitive.content }

    private fun obj(json: String) = LegacyJson.parseToJsonElement(json).jsonObject

    private val documentsJson = """[
      {"id":1,"documentNumber":1,"title":"مسکن","category":"مسکن","amount":7000000,"date":"1405/01/02","type":"expense","method":"normal","account":"صندوق اصلی","hasManualDescription":false},
      {"id":2,"documentNumber":2,"title":"اجارهٔ دریافتی","category":"مسکن","amount":9000000,"date":"1405/01/03","type":"income","method":"normal","account":"صندوق اصلی","notes":"اجارهٔ دریافتی","hasManualDescription":true}
    ]"""

    private val archivedJson = """[{"id":91,"documentNumber":91,"title":"مسکن","category":"مسکن","amount":1000,"date":"1404/05/01","type":"expense","method":"normal","account":"صندوق اصلی","hasManualDescription":false}]"""

    private fun createVersion2() {
        val v2 = schema(2)
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        for (e in v2["entities"]!!.jsonArray.map { it.jsonObject }) {
            val table = e["tableName"]!!.jsonPrimitive.content
            db.execSQL(e["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            for (i in e["indices"]?.jsonArray.orEmpty()) db.execSQL(i.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
        }
        for (q in v2["setupQueries"]!!.jsonArray) db.execSQL(q.jsonPrimitive.content)
        val seed = listOf("src/nativeApp/assets/native/first-run-seed.json", "app/src/nativeApp/assets/native/first-run-seed.json")
            .map(::File).first { it.exists() }.readText()
        val raw = LegacyJson.parseToJsonElement(seed).jsonObject["hesabno:accounts_v5"]!!.jsonPrimitive.content
        LegacyJson.parseToJsonElement(raw).jsonArray.forEachIndexed { i, o -> insert(db, "accounts", columns(v2, "accounts"), AccountJsonMapper.fromJson(o.jsonObject, i).toEntity()) }
        (LegacyJson.parseToJsonElement(documentsJson) as JsonArray).forEachIndexed { i, o ->
            val t = TransactionJsonMapper.fromJson(o as JsonObject, i)
            val rowId = i + 1L
            insert(db, "transactions", columns(v2, "transactions"), t.toEntity().copy(rowId = rowId))
            t.toLegEntities(rowId).forEach { insert(db, "transaction_legs", columns(v2, "transaction_legs"), it) }
        }
        insert(db, "budgets", columns(v2, "budgets"), BudgetJsonMapper.fromJson(obj("""{"id":"bg1","title":"اجاره","category":"مسکن","period":"monthly","limitAmount":8000000}"""), 0).toEntity())
        insert(
            db, "recurring_rules", columns(v2, "recurring_rules"),
            RecurringRuleJsonMapper.fromJson(obj("""{"id":"r1","title":"اجارهٔ ماهانه","type":"income","amount":9000000,"category":"مسکن","fromAccount":"صندوق اصلی","frequency":"monthly"}"""), 0).toEntity(),
        )
        insert(
            db, "shortcuts", columns(v2, "shortcuts"),
            ShortcutJsonMapper.fromJson(obj("""{"id":"sc1","name":"اجاره","type":"expense","amount":"7000000","from":"صندوق اصلی","to":"مسکن"}"""), 0).toEntity(),
        )
        insert(db, "loans", columns(v2, "loans"), LoanJsonMapper.fromJson(obj("""{"id":"l1","type":"loan","name":"وام","amount":100000000,"destinationAccount":"صندوق اصلی"}"""), 0).toEntity())
        insert(
            db, "installments", columns(v2, "installments"),
            InstallmentJsonMapper.fromJson(obj("""{"id":"i1","loanId":"l1","installmentNumber":1,"amount":5000000,"status":"paid","paidFromAccount":"صندوق اصلی"}"""), 0).toEntity(),
        )
        insert(
            db, "fiscal_years", columns(v2, "fiscal_years"),
            FiscalYearJsonMapper.fromJson(obj("""{"id":"fy-1404","title":"سال مالی ۱۴۰۴","isClosed":true,"status":"closed","archivedTransactions":$archivedJson}"""), 0).toEntity(),
        )
        db.version = 2
        db.close()
    }

    private fun insert(db: SQLiteDatabase, table: String, columns: List<String>, row: Any) {
        val values = ContentValues()
        val fields = row.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
        for (f in fields) {
            val name = if (f.name == "group") "accountGroup" else f.name
            if (name !in columns || (name == "rowId" && f.get(row) == 0L)) continue
            when (val v = f.get(row)) {
                null -> values.putNull(name)
                is String -> values.put(name, v)
                is Long -> values.put(name, v)
                is Int -> values.put(name, v)
                is Boolean -> values.put(name, if (v) 1 else 0)
                else -> error("unexpected ${v.javaClass}")
            }
        }
        db.insertOrThrow(table, null, values)
    }

    /** همهٔ سطرهای همهٔ جدول‌ها فقط با ستون‌های نسخهٔ ۲. */
    private fun dumpVersion2Columns(): Map<String, List<List<String?>>> {
        val v2 = schema(2)
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        val out = tables(v2).associateWith { table ->
            val cols = columns(v2, table)
            db.rawQuery("SELECT ${cols.joinToString { "`$it`" }} FROM `$table` ORDER BY rowid", null).use { c ->
                val rows = ArrayList<List<String?>>()
                while (c.moveToNext()) rows += cols.indices.map { if (c.isNull(it)) null else c.getString(it) }
                rows
            }
        }
        db.close()
        return out
    }

    private fun openMigrated(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, file.path).addMigrations(*AppDatabaseMigrations.ALL).build().also {
            room = it
            it.openHelper.writableDatabase // مهاجرت + بررسی شِمای Room نسخهٔ ۳
        }

    private fun id(db: AppDatabase, group: String, name: String): String = runBlocking {
        db.accountDao().getBySource(LegacyStorageKeys.ACCOUNTS_V5).single { it.group == group && it.name == name }.jsId!!
    }

    @Test
    fun migrationKeepsEveryVersion2ValueValidatesTheRoomSchemaAndLinksSideNames() {
        createVersion2()
        val before = dumpVersion2Columns()
        val db = openMigrated()
        db.close(); room = null
        assertEquals(before, dumpVersion2Columns())

        val db2 = openMigrated()
        val cash = id(db2, "cash", "صندوق اصلی")
        val expenseHousing = id(db2, "expense", "مسکن")
        val incomeHousing = id(db2, "income", "مسکن")
        runBlocking {
            assertEquals(expenseHousing, db2.budgetDao().getAll().single().categoryId)
            val rule = db2.recurringRuleDao().getAll().single()
            assertEquals(incomeHousing, rule.categoryId)
            assertEquals(cash, rule.fromAccountId)
            val shortcut = db2.shortcutDao().getAll().single()
            assertEquals(cash, shortcut.fromAccountId)
            assertEquals(expenseHousing, shortcut.toAccountId)
            assertEquals(cash, db2.loanDao().getAll().single().destinationAccountId)
            assertEquals(cash, db2.installmentDao().getAll().single().paidFromAccountId)
            val links = ArchivedDocumentLinks.parse(db2.fiscalYearDao().getAll().single().archivedAccountLinksJson)
            assertEquals(expenseHousing, links.single()!!.categoryId)
            assertEquals(cash, links.single()!!.accountId)
        }
        val counts = AppDatabaseMigrations.lastSideLinkCounts
        assertNotNull(counts)
        assertEquals(7, counts!!.linked)
        assertEquals(0, counts.ambiguous)
    }

    @Test
    fun renameNewBudgetWriteAndBackupRestoreKeepSideNamesLinked() {
        createVersion2()
        val db = openMigrated()
        val runner = RoomTransactionRunner(db)
        val linker = AccountLinker(db.accountLinkDao())
        val repo = AccountWriteRepositoryImpl(db.accountWriteDao(), runner, Dispatchers.Unconfined, linker = linker)
        val expenseHousing = id(db, "expense", "مسکن")
        runBlocking {
            // نوشتن بودجهٔ تازه از DAO پیونددار ⇒ شناسه.
            val budgets = LinkingBudgetDao(db.budgetDao(), linker)
            runner.inTransaction {
                budgets.insert(BudgetJsonMapper.fromJson(obj("""{"id":"bg2","title":"دوم","category":"مسکن","period":"monthly","limitAmount":1}"""), 1).toEntity())
            }
            assertEquals(expenseHousing, db.budgetDao().getAll().single { it.jsId == "bg2" }.categoryId)

            val h = repo.records().single { it.id?.text == expenseHousing }
            repo.replace(h.position, h.copy(name = "اجاره خانه"))
            assertEquals(listOf("اجاره خانه", "اجاره خانه"), db.budgetDao().getAll().map { it.category })
            assertEquals("مسکن", db.recurringRuleDao().getAll().single().category) // قاعدهٔ درآمد
            assertEquals("اجاره خانه", db.shortcutDao().getAll().single().toAccount)
            assertEquals("اجاره خانه", db.transactionDao().getAll().single { it.jsId == "1" }.title) // عنوان خودکار
            assertEquals("اجارهٔ دریافتی", db.transactionDao().getAll().single { it.jsId == "2" }.title)
            val archived = LegacyJson.parseToJsonElement(db.fiscalYearDao().getAll().single().archivedTransactionsJson!!).jsonArray.single().jsonObject
            assertEquals("اجاره خانه", archived["category"]!!.jsonPrimitive.content)
            assertEquals("اجاره خانه", archived["title"]!!.jsonPrimitive.content)

            // بازیابی پشتیبان (همان قالب WebView) ⇒ نام‌های بیرون از اسناد دوباره با شناسه پیوند می‌خورند؛ خروجی بی شناسه و برابر ورودی.
            val reader = RoomLegacySnapshotReader(db)
            val storage = LegacyStorageEncoder.encode(reader.read())
            val writer = RoomNativeSnapshotWriter(db, runner)
            runner.inTransaction {
                writer.clearAll()
                writer.writeAll(LegacySnapshotParser.parse(storage))
            }
            assertEquals(expenseHousing, db.budgetDao().getAll().first().categoryId)
            assertEquals(expenseHousing, db.shortcutDao().getAll().single().toAccountId)
            assertNotNull(db.fiscalYearDao().getAll().single().archivedAccountLinksJson)
            val exported = LegacyStorageEncoder.encode(reader.read())
            assertEquals(storage, exported)
            for (value in exported.values) {
                for (key in listOf("categoryId", "fromAccountId", "toAccountId", "paidFromAccountId", "archivedAccountLinks")) {
                    assertFalse("$key must not reach the WebView JSON", "\"$key\"" in (value ?: ""))
                }
            }
        }
    }
}
