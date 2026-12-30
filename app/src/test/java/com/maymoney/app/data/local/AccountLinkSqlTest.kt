package com.maymoney.app.data.local

import com.maymoney.app.data.local.dao.LinkingTransactionDao
import com.maymoney.app.data.local.dao.LinkingTransactionLegDao
import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.repository.AccountWriteRepositoryImpl
import com.maymoney.app.data.repository.TransactionWriteRepositoryImpl
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B155 روی SQLite واقعی (sqlite-jdbc، بی دستگاه و بی Robolectric): پایگاه نسخهٔ ۱ از شِمای commitشدهٔ `1.json`، مهاجرت ۱ ⇒ ۲ با **همان
 * دستورها و همان کد پرکردن** [AppDatabaseMigrations] (`SCHEMA_1_2`، `backfill`)، سنجش ستون‌ها و ایندکس‌های حاصل با `2.json`، «هیچ داده‌ای
 * از بین نرفت»، و رفتار زمان اجرا: تغییر نام سرفصل (ساده، کارمزد، چک، اقلام و برچسب مرکب)، دو سرفصل هم‌نام، نوشتن سند تازه/ویرایش.
 * آزمون Robolectric `AccountLinkMigrationTest` همین را با Room واقعی (بررسی شِمای Room) تکرار می‌کند.
 */
class AccountLinkSqlTest {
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

    /** ۱۹۸ سرفصل واقعی اجرای اول (با «مسکن»/«خودرو» تکراری میان گروه‌ها) + «اسناد دریافتنی» دوم هم‌گروه (مثل پشتیبان پارمیس). */
    private fun seedAccounts(): List<JsonObject> {
        val seed = listOf("src/nativeApp/assets/native/first-run-seed.json", "app/src/nativeApp/assets/native/first-run-seed.json")
            .map(::File).first { it.exists() }.readText()
        val raw = LegacyJson.parseToJsonElement(seed).jsonObject["hesabno:accounts_v5"]!!.jsonPrimitive.content
        return LegacyJson.parseToJsonElement(raw).jsonArray.map { it.jsonObject } +
            LegacyJson.parseToJsonElement("""{"id":902,"group":"asset","code":"1499","name":"اسناد دریافتنی","parentId":null,"active":true}""").jsonObject
    }

    private fun version1(): JdbcLinkStore {
        val store = JdbcLinkStore(1)
        seedAccounts().forEachIndexed { i, o -> store.insert("accounts", AccountJsonMapper.fromJson(o, i).toEntity()) }
        (LegacyJson.parseToJsonElement(documentsJson) as JsonArray).forEachIndexed { i, o ->
            val t = TransactionJsonMapper.fromJson(o as JsonObject, i)
            val rowId = store.insert("transactions", t.toEntity())
            t.toLegEntities(rowId).forEach { store.insert("transaction_legs", it) }
        }
        return store
    }

    private fun migrated(): Pair<JdbcLinkStore, com.maymoney.app.domain.model.AccountLinkCounts> {
        val store = version1()
        AppDatabaseMigrations.SCHEMA_1_2.forEach { store.exec(it) }
        val counts = AppDatabaseMigrations.backfill(store::rows, store::exec)
        // B156: پایگاه زمان اجرا همیشه آخرین نسخه است (پیوند و تغییر نام جدول‌های نسخهٔ ۳ را هم می‌خوانند).
        AppDatabaseMigrations.SCHEMA_2_3.forEach { store.exec(it) }
        AppDatabaseMigrations.backfillSide(store::rows, store::exec)
        return store to counts
    }

    private fun dump(store: JdbcLinkStore): Map<String, List<List<Any?>>> {
        val v1 = JdbcLinkStore.schema(1)
        return listOf("accounts", "transactions", "transaction_legs").associateWith { t ->
            store.rows("SELECT ${JdbcLinkStore.columns(v1, t).joinToString { "`$it`" }} FROM `$t` ORDER BY rowId").map { it.toList() }
        }
    }

    private fun JdbcLinkStore.id(group: String, name: String): String = accounts().single { it.group == group && it.name == name }.jsId!!

    private fun balances(store: JdbcLinkStore): Map<String?, AccountBalance> {
        val accounts = store.accounts().filter { it.sourceKey == "hesabno:accounts_v5" }.map { it.toDomain() }
        val legs = store.legs().groupBy { it.transactionId }
        val docs = store.transactions().map { LedgerDocumentMapper.fromTransaction(it.toDomain(legs[it.rowId].orEmpty())) }
        return LedgerBalanceCalculator.balancesForAll(accounts, docs).associateBy { it.accountId?.text }
    }

    @Test
    fun migrationMatchesTheVersion2SchemaKeepsEveryValueAndBackfillsIds() {
        val store = version1()
        val before = dump(store)
        AppDatabaseMigrations.SCHEMA_1_2.forEach { store.exec(it) }
        val counts = AppDatabaseMigrations.backfill(store::rows, store::exec)
        val v2 = JdbcLinkStore.schema(2)
        for (t in listOf("accounts", "transactions", "transaction_legs")) {
            assertEquals("$t columns", JdbcLinkStore.columns(v2, t), store.columnsOf(t))
            assertEquals("$t indices", JdbcLinkStore.indices(v2, t), store.indicesOf(t))
        }
        assertEquals(before, dump(store))

        val rows = store.transactions().associateBy { it.jsId }
        val cash = store.id("cash", "صندوق اصلی")
        val expenseHousing = store.id("expense", "مسکن")
        val incomeHousing = store.id("income", "مسکن")
        val grocery = store.id("expense", "خرید روزانه و سوپرمارکت")
        assertEquals(cash, rows["1"]!!.accountId)
        assertEquals(expenseHousing, rows["1"]!!.categoryId)
        assertEquals(incomeHousing, rows["2"]!!.categoryId)
        assertEquals(cash, rows["3"]!!.feeAccountId)
        assertEquals(cash, rows["4"]!!.checkLinkedBankId)
        assertEquals(expenseHousing, rows["4"]!!.categoryId)
        assertNull(rows["5"]!!.destinationAccountId)
        assertNull(rows["5"]!!.categoryId)
        assertNull(rows["6"]!!.accountId)
        assertNull(rows["7"]!!.categoryId)
        val legs = store.legs().associateBy { it.jsId }
        assertEquals(cash, legs["s1"]!!.accountId)
        assertEquals(expenseHousing, legs["d1"]!!.accountId)
        assertEquals(grocery, legs["d2"]!!.accountId)
        assertEquals(16, counts.linked)
        assertEquals(1, counts.ambiguous)
        assertEquals(3, counts.unmatched)
        assertEquals(listOf("اسناد دریافتنی"), counts.ambiguousNames)
        // دوباره اجرا ⇒ هیچ تغییری (ایمن برای تکرار).
        assertEquals(counts, AppDatabaseMigrations.backfill(store::rows, store::exec))
    }

    @Test
    fun renameKeepsEveryDocumentLinkedAndEveryBalanceUnchanged() {
        val (store, _) = migrated()
        val repo = AccountWriteRepositoryImpl(store.accountWriteDao, store.runner, Dispatchers.Unconfined, linker = AccountLinker(store.linkDao))
        val before = balances(store)
        val cash = store.id("cash", "صندوق اصلی")
        runBlocking {
            val record = repo.records().single { it.id?.text == cash }
            assertTrue(repo.replace(record.position, record.copy(name = "کیف پول خانه")))
        }
        val rows = store.transactions().associateBy { it.jsId }
        for (key in listOf("1", "2", "3", "4", "5", "7")) assertEquals("کیف پول خانه", rows[key]!!.account)
        assertEquals("کیف پول خانه", rows["3"]!!.feeAccount)
        assertEquals("کیف پول خانه", rows["4"]!!.checkLinkedBank)
        assertEquals("کیف پول خانه", store.legs().single { it.jsId == "s1" }.account)
        assertEquals(cash, rows["1"]!!.accountId)
        val after = balances(store)
        assertEquals(before.keys, after.keys)
        for ((k, v) in before) assertEquals(k, if (k == cash) v.copy(name = "کیف پول خانه") else v, after[k])
        assertTrue(before.getValue(cash).transactionCount > 0)
        val used = runBlocking { repo.usedNames() }
        assertTrue("کیف پول خانه" in used)
        assertTrue("صندوق اصلی" !in used)
    }

    @Test
    fun renamingOneOfSameNamedAccountsMovesOnlyItsDocumentsAndTheAutomaticCompoundLabel() {
        val (store, _) = migrated()
        val repo = AccountWriteRepositoryImpl(store.accountWriteDao, store.runner, Dispatchers.Unconfined, linker = AccountLinker(store.linkDao))
        val expenseHousing = store.id("expense", "مسکن")
        val incomeHousing = store.id("income", "مسکن")
        runBlocking {
            val record = repo.records().single { it.id?.text == expenseHousing }
            repo.replace(record.position, record.copy(name = "اجاره خانه"))
        }
        val rows = store.transactions().associateBy { it.jsId }
        assertEquals("اجاره خانه", rows["1"]!!.category)
        assertEquals("اجاره خانه", rows["4"]!!.category)
        assertEquals("مسکن", rows["2"]!!.category)
        assertEquals(incomeHousing, rows["2"]!!.categoryId)
        assertEquals("مسکن", rows["6"]!!.category)
        assertEquals("اجاره خانه", store.legs().single { it.jsId == "d1" }.account)
        assertEquals("اجاره خانه + خرید روزانه و سوپرمارکت", rows["5"]!!.destinationAccount)
        assertEquals("پرداخت مرکب", rows["5"]!!.title) // عنوان متن آزاد است و دست نمی‌خورد
    }

    @Test
    fun renamingOneOfTwoSameGroupDuplicatesLeavesTheAmbiguousDocumentOnTheNameLikeBefore() {
        val (store, _) = migrated()
        val repo = AccountWriteRepositoryImpl(store.accountWriteDao, store.runner, Dispatchers.Unconfined, linker = AccountLinker(store.linkDao))
        val second = store.accounts().single { it.jsId == "902" }
        runBlocking {
            val record = repo.records().single { it.position == second.position }
            repo.replace(record.position, record.copy(name = "اسناد دریافتنی ۲"))
        }
        // سند ۶ («اسناد دریافتنی» مبهم) دست نخورد و اکنون یکتا به سرفصل دیگر می‌رسد (همان رفتار با نام).
        val doc6 = store.transactions().single { it.jsId == "6" }
        assertEquals("اسناد دریافتنی", doc6.account)
        assertEquals(store.id("asset", "اسناد دریافتنی"), doc6.accountId)
    }

    @Test
    fun documentWritesLinkByIdAndKeepLinksWhenASameNamedAccountIsAdded() {
        val (store, _) = migrated()
        val linker = AccountLinker(store.linkDao)
        val write = TransactionWriteRepositoryImpl(
            LinkingTransactionDao(store.transactionDao, store.linkDao, linker), store.runner,
            LinkingTransactionLegDao(store.legDao, linker), null,
        )
        val grocery = store.id("expense", "خرید روزانه و سوپرمارکت")
        val template = store.transactions().single { it.jsId == "3" }.toDomain()
        runBlocking { write.append(template.copy(id = null, title = "خرید تازه")) }
        val fresh = store.transactions().single { it.position == 0 }
        assertEquals(grocery, fresh.categoryId)
        assertEquals(store.id("cash", "صندوق اصلی"), fresh.feeAccountId)

        val first = store.accounts().first { it.sourceKey == "hesabno:accounts_v5" }
        store.insert("accounts", first.copy(rowId = 0, position = 999, jsId = "990", name = "خرید روزانه و سوپرمارکت"))
        runBlocking {
            write.replaceAt(0, fresh.toDomain().copy(title = "خرید ویرایش‌شده"))
            write.append(template.copy(id = null, title = "خرید سوم"))
        }
        val after: List<TransactionEntity> = store.transactions().sortedBy { it.position }
        assertEquals("خرید ویرایش‌شده", after[1].title)
        assertEquals(grocery, after[1].categoryId) // پیوند ثبت‌شده با سرفصل هم‌نام تازه گم نمی‌شود
        assertNull(after[0].categoryId) // سند تازه با نام مبهم ⇒ رفتار با نام

        // سند مرکب تازه: اقلام پس از درج پیوند می‌خورند؛ ویرایش اقلام را دوباره درج و پیوند می‌کند.
        val compound = store.transactions().single { it.jsId == "5" }
        val legs = store.legs().filter { it.transactionId == compound.rowId }
        runBlocking { write.append(compound.toDomain(legs).copy(id = null, title = "مرکب تازه")) }
        val newCompound = store.transactions().single { it.position == 0 }
        val newLegs = store.legs().filter { it.transactionId == newCompound.rowId }.associateBy { it.jsId }
        assertEquals(store.id("expense", "مسکن"), newLegs["d1"]!!.accountId)
        assertEquals(store.id("cash", "صندوق اصلی"), newLegs["s1"]!!.accountId)
    }
}
