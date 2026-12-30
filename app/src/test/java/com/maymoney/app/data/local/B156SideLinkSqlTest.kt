package com.maymoney.app.data.local

import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.local.db.ArchivedDocumentLinks
import com.maymoney.app.data.local.db.SideLinkFields
import com.maymoney.app.data.local.entity.BudgetEntity
import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.data.local.entity.InstallmentEntity
import com.maymoney.app.data.local.entity.LoanEntity
import com.maymoney.app.data.local.entity.RecurringRuleEntity
import com.maymoney.app.data.local.entity.ShortcutEntity
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.repository.AccountWriteRepositoryImpl
import com.maymoney.app.domain.model.AccountLinkField
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B156 روی SQLite واقعی (sqlite-jdbc، بی Robolectric): مهاجرت ۲ ⇒ ۳ (`SCHEMA_2_3` + `backfillSide`) روی پایگاهی با همهٔ جدول‌های نسخهٔ ۲
 * (`2.json`)، بی اتلاف داده، شناسهٔ نام‌های بیرون از اسناد (بودجه، دوره‌ای، میانبر، وام، قسط) و اسناد بایگانی سال بسته؛ سپس تغییر نام سرفصل
 * که همه را با شناسه نگه می‌دارد، و عنوان خودکار سند (فقط `hasManualDescription = false` با الگوی WebView).
 */
class B156SideLinkSqlTest {
    private val documentsJson = """[
      {"id":1,"documentNumber":1,"title":"مسکن","category":"مسکن","amount":7000000,"date":"1405/01/02","type":"expense","method":"normal","account":"صندوق اصلی","hasManualDescription":false},
      {"id":2,"documentNumber":2,"title":"مسکن","category":"مسکن","amount":9000000,"date":"1405/01/03","type":"income","method":"normal","account":"صندوق اصلی","hasManualDescription":false},
      {"id":3,"documentNumber":3,"title":"مسکن","category":"مسکن","amount":100000,"date":"1405/01/04","type":"expense","method":"normal","account":"صندوق اصلی","notes":"مسکن","hasManualDescription":true},
      {"id":4,"documentNumber":4,"title":"انتقال به صندوق اصلی","category":"انتقال","amount":50000,"date":"1405/01/05","type":"transfer","method":"normal","account":"بانک ملت","destinationAccount":"صندوق اصلی","hasManualDescription":false},
      {"id":5,"documentNumber":5,"title":"مسکن + خرید روزانه و سوپرمارکت","category":"پرداخت مرکب","amount":500000,"date":"1405/01/06","type":"expense","method":"normal","account":"صندوق اصلی","destinationAccount":"مسکن + خرید روزانه و سوپرمارکت","hasManualDescription":false,"isCompound":true,
       "compoundSources":[{"id":"s1","account":"صندوق اصلی","amount":500000}],
       "compoundDestinations":[{"id":"d1","account":"مسکن","amount":300000},{"id":"d2","account":"خرید روزانه و سوپرمارکت","amount":200000}]},
      {"id":6,"documentNumber":6,"title":"مسکن","category":"مسکن","amount":20000,"date":"1405/01/07","type":"expense","method":"normal","account":"صندوق اصلی"}
    ]"""

    private val archivedJson = """[{"id":91,"documentNumber":91,"title":"مسکن","category":"مسکن","amount":1000,"date":"1404/05/01","type":"expense","method":"normal","account":"صندوق اصلی","hasManualDescription":false},{"id":92,"documentNumber":92,"title":"اجارهٔ دریافتی","category":"مسکن","amount":2000,"date":"1404/05/02","type":"income","method":"check","account":"صندوق اصلی","check":{"number":"7","linkedBank":"صندوق اصلی","status":"cleared"}},{"id":93,"documentNumber":93,"title":"مسکن","category":"پرداخت مرکب","amount":300,"date":"1404/05/03","type":"expense","method":"normal","account":"صندوق اصلی","destinationAccount":"مسکن","hasManualDescription":false,"isCompound":true,"compoundSources":[{"id":"a","account":"صندوق اصلی","amount":300}],"compoundDestinations":[{"id":"b","account":"مسکن","amount":300}]}]"""

    private fun obj(json: String) = LegacyJson.parseToJsonElement(json).jsonObject

    private fun seedAccounts(): List<JsonObject> {
        val seed = listOf("src/nativeApp/assets/native/first-run-seed.json", "app/src/nativeApp/assets/native/first-run-seed.json")
            .map(::File).first { it.exists() }.readText()
        val raw = LegacyJson.parseToJsonElement(seed).jsonObject["hesabno:accounts_v5"]!!.jsonPrimitive.content
        return LegacyJson.parseToJsonElement(raw).jsonArray.map { it.jsonObject }
    }

    /** پایگاه نسخهٔ ۲ (همهٔ جدول‌ها از `2.json`) با اسناد پیوندخورده (مثل پس از B155) و نام‌های بیرون از اسناد بی‌شناسه. */
    private fun version2(): JdbcLinkStore {
        val store = JdbcLinkStore(2)
        seedAccounts().forEachIndexed { i, o -> store.insert("accounts", AccountJsonMapper.fromJson(o, i).toEntity()) }
        if (store.accounts().none { it.name == "بانک ملت" }) {
            store.insert("accounts", AccountJsonMapper.fromJson(obj("""{"id":"b-mellat","group":"bank","name":"بانک ملت"}"""), 900).toEntity())
        }
        (LegacyJson.parseToJsonElement(documentsJson) as JsonArray).forEachIndexed { i, o ->
            val t = TransactionJsonMapper.fromJson(o as JsonObject, i)
            val rowId = store.insert("transactions", t.toEntity())
            t.toLegEntities(rowId).forEach { store.insert("transaction_legs", it) }
        }
        AppDatabaseMigrations.backfill(store::rows, store::exec)
        store.insert("budgets", BudgetJsonMapper.fromJson(obj("""{"id":"bg1","title":"اجاره","category":"مسکن","period":"monthly","limitAmount":8000000}"""), 0).toEntity())
        store.insert(
            "recurring_rules",
            RecurringRuleJsonMapper.fromJson(obj("""{"id":"r1","title":"اجارهٔ ماهانه","type":"income","amount":9000000,"category":"مسکن","fromAccount":"صندوق اصلی","frequency":"monthly"}"""), 0).toEntity(),
        )
        store.insert(
            "shortcuts",
            ShortcutJsonMapper.fromJson(obj("""{"id":"sc1","name":"اجاره","type":"expense","amount":"7000000","from":"صندوق اصلی","to":"مسکن"}"""), 0).toEntity(),
        )
        store.insert(
            "loans",
            LoanJsonMapper.fromJson(obj("""{"id":"l1","type":"loan","name":"وام مسکن","amount":100000000,"destinationAccount":"صندوق اصلی","hasDownPayment":true,"downPaymentAccount":"صندوق اصلی","hasUpfrontFee":true,"upfrontFeeAccount":"سرفصل ناموجود"}"""), 0).toEntity(),
        )
        store.insert("installments", InstallmentJsonMapper.fromJson(obj("""{"id":"i1","loanId":"l1","installmentNumber":1,"amount":5000000,"status":"paid","paidFromAccount":"صندوق اصلی"}"""), 0).toEntity())
        store.insert(
            "fiscal_years",
            FiscalYearJsonMapper.fromJson(obj("""{"id":"fy-1404","title":"سال مالی ۱۴۰۴","startDate":"1404/01/01","endDate":"1404/12/29","isClosed":true,"status":"closed","archivedTransactions":$archivedJson}"""), 0).toEntity(),
        )
        return store
    }

    private fun JdbcLinkStore.id(group: String, name: String): String = accounts().single { it.group == group && it.name == name }.jsId!!

    private fun <T : Any> JdbcLinkStore.read(table: String, type: Class<T>): List<T> {
        val fields = type.declaredFields.filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) }
        val ctor = type.declaredConstructors.first { it.parameterCount == fields.size }
        return rows("SELECT ${fields.joinToString { "`${it.name}`" }} FROM `$table` ORDER BY rowId").map { r ->
            type.cast(
                ctor.newInstance(
                    *fields.mapIndexed { i, f ->
                        val v = r[i]
                        when (f.type) {
                            java.lang.Long::class.java, java.lang.Long.TYPE -> (v as Number?)?.toLong()
                            java.lang.Integer::class.java, java.lang.Integer.TYPE -> (v as Number?)?.toInt()
                            java.lang.Boolean::class.java, java.lang.Boolean.TYPE -> (v as Number?)?.let { it.toInt() != 0 }
                            else -> v
                        }
                    }.toTypedArray(),
                ),
            )
        }
    }

    private fun dump(store: JdbcLinkStore): Map<String, List<List<Any?>>> {
        val v2 = JdbcLinkStore.schema(2)
        val tables = v2["entities"]!!.jsonArray.map { it.jsonObject["tableName"]!!.jsonPrimitive.content }
        return tables.associateWith { t ->
            store.rows("SELECT ${JdbcLinkStore.columns(v2, t).joinToString { "`$it`" }} FROM `$t` ORDER BY rowId").map { it.toList() }
        }
    }

    private fun migrated(): JdbcLinkStore = version2().also {
        AppDatabaseMigrations.SCHEMA_2_3.forEach(it::exec)
        AppDatabaseMigrations.backfillSide(it::rows, it::exec)
    }

    @Test
    fun migrationMatchesTheVersion3SchemaKeepsEveryValueAndBackfillsSideIds() {
        val store = version2()
        val before = dump(store)
        AppDatabaseMigrations.SCHEMA_2_3.forEach(store::exec)
        val counts = AppDatabaseMigrations.backfillSide(store::rows, store::exec)
        val v3 = JdbcLinkStore.schema(3)
        for (t in v3["entities"]!!.jsonArray.map { it.jsonObject["tableName"]!!.jsonPrimitive.content }) {
            assertEquals("$t columns", JdbcLinkStore.columns(v3, t), store.columnsOf(t))
            assertEquals("$t indices", JdbcLinkStore.indices(v3, t), store.indicesOf(t))
        }
        assertEquals(before, dump(store)) // هیچ ستون/سطر نسخهٔ ۲ عوض نشد (نام‌ها و JSON بایگانی هم)

        val cash = store.id("cash", "صندوق اصلی")
        val expenseHousing = store.id("expense", "مسکن")
        val incomeHousing = store.id("income", "مسکن")
        assertEquals(expenseHousing, store.read("budgets", BudgetEntity::class.java).single().categoryId)
        val rule = store.read("recurring_rules", RecurringRuleEntity::class.java).single()
        assertEquals(incomeHousing, rule.categoryId) // قاعدهٔ درآمد ⇒ «مسکن» درآمد
        assertEquals(cash, rule.fromAccountId)
        assertNull(rule.toAccountId)
        val shortcut = store.read("shortcuts", ShortcutEntity::class.java).single()
        assertEquals(cash, shortcut.fromAccountId)
        assertEquals(expenseHousing, shortcut.toAccountId) // میانبر هزینه ⇒ «مسکن» هزینه
        val loan = store.read("loans", LoanEntity::class.java).single()
        assertEquals(cash, loan.destinationAccountId)
        assertEquals(cash, loan.downPaymentAccountId)
        assertNull(loan.upfrontFeeAccountId) // سرفصل ناموجود
        assertNull(loan.lotteryReceivedAccountId)
        assertEquals(cash, store.read("installments", InstallmentEntity::class.java).single().paidFromAccountId)
        assertEquals(8, counts.linked)
        assertEquals(1, counts.unmatched)
        assertEquals(0, counts.ambiguous)

        val year = store.read("fiscal_years", FiscalYearEntity::class.java).single()
        val links = ArchivedDocumentLinks.parse(year.archivedAccountLinksJson)
        assertEquals(3, links.size)
        assertEquals(expenseHousing, links[0]!!.categoryId)
        assertEquals(cash, links[0]!!.accountId)
        assertEquals(incomeHousing, links[1]!!.categoryId)
        assertEquals(cash, links[1]!!.checkLinkedBankId)
        assertEquals(listOf(cash), links[2]!!.sourceLegIds)
        assertEquals(listOf(expenseHousing), links[2]!!.destinationLegIds)
        // برچسب «مسکن» سند مرکب با همان قاعدهٔ فیلد `destinationAccount` اسناد زندهٔ B155 (ترجیح کیف پول/دارایی) به «مسکن» دارایی می‌خورد؛
        // مانده‌های سند مرکب فقط از اقلام است و تغییر نام برچسب را از اقلام بازمی‌سازد (آزمون بعدی)، پس این پیوند اثری ندارد.
        assertEquals(store.id("asset", "مسکن"), links[2]!!.destinationAccountId)
        // دوباره اجرا ⇒ هیچ تغییری (ایمن برای تکرار).
        val again = dump(store) to store.read("budgets", BudgetEntity::class.java)
        assertEquals(counts, AppDatabaseMigrations.backfillSide(store::rows, store::exec))
        assertEquals(again, dump(store) to store.read("budgets", BudgetEntity::class.java))
    }

    @Test
    fun renameKeepsSideTablesAndClosedYearDocumentsLinkedAndFollowsOnlyAutomaticTitles() {
        val store = migrated()
        val linker = AccountLinker(store.linkDao)
        val repo = AccountWriteRepositoryImpl(store.accountWriteDao, store.runner, Dispatchers.Unconfined, linker = linker)
        val cash = store.id("cash", "صندوق اصلی")
        val expenseHousing = store.id("expense", "مسکن")
        runBlocking {
            val c = repo.records().single { it.id?.text == cash }
            assertTrue(repo.replace(c.position, c.copy(name = "کیف پول خانه")))
            val h = repo.records().single { it.id?.text == expenseHousing }
            assertTrue(repo.replace(h.position, h.copy(name = "اجاره خانه")))
        }
        val rows = store.transactions().associateBy { it.jsId }
        assertEquals("اجاره خانه", rows["1"]!!.title) // عنوان خودکار (نام طرف حساب) ⇒ نام تازه
        assertEquals("مسکن", rows["2"]!!.title) // سند درآمد مال «مسکن» درآمد است
        assertEquals("مسکن", rows["3"]!!.title) // عنوانی که کاربر نوشته هرگز
        assertEquals("اجاره خانه", rows["3"]!!.category)
        assertEquals("انتقال به کیف پول خانه", rows["4"]!!.title) // عنوان خودکار انتقال
        assertEquals("اجاره خانه + خرید روزانه و سوپرمارکت", rows["5"]!!.title) // عنوان خودکار مرکب = برچسب مقصدها
        assertEquals("اجاره خانه + خرید روزانه و سوپرمارکت", rows["5"]!!.destinationAccount)
        assertEquals("مسکن", rows["6"]!!.title) // بی پرچم (`hasManualDescription` ناموجود) ⇒ عنوان دست نمی‌خورد
        assertEquals("اجاره خانه", rows["6"]!!.category)

        assertEquals("اجاره خانه", store.read("budgets", BudgetEntity::class.java).single().category)
        val rule = store.read("recurring_rules", RecurringRuleEntity::class.java).single()
        assertEquals("مسکن", rule.category) // درآمد
        assertEquals("کیف پول خانه", rule.fromAccount)
        val shortcut = store.read("shortcuts", ShortcutEntity::class.java).single()
        assertEquals("کیف پول خانه", shortcut.fromAccount)
        assertEquals("اجاره خانه", shortcut.toAccount)
        val loan = store.read("loans", LoanEntity::class.java).single()
        assertEquals("کیف پول خانه", loan.destinationAccount)
        assertEquals("کیف پول خانه", loan.downPaymentAccount)
        assertEquals("سرفصل ناموجود", loan.upfrontFeeAccount)
        assertEquals("کیف پول خانه", store.read("installments", InstallmentEntity::class.java).single().paidFromAccount)
        assertEquals(cash, loan.destinationAccountId)

        val year = store.read("fiscal_years", FiscalYearEntity::class.java).single()
        val archived = LegacyJson.parseToJsonElement(year.archivedTransactionsJson!!).jsonArray.map { it.jsonObject }
        fun text(o: JsonObject, key: String) = o[key]?.jsonPrimitive?.content
        assertEquals("اجاره خانه", text(archived[0], "category"))
        assertEquals("اجاره خانه", text(archived[0], "title"))
        assertEquals("کیف پول خانه", text(archived[0], "account"))
        assertEquals("مسکن", text(archived[1], "category")) // درآمد
        assertEquals("اجارهٔ دریافتی", text(archived[1], "title"))
        assertEquals("کیف پول خانه", archived[1]["check"]!!.jsonObject["linkedBank"]!!.jsonPrimitive.content)
        assertEquals("اجاره خانه", archived[2]["compoundDestinations"]!!.jsonArray[0].jsonObject["account"]!!.jsonPrimitive.content)
        assertEquals("اجاره خانه", text(archived[2], "destinationAccount")) // برچسب خودکار
        assertEquals("اجاره خانه", text(archived[2], "title")) // عنوان خودکار
        assertEquals(archived[0].keys.toList(), LegacyJson.parseToJsonElement(archivedJson).jsonArray[0].jsonObject.keys.toList()) // ترتیب کلیدها
        assertNotNull(year.archivedAccountLinksJson)

        // پشتیبان همان قالب WebView: هیچ شناسهٔ پیوندی در JSON نیست.
        val exported = listOf(
            BudgetJsonMapper.toJson(store.read("budgets", BudgetEntity::class.java).single().toDomain()),
            RecurringRuleJsonMapper.toJson(rule.toDomain()),
            ShortcutJsonMapper.toJson(shortcut.toDomain()),
            LoanJsonMapper.toJson(loan.toDomain()),
            FiscalYearJsonMapper.toJson(year.toDomain()),
        ).joinToString()
        for (key in listOf("categoryId", "fromAccountId", "toAccountId", "destinationAccountId", "archivedAccountLinks")) assertFalse(key, key in exported)
    }

    @Test
    fun sideColumnsUseTheFieldRulesOfTheDocumentsTheyCreate() {
        assertEquals(AccountLinkField.CATEGORY, SideLinkFields.field("budgets.categoryId", "expense"))
        assertEquals(AccountLinkField.CATEGORY, SideLinkFields.field("recurring_rules.categoryId", "income"))
        assertEquals(AccountLinkField.ACCOUNT, SideLinkFields.field("recurring_rules.fromAccountId", "transfer"))
        assertEquals(AccountLinkField.DESTINATION, SideLinkFields.field("recurring_rules.toAccountId", "transfer"))
        assertEquals(AccountLinkField.CATEGORY, SideLinkFields.field("shortcuts.toAccountId", "expense"))
        assertEquals(AccountLinkField.DESTINATION, SideLinkFields.field("shortcuts.toAccountId", "transfer"))
        assertEquals(AccountLinkField.ACCOUNT, SideLinkFields.field("loans.upfrontFeeAccountId", null))
        assertEquals(AccountLinkField.ACCOUNT, SideLinkFields.field("installments.paidFromAccountId", null))
        // هر ستون یک دستور به‌روزرسانی دارد و متن جایگاهی همان ترتیب `:id`، `:rowId` را نگه می‌دارد.
        assertEquals(11, com.maymoney.app.data.local.query.AccountLinkSql.SIDE_SET_BY_SLOT.size)
        assertEquals(
            "UPDATE budgets SET categoryId = ? WHERE rowId = ?",
            com.maymoney.app.data.local.query.AccountLinkSql.positional(com.maymoney.app.data.local.query.AccountLinkSql.SET_BUDGET_CATEGORY),
        )
    }
}
