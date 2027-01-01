package com.maymoney.app.recurring

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.RecurringWriteMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.RecurringFormDraft
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.RecurringTemplate
import com.maymoney.app.domain.model.ShortcutFormDraft
import com.maymoney.app.domain.usecase.recurring.RecurringWriteRules
import com.maymoney.app.domain.usecase.recurring.ShortcutWriteRules
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * دکمه‌های نوشتن «دوره‌ای و میانبرهای سریع» (فاز C، برش C-7) در برابر **کد واقعی WebView**: fixture `js-recurring-write-fixtures.json`
 * (`tools/js/native-recurring-write-fixtures.cjs`) از `Eq` (پیش‌فرض‌ها، `Ce`، `ge`)، `Aq` (`T`/`P`/`I`/`U`)، `xk` و `P9`. Native:
 * [RecurringWriteRules]/[ShortcutWriteRules] + [RecurringWriteMapper]؛ رکوردها باید برابر باشند (ترتیب کلیدها مهم نیست) جز اصلاح‌های
 * فقط Native B98–B108 که آزمون صریح دارند.
 */
class RecurringWriteRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/recurring/js-recurring-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val today get() = fixture["today"]!!.jsonPrimitive.content
    private val time get() = fixture["time"]!!.jsonPrimitive.content
    private val accounts: List<Account> by lazy { accountsOf(fixture["accounts"]!!) }
    private fun accountsOf(e: JsonElement) = e.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    private val noBanks: List<Account> by lazy { accounts.filter { it.group != "bank" && it.group != "cash" } }

    private fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
    private fun JsonObject.lng(key: String) = (this[key] as? JsonPrimitive)?.longOrNull
    private fun JsonObject.bool(key: String) = (this[key] as? JsonPrimitive)?.booleanOrNull

    /** state فرم JS ⇒ [RecurringFormDraft] (مبلغ رشتهٔ ورودی کاربر؛ Native ارقام را نگه می‌دارد). */
    private fun draftOf(s: JsonObject) = RecurringFormDraft(
        type = s.str("type")!!, title = s.str("title").orEmpty(), amountDigits = RecurringWriteRules.digits(s.str("amount").orEmpty()),
        category = s.str("category").orEmpty(), fromAccount = s.str("fromAccount").orEmpty(), toAccount = s.str("toAccount").orEmpty(),
        frequency = s.str("frequency")!!, intervalValue = s.lng("intervalValue")!!, dayOfMonth = s.lng("dayOfMonth")!!,
        startDate = s.str("startDate").orEmpty(), endDateEnabled = s.bool("endDateEnabled") == true, endDate = s.str("endDate").orEmpty(),
        maxExecutions = s.str("maxExecutions").orEmpty(), autoCreate = s.bool("autoCreate") == true,
        remindDaysBefore = s.lng("remindDaysBefore")!!, description = s.str("description").orEmpty(),
    )

    /** پیش‌فرض Native با state JS برابر (مبلغ: ارقام). */
    private fun assertDraft(name: String, expected: JsonObject, actual: RecurringFormDraft) {
        assertEquals(name, draftOf(expected), actual)
    }

    private fun rule(o: JsonElement, position: Int = 0) = RecurringRuleJsonMapper.fromJson(o.jsonObject, position)
    private fun norm(o: JsonElement) = RecurringRuleJsonMapper.toJson(rule(o))
    private fun json(r: RecurringRule) = RecurringRuleJsonMapper.toJson(r)

    private fun template(o: JsonObject) = RecurringTemplate(
        name = o.str("name")!!, icon = o.str("icon")!!, type = o.str("type")!!, category = o.str("category")!!,
        frequency = o.str("frequency")!!, dayOfMonth = o.lng("dayOfMonth"), defaultTitle = o.str("defaultTitle")!!,
    )

    private fun case(list: String, name: String) = fixture[list]!!.jsonArray.map { it.jsonObject }.first { it.str("name") == name }

    @Test
    fun templatesMatchCq() {
        assertEquals(fixture["templates"]!!.jsonArray.map { template(it.jsonObject) }, RecurringWriteRules.TEMPLATES)
    }

    @Test
    fun formDefaultsMatchTheUseEffect() {
        assertDraft("defaults-new", case("forms", "defaults-new")["state"]!!.jsonObject, RecurringWriteRules.newDraft(accounts, today))
        assertDraft("defaults-new-no-banks", case("forms", "defaults-new-no-banks")["state"]!!.jsonObject, RecurringWriteRules.newDraft(noBanks, today))
        val legacy = rule(case("forms", "defaults-edit")["editing"]!!)
        assertDraft("defaults-edit", case("forms", "defaults-edit")["state"]!!.jsonObject, RecurringWriteRules.editDraft(legacy, today))
    }

    /** B108: WebView فرم تازه را پس از نوع «درآمد» با سرفصل درآمد ولی نوع «هزینه» باز می‌کند؛ Native سرفصل هم‌نوع. */
    @Test
    fun newFormCategoryAlwaysFitsItsType() {
        val js = case("forms", "defaults-new-income-type")["state"]!!.jsonObject
        assertEquals("expense", js.str("type"))
        assertEquals("حقوق و دستمزد", js.str("category"))
        val native = RecurringWriteRules.newDraft(accounts, today)
        assertEquals("expense", native.type)
        assertEquals("خوراک", native.category)
    }

    /** B105: فرم ویرایش قاعدهٔ بی مبلغ در WebView از کار می‌افتد؛ Native مبلغ خالی و بقیه همان. */
    @Test
    fun editFormOfARuleWithoutAmountDoesNotCrash() {
        val c = case("forms", "defaults-edit-missing-amount")
        assertNotNull(c["state"]!!.jsonObject.str("error"))
        val draft = RecurringWriteRules.editDraft(rule(c["editing"]!!), today)
        assertEquals("", draft.amountDigits)
        assertEquals(draftOf(case("forms", "defaults-edit")["state"]!!.jsonObject).copy(amountDigits = ""), draft)
        assertTrue(RecurringWriteRules.validate(draft, accounts).amount)
    }

    @Test
    fun templatesApplyLikeCe() {
        val base = RecurringWriteRules.newDraft(accounts, today)
        val list = fixture["templateApplied"]!!.jsonArray.map { it.jsonObject }
        assertEquals(6, list.size)
        for (c in list) {
            assertDraft(c.str("name")!!, c["state"]!!.jsonObject, RecurringWriteRules.applyTemplate(base, template(c["template"]!!.jsonObject)))
        }
    }

    @Test
    fun submitRecordsMatchGe() {
        var compared = 0
        for (c in fixture["submits"]!!.jsonArray.map { it.jsonObject }) {
            val name = c.str("name")!!
            val accts = if (c.bool("noBanks") == true) noBanks else accounts
            val draft = draftOf(c["state"]!!.jsonObject)
            val editingJson = c["editing"] as? JsonObject
            val editing = editingJson?.let { rule(it) }
            val errors = RecurringWriteRules.validate(draft, accts)
            val expected = c["record"] as? JsonObject
            if (expected == null) {
                assertTrue("$name invalid", errors.any)
                assertFalse("$name stays open", c.bool("closed") == true)
                compared++
                continue
            }
            assertFalse("$name valid", errors.any)
            val record = RecurringWriteRules.record(draft, editing, 1000L, today, accts)
            if (editing == null) {
                assertEquals(name, norm(expected), json(RecurringWriteMapper.newRule(record, 0)))
            } else {
                // B104: WebView `project` و کلیدهای ناشناخته را می‌اندازد؛ Native آن‌ها را از قاعدهٔ قبلی نگه می‌دارد.
                val merged = RecurringWriteMapper.editRule(record, editing, RecurringWriteRules.FORM_KEYS, RecurringWriteRules.CARRIED_KEYS, 0)
                val kept = LinkedHashMap(norm(expected))
                kept["project"] = editingJson["project"]!!
                kept["color"] = editingJson["color"]!!
                assertEquals(name, JsonObject(kept), json(merged))
                assertFalse(name, norm(expected).containsKey("project"))
            }
            compared++
        }
        assertEquals(15, compared)
    }

    /** B107: WebView انتقال بی مقصد/با مقصد برابر مبدأ را ذخیره می‌کند؛ Native نامعتبر. */
    @Test
    fun transferNeedsADistinctDestination() {
        val draft = draftOf(case("submits", "new-transfer-quarterly")["state"]!!.jsonObject)
        assertFalse(RecurringWriteRules.validate(draft, accounts).any)
        assertTrue(RecurringWriteRules.validate(draft.copy(toAccount = ""), accounts).toAccount)
        assertTrue(RecurringWriteRules.validate(draft.copy(toAccount = draft.fromAccount), accounts).toAccount)
        // مبدأ خالی ⇒ نخستین کیف (بانک ملت)؛ مقصد همان ⇒ نامعتبر.
        assertTrue(RecurringWriteRules.validate(draft.copy(fromAccount = "", toAccount = "بانک ملت"), accounts).toAccount)
        assertFalse(RecurringWriteRules.validate(draft.copy(type = "expense", toAccount = ""), accounts).toAccount)
    }

    /** B108: تغییر نوع سرفصل نامتناسب را با نخستین سرفصل هم‌نوع عوض می‌کند؛ سرفصل متناسب می‌ماند. */
    @Test
    fun typeSwitchResetsAMismatchedCategory() {
        val base = RecurringWriteRules.newDraft(accounts, today)
        assertEquals("حقوق و دستمزد", RecurringWriteRules.withType(base, "income", accounts).category)
        assertEquals("خوراک", RecurringWriteRules.withType(base.copy(type = "income", category = "حقوق و دستمزد"), "expense", accounts).category)
        assertEquals("اجاره‌بها", RecurringWriteRules.withType(base.copy(type = "income", category = "اجاره‌بها"), "expense", accounts).category)
        assertEquals("خوراک", RecurringWriteRules.withType(base, "transfer", accounts).category)
        assertEquals("", RecurringWriteRules.withType(base, "income", accounts.filter { it.group != "income" }).category)
    }

    @Test
    fun nextDueMatchesXk() {
        val list = fixture["xk"]!!.jsonArray.map { it.jsonObject }
        assertEquals(25, list.size)
        for (c in list) {
            val date = c.str("date")!!
            assertEquals("$date ${c.str("frequency")} ${c.lng("interval")}", c.str("result"),
                RecurringWriteRules.nextDue(date, c.str("frequency"), c.lng("interval")!!, c.str("today")!!))
        }
    }

    private val rules get() = fixture["rules"]!!.jsonArray.mapIndexed { i, o -> rule(o, i) }
    private val rulesJson get() = fixture["rules"]!!.jsonArray.map { norm(it) }

    @Test
    fun pageSaveReplacesOrPrepends() {
        val replace = case("saves", "replace-by-id")
        val r = rule(replace["record"]!!)
        val merged = RecurringWriteMapper.editRule(r, rules[0], RecurringWriteRules.FORM_KEYS, RecurringWriteRules.CARRIED_KEYS, 0)
        val expected = replace["result"]!!.jsonArray.map { norm(it) }
        assertEquals(expected, listOf(json(merged)) + rulesJson.drop(1))
        assertEquals(replace["toasts"]!!.jsonArray[0].jsonPrimitive.content, RecurringWriteRules.saveToast(true))
        val prepend = case("saves", "prepend")
        assertEquals(prepend["result"]!!.jsonArray.map { norm(it) }, listOf(json(RecurringWriteMapper.newRule(rule(prepend["record"]!!), 0))) + rulesJson)
        assertEquals(prepend["toasts"]!!.jsonArray[0].jsonPrimitive.content, RecurringWriteRules.saveToast(false))
        // هم‌شناسه: WebView نخستین هم‌شناسه (جای ۲) را جایگزین می‌کند؛ Native همان قلمی که ویرایش شد (B103).
        val dup = case("saves", "replace-first-duplicate-id")
        val d = RecurringWriteMapper.editRule(rule(dup["record"]!!), rules[2], RecurringWriteRules.FORM_KEYS, RecurringWriteRules.CARRIED_KEYS, 2)
        assertEquals(dup["result"]!!.jsonArray.map { norm(it) }, rulesJson.take(2) + json(d) + rulesJson.drop(3))
    }

    /** توقف/فعال‌سازی `P`؛ B102 قاعدهٔ بی‌وضعیت، B103 فقط همان قلم (WebView همهٔ هم‌شناسه‌ها). */
    @Test
    fun toggleMatchesPExceptTheDocumentedFixes() {
        for (c in fixture["toggles"]!!.jsonArray.map { it.jsonObject }) {
            val i = c.lng("index")!!.toInt()
            val expected = c["result"]!!.jsonArray.map { norm(it) }
            val webStatus = RecurringWriteRules.webViewToggledStatus(rules[i])
            assertEquals(c["toasts"]!!.jsonArray[0].jsonPrimitive.content, RecurringWriteRules.toggleToast(rules[i], webStatus))
            val next = RecurringWriteRules.toggled(rules[i])
            val native = rulesJson.toMutableList().also { it[i] = json(RecurringWriteMapper.updateRule(next, i)) }
            val sameId = rules.indices.filter { it != i && rules[it].id == rules[i].id }
            when {
                rules[i].status == null -> {
                    assertEquals("active", webStatus)
                    assertEquals("paused", next.status)
                    assertEquals("active", expected[i]["status"]!!.jsonPrimitive.content)
                }
                sameId.isNotEmpty() -> {
                    sameId.forEach { assertEquals(next.status, expected[it]["status"]!!.jsonPrimitive.content) }
                    assertEquals(expected[i], native[i])
                    sameId.forEach { assertEquals(rulesJson[it], native[it]) }
                }
                else -> assertEquals(c.str("name"), expected, native)
            }
        }
    }

    @Test
    fun deleteMatchesIExceptDuplicates() {
        val one = case("deletes", "delete-by-id")
        assertEquals(one["result"]!!.jsonArray.map { norm(it) }, rulesJson.filterIndexed { i, _ -> i != 1 })
        assertEquals(one["toasts"]!!.jsonArray[0].jsonPrimitive.content, RecurringWriteRules.DELETE_TOAST)
        val dup = case("deletes", "delete-duplicate-ids")
        assertEquals(rulesJson.size - 2, dup["result"]!!.jsonArray.size)
    }

    /** «ثبت نوبت جاری» `U`: سند و قاعدهٔ بعدی؛ B98 شمارهٔ سند، B100 شمار گم‌شده صفر. */
    @Test
    fun registerMatchesUExceptTheDocumentedFixes() {
        for (c in fixture["registers"]!!.jsonArray.map { it.jsonObject }) {
            val name = c.str("name")!!
            val i = c.lng("index")!!.toInt()
            val r = rules[i]
            assertTrue(name, RecurringWriteRules.canRegister(r))
            val doc = RecurringWriteRules.document(r, c.lng("idStart")!!, 42L, today, time)
            val expectedDoc = LinkedHashMap(TransactionJsonMapper.toJson(TransactionJsonMapper.fromJson(c["documents"]!!.jsonArray[0].jsonObject, 0)))
            expectedDoc["documentNumber"] = JsonPrimitive(42L)
            val next = RecurringWriteRules.afterRegister(r, today)
            val expected = c["result"]!!.jsonArray.map { norm(it) }
            assertEquals(c["toasts"]!!.jsonArray[0].jsonPrimitive.content, RecurringWriteRules.registerToast(r))
            if (r.totalExecutions == null) {
                assertTrue(name, expectedDoc["title"]!!.jsonPrimitive.content.contains("NaN"))
                expectedDoc["title"] = JsonPrimitive("${r.title} (نوبت دوره‌ای ۱)")
                assertEquals(1L, next.totalExecutions)
                val fixed = LinkedHashMap(expected[i]).also { it["totalExecutions"] = JsonPrimitive(1L) }
                assertEquals(name, JsonObject(fixed), json(RecurringWriteMapper.updateRule(next, i)))
            } else {
                assertEquals(name, expected[i], json(RecurringWriteMapper.updateRule(next, i)))
            }
            assertEquals(name, JsonObject(expectedDoc), TransactionJsonMapper.toJson(doc))
            // دیگر قاعده‌ها (B103: هم‌شناسه‌ها هم) دست‌نخورده در Native.
            val sameId = rules.indices.filter { it != i && rules[it].id == r.id }
            rules.indices.filter { it != i && it !in sameId }.forEach { assertEquals(name, rulesJson[it], expected[it]) }
        }
        // سقف اجرا ⇒ «تکمیل‌شده».
        assertEquals("completed", RecurringWriteRules.afterRegister(rules[2], today).status)
    }

    /** B101: قاعدهٔ بی مبلغ مثبت ثبت‌پذیر نیست (پیام)، و توقف/تکمیل‌شده دکمه ندارد. */
    @Test
    fun invalidAmountAndPausedRulesAreNotRegistered() {
        assertTrue(RecurringWriteRules.invalidAmountMessage(rules[0]).contains("«اجاره»"))
        assertFalse(RecurringWriteRules.canRegister(rules[1]))
        assertFalse(RecurringWriteRules.canRegister(rules[0].copy(status = "completed")))
    }

    // ── میانبرها ─────────────────────────────────────────────────────────────────────────────────────────────────────

    private val shortcuts get() = fixture["shortcuts"]!!.jsonArray.mapIndexed { i, o -> ShortcutJsonMapper.fromJson(o.jsonObject, i) }
    private fun sNorm(o: JsonElement, position: Int = 0) = ShortcutJsonMapper.toJson(ShortcutJsonMapper.fromJson(o.jsonObject, position))

    private fun shortcutDraft(f: JsonObject) = ShortcutFormDraft(
        name = f.str("name").orEmpty(), type = f.str("type")?.takeIf { it.isNotEmpty() } ?: "expense",
        amountDigits = f.str("amount").orEmpty(), from = f.str("from"), to = f.str("to"), description = f.str("description").orEmpty(),
    )

    @Test
    fun shortcutSavesMatchS() {
        val base = fixture["shortcuts"]!!.jsonArray.map { sNorm(it) }
        assertEquals(ShortcutWriteRules.newDraft(), shortcutDraft(fixture["newShortcut"]!!.jsonObject))
        for (c in fixture["shortcutSaves"]!!.jsonArray.map { it.jsonObject }) {
            val name = c.str("name")!!
            val form = c["form"]!!.jsonObject
            val expected = c["result"]!!.jsonArray.map { sNorm(it) }
            if (name == "edit-numeric-amount") continue
            val draft = shortcutDraft(form)
            val errors = ShortcutWriteRules.validate(draft)
            if (name == "invalid-from") {
                // B229 (۲۰۲۷-۰۱-۰۱): WebView میانبر بی «از حساب» را رد می‌کرد (نتیجه = همان فهرست)؛ Native آن را با `fromAccount: ""` می‌پذیرد.
                assertEquals(name, base, expected)
                assertFalse(name, errors.any)
                assertFalse(name, errors.from)
                val record = ShortcutWriteRules.record(draft, 77L, base.size)
                assertEquals("", record.fromAccount)
                assertEquals("خوراک", record.toAccount)
                continue
            }
            if (name.startsWith("invalid")) {
                assertTrue(name, errors.any)
                assertEquals(name, base, expected)
                continue
            }
            assertFalse(name, errors.any)
            val position = shortcuts.indexOfFirst { it.id?.text == form.str("id") }
            if (name.startsWith("new")) {
                assertEquals(-1, position)
                val record = ShortcutWriteRules.record(draft, form.lng("id")!!, base.size)
                assertEquals(name, expected, base + ShortcutJsonMapper.toJson(RecurringWriteMapper.newShortcut(record, base.size)))
            } else {
                val at = if (name == "edit-duplicate-id") 3 else position
                val record = ShortcutWriteRules.record(draft, null, at)
                val merged = ShortcutJsonMapper.toJson(RecurringWriteMapper.editShortcut(record, shortcuts[at], at))
                assertEquals(name, expected[at], merged)
                // B103: WebView همهٔ هم‌شناسه‌ها را جایگزین می‌کند؛ Native فقط همان جا. بقیه دست‌نخورده.
                val sameId = shortcuts.indices.filter { it != at && shortcuts[it].id == shortcuts[at].id }
                sameId.forEach { assertEquals(name, expected[at], expected[it]) }
                assertEquals(name, base.filterIndexed { i, _ -> i != at && i !in sameId }, expected.filterIndexed { i, _ -> i != at && i !in sameId })
            }
        }
    }

    /** B106: مبلغ عددی میانبر قدیمی در WebView `S` را با `trim is not a function` از کار می‌اندازد؛ Native رشتهٔ ارقام. */
    @Test
    fun legacyNumericShortcutAmountIsEditable() {
        val c = case("shortcutSaves", "edit-numeric-amount")
        assertEquals("re.trim is not a function", c.str("error"))
        val stored = ShortcutJsonMapper.fromJson(c["form"]!!.jsonObject, 0)
        val form = RecurringWriteMapper.shortcutForForm(stored)
        val draft = ShortcutWriteRules.editDraft(form)
        assertEquals("50000", draft.amountDigits)
        val merged = RecurringWriteMapper.editShortcut(ShortcutWriteRules.record(draft, null, 0), stored, 0)
        assertEquals(JsonPrimitive("50000"), ShortcutJsonMapper.toJson(merged)["amount"])
        assertEquals("خانه", merged.project)
    }

    @Test
    fun shortcutToggleKeepsJsTruthiness() {
        for (c in fixture["shortcutToggles"]!!.jsonArray.map { it.jsonObject }) {
            val id = c.lng("id")!!.toString()
            val i = shortcuts.indexOfFirst { it.id?.text == id }
            val expected = c["result"]!!.jsonArray.map { sNorm(it) }
            assertEquals(c.str("name"), expected[i], ShortcutJsonMapper.toJson(RecurringWriteMapper.toggleShortcut(shortcuts[i], i)))
        }
    }

    @Test
    fun shortcutFormLabelsAndGroups() {
        val income = ShortcutWriteRules.newDraft().copy(type = "income")
        assertEquals("دریافت از:", ShortcutWriteRules.toLabel(income))
        assertEquals("به حساب:", ShortcutWriteRules.fromLabel(income))
        assertEquals("پرداخت به:", ShortcutWriteRules.toLabel(ShortcutWriteRules.newDraft()))
        assertEquals(listOf("expense", "creditors", "debtors", "person"), ShortcutWriteRules.toGroups(ShortcutWriteRules.newDraft()))
        assertEquals("1500", ShortcutWriteRules.digits("۱,۵۰۰"))
    }
}
