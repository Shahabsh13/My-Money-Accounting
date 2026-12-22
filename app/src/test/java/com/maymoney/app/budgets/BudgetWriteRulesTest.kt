package com.maymoney.app.budgets

import com.maymoney.app.data.local.dao.BudgetDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.BudgetEntity
import com.maymoney.app.data.mapper.BudgetEntryMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.BudgetWriteRepositoryImpl
import com.maymoney.app.domain.model.BudgetEntry
import com.maymoney.app.domain.model.BudgetFormDraft
import com.maymoney.app.domain.model.BudgetSaveResult
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.budgets.BudgetWriteRules
import com.maymoney.app.domain.usecase.budgets.EditBudgetUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون تفاضلی دکمه‌های نوشتن «بودجه‌بندی هوشمند» (فاز C، C-6) در برابر کد واقعی `067-inline.js`
 * (`budgets/js-budget-write-fixtures.json`، تولید `tools/js/native-budget-write-fixtures.cjs`): رکورد فرم `Dq`، مدل ۵۰-۳۰-۲۰
 * `he`، ذخیره `K` و حذف `Q`؛ و اصلاح‌های فقط Native B52…B55 روی مخزن واقعی ([BudgetWriteRepositoryImpl]) با DAO درون‌حافظه.
 */
class BudgetWriteRulesTest {
    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/budgets/js-budget-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    /** DAO درون‌حافظه با همان معنای کوئری‌های [BudgetDao]. */
    class FakeBudgetDao(initial: List<BudgetEntity>, private val income: Long = 0L) : BudgetDao {
        val rows: MutableList<BudgetEntity> = initial.toMutableList()
        private var nextRow = 10_000L
        override suspend fun insertAll(items: List<BudgetEntity>) { items.forEach { insert(it) } }
        override suspend fun getAll(): List<BudgetEntity> = rows.sortedBy { it.position }
        override suspend fun count(): Int = rows.size
        override suspend fun deleteAll() { rows.clear() }
        override suspend fun insert(item: BudgetEntity) { rows += item.copy(rowId = if (item.rowId == 0L) nextRow++ else item.rowId) }
        override suspend fun update(item: BudgetEntity) {
            val i = rows.indexOfFirst { it.rowId == item.rowId }
            if (i >= 0) rows[i] = item
        }
        override suspend fun getAt(position: Int): BudgetEntity? = rows.firstOrNull { it.position == position }
        override suspend fun shiftPositions(from: Int, delta: Int) {
            rows.replaceAll { if (it.position >= from) it.copy(position = it.position + delta) else it }
        }
        override suspend fun deleteAt(position: Int) { rows.removeAll { it.position == position } }
        override suspend fun incomeTotal(): Long = income
    }

    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    private fun entities(list: JsonArray): List<BudgetEntity> =
        list.mapIndexed { i, o -> BudgetJsonMapper.fromJson(o.jsonObject, i).toEntity().copy(rowId = i + 1L) }

    private fun json(dao: FakeBudgetDao): List<JsonObject> = runBlocking { dao.getAll() }.map { BudgetJsonMapper.toJson(it.toDomain()) }

    private fun json(entry: BudgetEntry): JsonObject = BudgetJsonMapper.toJson(BudgetEntryMapper.budget(entry, 0))

    private fun entry(o: JsonObject, position: Int = 0): BudgetEntry = BudgetEntryMapper.entry(BudgetJsonMapper.fromJson(o, position))

    private fun draft(state: JsonObject) = BudgetFormDraft(
        title = state["title"]!!.jsonPrimitive.content,
        category = state["category"]!!.jsonPrimitive.content,
        period = state["period"]!!.jsonPrimitive.content,
        periodYear = state["year"]!!.jsonPrimitive.content,
        periodMonth = state["month"]!!.jsonPrimitive.content,
        limitDigits = state["limit"]!!.jsonPrimitive.content,
        alertThresholdPercent = state["threshold"]!!.jsonPrimitive.long,
        rollover = state["rollover"]!!.jsonPrimitive.boolean,
        notes = state["notes"]!!.jsonPrimitive.content,
    )

    @Test
    fun formRecordsMatchTheRealDqSubmit() {
        val today = fixture["today"]!!.jsonPrimitive.content
        for (case in fixture["forms"]!!.jsonArray.map { it.jsonObject }) {
            val name = case["name"]!!.jsonPrimitive.content
            val d = draft(case["state"]!!.jsonObject)
            val editing = (case["editing"] as? JsonObject)?.let { entry(it) }
            val expected = case["record"]
            val errors = BudgetWriteRules.validate(d)
            if (expected is JsonNull) {
                assertTrue(name, errors.any)
                continue
            }
            assertFalse(name, errors.any)
            val record = BudgetWriteRules.record(d, editing, LegacyId("1000", true), today)
            assertEquals(name, expected!!.jsonObject, json(record))
        }
    }

    @Test
    fun modelMatchesTheRealHeIncludingRoundingFallbackAndKeptBudgets() {
        val today = fixture["today"]!!.jsonPrimitive.content
        for (case in fixture["models"]!!.jsonArray.map { it.jsonObject }) {
            val name = case["name"]!!.jsonPrimitive.content
            val year = case["N"]!!.jsonPrimitive.content
            val month = case["b"]!!.jsonPrimitive.content
            val income = case["transactions"]!!.jsonArray.map { it.jsonObject }
                .filter { it["type"]?.jsonPrimitive?.content == "income" }
                .sumOf { it["amount"]?.jsonPrimitive?.longOrNull ?: 0L }
            val start = case["idStart"]!!.jsonPrimitive.long
            val ids = (0..3).map { start + it + (it + 1) }
            val entries = case["budgets"]!!.jsonArray.mapIndexed { i, o -> entry(o.jsonObject, i) }
            val removals = BudgetWriteRules.webViewModelRemovals(entries, year, month)
            // همهٔ سال/ماه‌های این fixture رشته‌اند ⇒ مقایسهٔ عددی Native (B55) همان نتیجه را دارد.
            assertEquals(name, removals, BudgetWriteRules.modelRemovals(entries, year, month))
            val kept = entries.filter { it.position !in removals }.map { json(it) }
            val model = BudgetWriteRules.model(income, year, month, today, ids).map { json(it) }
            assertEquals(name, case["result"]!!.jsonArray.map { it.jsonObject }, kept + model)
        }
    }

    @Test
    fun useCaseSavesPrependsReplacesDeletesAndAppliesTheModelLikeTheRealPage() = runBlocking {
        val budgets = fixture["models"]!!.jsonArray.first().jsonObject["budgets"]!!.jsonArray
        val today = fixture["today"]!!.jsonPrimitive.content
        val saves = fixture["saves"]!!.jsonArray.associate { it.jsonObject["name"]!!.jsonPrimitive.content to it.jsonObject }

        // `K` ویرایش (شناسه‌ها یکتا): همان جای قلم.
        var dao = FakeBudgetDao(entities(budgets))
        var useCase = EditBudgetUseCase(BudgetWriteRepositoryImpl(dao, DirectRunner)) { 5000L }
        val original = useCase.entryAt(1)!!
        val edit = BudgetWriteRules.editDraft(original, "1405", "09").copy(title = "خوراک ویرایش")
        val saved = useCase.save(edit, 1, today) as BudgetSaveResult.Saved
        assertTrue(saved.edited)
        assertEquals(saves["replace-by-id"]!!["result"]!!.jsonArray.map { it.jsonObject["id"] }, json(dao).map { it["id"] })
        assertEquals("خوراک ویرایش", json(dao)[1]["title"]!!.jsonPrimitive.content)
        assertEquals(listOf(0, 1, 2, 3), dao.getAll().map { it.position })

        // `K` بودجهٔ تازه: ابتدای آرایه با شناسهٔ `__hesabnoNextId` و `createdAt` امروز.
        val fresh = BudgetWriteRules.newDraft("1405", "09").copy(title = "تازه", limitDigits = "1000")
        val added = useCase.save(fresh, null, today) as BudgetSaveResult.Saved
        assertFalse(added.edited)
        assertEquals(JsonPrimitive(5000L), json(dao)[0]["id"])
        assertEquals(today, json(dao)[0]["createdAt"]!!.jsonPrimitive.content)
        assertEquals(listOf(0, 1, 2, 3, 4), dao.getAll().map { it.position })

        // نامعتبر: هیچ نوشتنی.
        val before = json(dao)
        assertTrue(useCase.save(fresh.copy(title = " "), null, today) is BudgetSaveResult.Invalid)
        assertEquals(before, json(dao))

        // `Q` حذف (شناسهٔ یکتا) = WebView.
        val deletes = fixture["deletes"]!!.jsonArray.associate { it.jsonObject["name"]!!.jsonPrimitive.content to it.jsonObject }
        dao = FakeBudgetDao(entities(budgets))
        useCase = EditBudgetUseCase(BudgetWriteRepositoryImpl(dao, DirectRunner)) { 5000L }
        assertTrue(useCase.delete(2))
        assertEquals(deletes["delete-by-id"]!!["result"]!!.jsonArray.map { it.jsonObject }, json(dao))
        assertEquals(listOf(0, 1, 2), dao.getAll().map { it.position })
        assertFalse(useCase.delete(9))

        // مدل: درآمد از مخزن، چهار شناسهٔ `nextId() + i`.
        val model = fixture["models"]!!.jsonArray.first { it.jsonObject["name"]!!.jsonPrimitive.content == "income-sum" }.jsonObject
        dao = FakeBudgetDao(entities(budgets), income = 150_000_001L)
        useCase = EditBudgetUseCase(BudgetWriteRepositoryImpl(dao, DirectRunner)) { 5000L }
        useCase.applyModel("1405", "09", today)
        assertEquals(model["result"]!!.jsonArray.map { it.jsonObject }, json(dao))
        assertEquals((0..5).toList(), dao.getAll().map { it.position })
    }

    @Test
    fun b52EditAndDeleteActOnlyOnTheTappedBudget() = runBlocking {
        val case = fixture["deletes"]!!.jsonArray.first { it.jsonObject["name"]!!.jsonPrimitive.content == "delete-duplicate-ids" }.jsonObject
        val budgets = case["budgets"]!!.jsonArray
        // WebView `Q(504)` حذف هر دو قلم هم‌شناسه.
        assertEquals(3, case["result"]!!.jsonArray.size)
        val dao = FakeBudgetDao(entities(budgets))
        val useCase = EditBudgetUseCase(BudgetWriteRepositoryImpl(dao, DirectRunner)) { 5000L }
        assertTrue(useCase.delete(4))
        assertEquals(listOf("سقف کل", "خوراک", "درمان سالانه", "قبوض"), json(dao).map { it["title"]!!.jsonPrimitive.content })
        // ویرایش قلم بی‌شناسه فقط همان قلم را عوض می‌کند (WebView `findIndex(id === undefined)` نخستین بی‌شناسه را).
        val noId = FakeBudgetDao(entities(JsonArray(budgets.map { JsonObject(it.jsonObject - "id") })))
        val edit = EditBudgetUseCase(BudgetWriteRepositoryImpl(noId, DirectRunner)) { 5000L }
        val entry = edit.entryAt(2)!!
        assertNull(entry.id)
        edit.save(BudgetWriteRules.editDraft(entry, "1405", "09").copy(title = "درمان ویرایش"), 2, "1405/09/20")
        assertEquals(listOf("سقف کل", "خوراک", "درمان ویرایش", "قبوض", "قبوض تکراری"), json(noId).map { it["title"]!!.jsonPrimitive.content })
        assertNull(json(noId)[2]["id"])
    }

    @Test
    fun b53EditKeepsKeysTheFormDoesNotKnowAndDropsStaleFormKeys() = runBlocking {
        val legacy = fixture["forms"]!!.jsonArray.first { it.jsonObject["name"]!!.jsonPrimitive.content == "edit-to-yearly" }.jsonObject
        val dao = FakeBudgetDao(entities(JsonArray(listOf(legacy["editing"]!!))))
        val useCase = EditBudgetUseCase(BudgetWriteRepositoryImpl(dao, DirectRunner)) { 5000L }
        val result = useCase.save(draft(legacy["state"]!!.jsonObject), 0, "1405/09/20") as BudgetSaveResult.Saved
        assertTrue(result.edited)
        val row = json(dao).single()
        // WebView همان رکورد را بی `color`/`icon` ذخیره می‌کند؛ Native آن دو را نگه می‌دارد و بقیه برابر WebView است.
        assertEquals(JsonPrimitive("#10b981"), row["color"])
        assertEquals(JsonPrimitive("Utensils"), row["icon"])
        assertEquals(legacy["record"]!!.jsonObject, JsonObject(row - "color" - "icon"))
        assertNull("periodMonth of a yearly edit is removed", row["periodMonth"])
    }

    @Test
    fun b54LegacyBudgetWithoutLimitThresholdOrPeriodOpensWithFormDefaults() {
        val legacy = BudgetEntry(
            position = 3, id = LegacyId("9", true), title = null, category = "خوراک", period = null, periodYear = null, periodMonth = "9",
            periodLabel = null, limitAmount = null, alertThresholdPercent = null, rollover = null, notes = null, status = null, createdAt = null,
        )
        val d = BudgetWriteRules.editDraft(legacy, "1405", "09")
        assertEquals(BudgetFormDraft("", "خوراک", "monthly", "1405", "09", "", 80L, false, ""), d)
        assertEquals("08", BudgetWriteRules.editDraft(legacy.copy(periodMonth = "8"), "1405", "09").periodMonth)
        assertEquals("09", BudgetWriteRules.editDraft(legacy.copy(periodMonth = ""), "1405", "09").periodMonth)
        assertEquals("1500000", BudgetWriteRules.editDraft(legacy.copy(limitAmount = 1_500_000), "1405", "09").limitDigits)
        // سقف خالی ⇒ «ذخیره» نامعتبر می‌ماند (مثل فرم تازه).
        assertTrue(BudgetWriteRules.validate(d).limit)
    }

    @Test
    fun b55ModelRemovesThisMonthsNumericBudgetsThatNativeShows() {
        val entries = listOf(
            BudgetEntry(0, LegacyId("1", true), "عددی", "خوراک", "monthly", "1405", "9", null, 900_000, 80, false, null, "active", null),
            BudgetEntry(1, LegacyId("2", true), "رشته", "خوراک", "monthly", "1405", "09", null, 900_000, 80, false, null, "active", null),
            BudgetEntry(2, LegacyId("3", true), "ماه قبل", "خوراک", "monthly", "1405", "08", null, 900_000, 80, false, null, "active", null),
            BudgetEntry(3, LegacyId("4", true), "سالانه", "خوراک", "yearly", "1405", null, null, 900_000, 80, false, null, "active", null),
        )
        assertEquals(listOf(1), BudgetWriteRules.webViewModelRemovals(entries, "1405", "09"))
        assertEquals(listOf(0, 1), BudgetWriteRules.modelRemovals(entries, "1405", "09"))
    }

    @Test
    fun expenseTemplateLikeOnOpenAddExpense() {
        assertNull(BudgetWriteRules.expenseTemplate("ALL_EXPENSES", emptyList()))
        assertNull(BudgetWriteRules.expenseTemplate(null, emptyList()))
        val t = BudgetWriteRules.expenseTemplate("خوراک", emptyList())!!
        assertEquals("expense", t.type)
        assertEquals("خوراک", t.to)
        assertEquals("کارت شتاب", t.from)
        assertEquals("خوراک", t.name)
        assertNull(t.amount)
    }

    @Test
    fun limitDigitsAndLabels() {
        assertEquals("1500000", BudgetWriteRules.limitDigits("۱،۵۰۰،۰۰۰"))
        assertEquals(2_000_000L, BudgetWriteRules.limitValue("۲,۰۰۰,۰۰۰"))
        assertEquals(0L, BudgetWriteRules.limitValue(""))
        assertEquals("آذر 1405", BudgetWriteRules.periodLabel("monthly", "1405", "09"))
        assertEquals(" 1405", BudgetWriteRules.periodLabel("monthly", "1405", "13"))
        assertEquals("1406", BudgetWriteRules.periodLabel("yearly", "1406", "09"))
        assertEquals(6, BudgetWriteRules.SUGGESTIONS.size)
        assertEquals("بنزین و سوخت", BudgetWriteRules.SUGGESTIONS[3].category)
    }
}
