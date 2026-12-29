package com.maymoney.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.maymoney.app.data.local.dao.LinkingTransactionDao
import com.maymoney.app.data.local.dao.LinkingTransactionLegDao
import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.local.db.RoomTransactionRunner
import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.backup.LegacyStorageEncoder
import com.maymoney.app.data.backup.RoomLegacySnapshotReader
import com.maymoney.app.data.migration.LegacySnapshotParser
import com.maymoney.app.data.migration.LegacyStorageKeys
import com.maymoney.app.data.migration.RoomNativeSnapshotWriter
import com.maymoney.app.data.repository.AccountWriteRepositoryImpl
import com.maymoney.app.data.repository.TransactionRepositoryImpl
import com.maymoney.app.data.repository.TransactionWriteRepositoryImpl
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/**
 * B155 — مهاجرت ۱ ⇒ ۲ پایگاه دائمی (`maymoney.db` نسخهٔ نصبی و پایگاه پیش‌نمایش) و رفتار پیوند با شناسه، روی SQLite واقعی اندروید
 * (Robolectric) با Room واقعی:
 *
 * - فایل نسخهٔ ۱ دقیقاً از شِمای commitشدهٔ `app/schemas/.../1.json` ساخته می‌شود، Room آن را با [AppDatabaseMigrations.MIGRATION_1_2]
 *   باز می‌کند و شِمای حاصل را با شِمای کامپایل‌شدهٔ نسخهٔ ۲ می‌سنجد (همان بررسی `MigrationTestHelper.runMigrationsAndValidate`؛ ناهمخوانی
 *   ⇒ `IllegalStateException`).
 * - هیچ داده‌ای از بین نمی‌رود: همهٔ ستون‌های نسخهٔ ۱ همهٔ جدول‌ها پس از مهاجرت عیناً همان‌اند.
 * - شناسه‌ها از نام‌ها پر می‌شوند؛ نام تکراری میان گروه‌ها («مسکن»، «خودرو» در ۱۹۸ سرفصل پیش‌فرض) با نوع سند جدا می‌شود و نام تکراری
 *   هم‌گروه («اسناد دریافتنی» مثل پشتیبان پارمیس) null می‌ماند و شمرده می‌شود.
 * - تغییر نام سرفصل همهٔ اسنادش را (ساده، چک، کارمزد، اقلام مرکب و برچسب خودکار مرکب) با شناسه نگه می‌دارد و مانده‌ها عوض نمی‌شوند.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
// بی TLS؛ Conscrypt خاموش (روی میزبان aarch64 هم بالا می‌آید). SQLite بومی Robolectric فقط روی x86_64 (CI)؛ همتای JVM آن AccountLinkSqlTest است.
@ConscryptMode(ConscryptMode.Mode.OFF)
class AccountLinkMigrationTest {
    private val context = RuntimeEnvironment.getApplication()
    private lateinit var file: File
    private var room: AppDatabase? = null

    @Before fun setUp() {
        file = context.getDatabasePath("b155-migration.db")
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

    private fun columns(schema: JsonObject, table: String): List<String> =
        schema["entities"]!!.jsonArray.map { it.jsonObject }.first { it["tableName"]!!.jsonPrimitive.content == table }["fields"]!!.jsonArray
            .map { it.jsonObject["columnName"]!!.jsonPrimitive.content }

    /** ۱۹۸ سرفصل واقعی اجرای اول + «اسناد دریافتنی» دوم هم‌گروه (مثل پشتیبان پارمیس). */
    private fun accounts(): List<AccountEntity> {
        val seed = listOf("src/nativeApp/assets/native/first-run-seed.json", "app/src/nativeApp/assets/native/first-run-seed.json")
            .map(::File).first { it.exists() }.readText()
        val raw = LegacyJson.parseToJsonElement(seed).jsonObject["hesabno:accounts_v5"]!!.jsonPrimitive.content
        val list = LegacyJson.parseToJsonElement(raw).jsonArray.map { it.jsonObject }.toMutableList()
        list += LegacyJson.parseToJsonElement("""{"id":902,"group":"asset","code":"1499","name":"اسناد دریافتنی","parentId":null,"active":true}""").jsonObject
        return list.mapIndexed { i, o -> AccountJsonMapper.fromJson(o, i).toEntity() }
    }

    private val documentsJson = """[
      {"id":1,"documentNumber":1,"title":"اجاره","category":"مسکن","amount":7000000,"date":"1405/01/02","type":"expense","method":"normal","account":"صندوق اصلی"},
      {"id":2,"documentNumber":2,"title":"اجارهٔ دریافتی","category":"مسکن","amount":9000000,"date":"1405/01/03","type":"income","method":"normal","account":"صندوق اصلی"},
      {"id":3,"documentNumber":3,"title":"خرید","category":"خرید روزانه و سوپرمارکت","amount":120000,"date":"1405/01/04","type":"expense","method":"normal","account":"صندوق اصلی","feeAmount":5000,"feeAccount":"صندوق اصلی"},
      {"id":4,"documentNumber":4,"title":"چک","category":"مسکن","amount":3000000,"date":"1405/01/05","type":"expense","method":"check","account":"صندوق اصلی","check":{"number":"11","dueDate":"1405/02/01","bank":"ملت","linkedBank":"صندوق اصلی","status":"cleared"}},
      {"id":5,"documentNumber":5,"title":"پرداخت مرکب","category":"پرداخت مرکب","amount":500000,"date":"1405/01/06","type":"expense","method":"normal","account":"صندوق اصلی","destinationAccount":"مسکن + خرید روزانه و سوپرمارکت","isCompound":true,
       "compoundSources":[{"id":"s1","account":"صندوق اصلی","amount":500000}],
       "compoundDestinations":[{"id":"d1","account":"مسکن","amount":300000},{"id":"d2","account":"خرید روزانه و سوپرمارکت","amount":200000}]},
      {"id":6,"documentNumber":6,"title":"اسناد","category":"مسکن","amount":10000,"date":"1405/01/07","type":"income","method":"normal","account":"اسناد دریافتنی"},
      {"id":7,"documentNumber":7,"title":"حساب حذف‌شده","category":"سرفصل ناموجود","amount":10000,"date":"1405/01/08","type":"expense","method":"normal","account":"صندوق اصلی"}
    ]"""

    /** پایگاه نسخهٔ ۱ دقیقاً از `1.json` با سرفصل‌ها و اسناد بالا (ستون‌های نسخهٔ ۱ با بازتاب entity نوشته می‌شوند). */
    private fun createVersion1() {
        val v1 = schema(1)
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        for (e in v1["entities"]!!.jsonArray.map { it.jsonObject }) {
            val table = e["tableName"]!!.jsonPrimitive.content
            db.execSQL(e["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            for (i in e["indices"]?.jsonArray.orEmpty()) db.execSQL(i.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
        }
        for (q in v1["setupQueries"]!!.jsonArray) db.execSQL(q.jsonPrimitive.content)
        accounts().forEach { insert(db, "accounts", columns(v1, "accounts"), it) }
        val docs = (LegacyJson.parseToJsonElement(documentsJson) as JsonArray).mapIndexed { i, o -> TransactionJsonMapper.fromJson(o as JsonObject, i) }
        docs.forEachIndexed { i, t ->
            val rowId = i + 1L
            insert(db, "transactions", columns(v1, "transactions"), t.toEntity().copy(rowId = rowId))
            t.toLegEntities(rowId).forEach { insert(db, "transaction_legs", columns(v1, "transaction_legs"), it) }
        }
        db.version = 1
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

    /** همهٔ سطرهای همهٔ جدول‌ها فقط با ستون‌های نسخهٔ ۱ (برای «هیچ داده‌ای از بین نرفت»). */
    private fun dumpVersion1Columns(): Map<String, List<List<String?>>> {
        val v1 = schema(1)
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        val out = v1["entities"]!!.jsonArray.map { it.jsonObject["tableName"]!!.jsonPrimitive.content }.associateWith { table ->
            val cols = columns(v1, table)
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
            it.openHelper.writableDatabase // مهاجرت + بررسی شِمای Room نسخهٔ ۲
        }

    private fun docs(db: AppDatabase): List<TransactionEntity> = runBlocking { db.transactionDao().getAll() }
    private fun legs(db: AppDatabase): List<TransactionLegEntity> = runBlocking { db.transactionLegDao().getAll() }

    private fun balances(db: AppDatabase): Map<String?, AccountBalance> = runBlocking {
        val accounts = db.accountDao().getBySource(LegacyStorageKeys.ACCOUNTS_V5).map { it.toDomain() }
        val transactions = TransactionRepositoryImpl(db.transactionDao(), db.transactionLegDao(), RoomTransactionRunner(db)).getAll()
        LedgerBalanceCalculator.balancesForAll(accounts, transactions.map { LedgerDocumentMapper.fromTransaction(it) }).associateBy { it.accountId?.text }
    }

    private fun id(db: AppDatabase, group: String, name: String): String = runBlocking {
        db.accountDao().getBySource(LegacyStorageKeys.ACCOUNTS_V5).single { it.group == group && it.name == name }.jsId!!
    }

    @Test
    fun migrationKeepsEveryVersion1ValueValidatesTheRoomSchemaAndBackfillsIds() {
        createVersion1()
        val before = dumpVersion1Columns()
        val db = openMigrated()
        db.close(); room = null
        assertEquals(before, dumpVersion1Columns())

        val db2 = openMigrated()
        val rows = docs(db2).associateBy { it.jsId }
        val cash = id(db2, "cash", "صندوق اصلی")
        val expenseHousing = id(db2, "expense", "مسکن")
        val incomeHousing = id(db2, "income", "مسکن")
        val grocery = id(db2, "expense", "خرید روزانه و سوپرمارکت")
        assertEquals(expenseHousing, rows["1"]!!.categoryId)
        assertEquals(cash, rows["1"]!!.accountId)
        assertEquals(incomeHousing, rows["2"]!!.categoryId)
        assertEquals(grocery, rows["3"]!!.categoryId)
        assertEquals(cash, rows["3"]!!.feeAccountId)
        assertEquals(cash, rows["4"]!!.checkLinkedBankId)
        assertEquals(cash, rows["5"]!!.accountId)
        assertNull(rows["5"]!!.destinationAccountId) // برچسب «الف + ب» سرفصل نیست
        assertNull(rows["5"]!!.categoryId) // «پرداخت مرکب»
        assertNull(rows["6"]!!.accountId) // «اسناد دریافتنی» دو بار در گروه دارایی ⇒ مبهم، رفتار با نام
        assertEquals(incomeHousing, rows["6"]!!.categoryId)
        assertNull(rows["7"]!!.categoryId)
        val compoundLegs = legs(db2).associateBy { it.jsId }
        assertEquals(cash, compoundLegs["s1"]!!.accountId)
        assertEquals(expenseHousing, compoundLegs["d1"]!!.accountId)
        assertEquals(grocery, compoundLegs["d2"]!!.accountId)

        val counts = AppDatabaseMigrations.lastLinkCounts
        assertNotNull(counts)
        counts!!
        assertEquals(listOf("اسناد دریافتنی"), counts.ambiguousNames)
        assertEquals(1, counts.ambiguous)
        assertEquals(3, counts.unmatched) // برچسب مرکب، «پرداخت مرکب»، «سرفصل ناموجود»
        assertEquals(16, counts.linked)
    }

    @Test
    fun renamingAnAccountKeepsAllItsDocumentsLinkedAndBalancesUnchanged() {
        createVersion1()
        val db = openMigrated()
        val runner = RoomTransactionRunner(db)
        val linker = AccountLinker(db.accountLinkDao())
        val repo = AccountWriteRepositoryImpl(db.accountWriteDao(), runner, Dispatchers.Unconfined, linker = linker)
        val before = balances(db)
        val cash = id(db, "cash", "صندوق اصلی")
        runBlocking {
            val record = repo.records().single { it.id?.text == cash }
            assertTrue(repo.replace(record.position, record.copy(name = "کیف پول خانه")))
        }
        val rows = docs(db).associateBy { it.jsId }
        for (key in listOf("1", "2", "3", "4", "5", "7")) assertEquals("کیف پول خانه", rows[key]!!.account)
        assertEquals("کیف پول خانه", rows["3"]!!.feeAccount)
        assertEquals("کیف پول خانه", rows["4"]!!.checkLinkedBank)
        assertEquals("کیف پول خانه", legs(db).single { it.jsId == "s1" }.account)
        assertEquals(before, balances(db).mapValues { (k, v) -> if (k == cash) v.copy(name = "صندوق اصلی") else v })
        assertTrue(before.getValue(cash).transactionCount > 0)
        // حذف: نام تازه در اسناد است ⇒ همان قاعدهٔ «استفاده‌شده» (قاعدهٔ حذف بی تغییر).
        assertTrue("کیف پول خانه" in runBlocking { repo.usedNames() })
        assertTrue("صندوق اصلی" !in runBlocking { repo.usedNames() })
    }

    @Test
    fun renamingOneOfTwoSameNamedAccountsMovesOnlyItsOwnDocumentsAndRebuildsTheCompoundLabel() {
        createVersion1()
        val db = openMigrated()
        val repo = AccountWriteRepositoryImpl(db.accountWriteDao(), RoomTransactionRunner(db), Dispatchers.Unconfined, linker = AccountLinker(db.accountLinkDao()))
        val expenseHousing = id(db, "expense", "مسکن")
        val incomeHousing = id(db, "income", "مسکن")
        runBlocking {
            val record = repo.records().single { it.id?.text == expenseHousing }
            repo.replace(record.position, record.copy(name = "اجاره خانه"))
        }
        val rows = docs(db).associateBy { it.jsId }
        assertEquals("اجاره خانه", rows["1"]!!.category)
        assertEquals("اجاره خانه", rows["4"]!!.category)
        assertEquals("مسکن", rows["2"]!!.category) // سند درآمد «مسکن» مال سرفصل درآمد است
        assertEquals(incomeHousing, rows["2"]!!.categoryId)
        assertEquals("مسکن", rows["6"]!!.category)
        assertEquals("اجاره خانه", legs(db).single { it.jsId == "d1" }.account)
        assertEquals("اجاره خانه + خرید روزانه و سوپرمارکت", rows["5"]!!.destinationAccount)
        assertEquals(expenseHousing, rows["1"]!!.categoryId)
    }

    @Test
    fun writesLinkNewDocumentsAndKeepExistingLinksWhenASameNamedAccountAppears() {
        createVersion1()
        val db = openMigrated()
        val runner = RoomTransactionRunner(db)
        val linker = AccountLinker(db.accountLinkDao())
        val write = TransactionWriteRepositoryImpl(
            LinkingTransactionDao(db.transactionDao(), db.accountLinkDao(), linker), runner,
            LinkingTransactionLegDao(db.transactionLegDao(), linker), db.accountDao(),
        )
        val grocery = id(db, "expense", "خرید روزانه و سوپرمارکت")
        val template = docs(db).single { it.jsId == "3" }.toDomain()
        runBlocking { write.append(template.copy(id = null, title = "خرید تازه")) }
        val fresh = docs(db).single { it.position == 0 }
        assertEquals(grocery, fresh.categoryId)
        // سرفصل هزینهٔ هم‌نام تازه: سند پیوندخورده با ویرایش عنوان پیوندش را نگه می‌دارد، سند تازه مبهم می‌ماند (رفتار با نام).
        runBlocking {
            val all = db.accountDao().getBySource(LegacyStorageKeys.ACCOUNTS_V5)
            db.accountDao().insertAll(listOf(all.first().copy(rowId = 0, position = all.size, jsId = "990", name = "خرید روزانه و سوپرمارکت")))
            write.replaceAt(0, fresh.toDomain().copy(title = "خرید ویرایش‌شده"))
            write.append(template.copy(id = null, title = "خرید سوم"))
        }
        val after = docs(db).sortedBy { it.position }
        assertEquals("خرید ویرایش‌شده", after[1].title)
        assertEquals(grocery, after[1].categoryId)
        assertNull(after[0].categoryId)
    }

    @Test
    fun backupRestoreLinksByNameAndTheExportStaysInTheWebViewShape() {
        createVersion1()
        val db = openMigrated()
        val runner = RoomTransactionRunner(db)
        val reader = RoomLegacySnapshotReader(db)
        val storage = runBlocking { LegacyStorageEncoder.encode(reader.read()) }
        val snapshot = LegacySnapshotParser.parse(storage)
        val writer = RoomNativeSnapshotWriter(db, runner)
        runBlocking {
            runner.inTransaction {
                writer.clearAll()
                writer.writeAll(snapshot)
            }
        }
        val rows = docs(db).associateBy { it.jsId }
        assertEquals(id(db, "expense", "مسکن"), rows["1"]!!.categoryId)
        assertEquals(id(db, "income", "مسکن"), rows["2"]!!.categoryId)
        assertNull(rows["6"]!!.accountId)
        assertEquals(id(db, "expense", "مسکن"), legs(db).single { it.jsId == "d1" }.accountId)
        val exported = runBlocking { LegacyStorageEncoder.encode(reader.read()) }
        assertEquals(storage, exported)
        val transactionsJson = exported.getValue("hesabno:transactions")
        for (key in listOf("accountId", "categoryId", "destinationAccountId", "feeAccountId", "checkLinkedBankId")) {
            assertTrue("$key must not reach the WebView JSON", "\"$key\"" !in transactionsJson)
        }
        assertEquals(LegacyJson.parseToJsonElement(documentsJson), LegacyJson.parseToJsonElement(transactionsJson))
    }
}
