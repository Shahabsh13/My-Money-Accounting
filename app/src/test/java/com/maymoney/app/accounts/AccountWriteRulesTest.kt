package com.maymoney.app.accounts

import com.maymoney.app.data.local.dao.AccountWriteDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.AccountRecordMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.AccountWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountDeletePlan
import com.maymoney.app.domain.model.AccountFormState
import com.maymoney.app.domain.model.AccountPinOutcome
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.accounts.AccountFormRules
import com.maymoney.app.domain.usecase.accounts.AccountWriteRules
import com.maymoney.app.domain.usecase.accounts.EditAccountsUseCase
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون تفاضلی دکمه‌های نوشتن «سرفصل حساب‌ها» و انتخابگر حساب (فاز C، C-3) در برابر کد واقعی `067-inline.js` و
 * `000-default-accounts.js` (`accounts/js-account-write-fixtures.json`، تولید `tools/js/native-account-write-fixtures.cjs`): کد
 * خودکار، پیش‌نویس تازه، نام حساب بانکی `Jd`، فرم `wk`، ذخیره، سنجاق، فعال/غیرفعال، قفل/غیرفعال‌سازی/حذف و ثبت از انتخابگر؛ و
 * اصلاح‌های فقط Native B71/B72/B74 روی مخزن واقعی ([AccountWriteRepositoryImpl]) با DAO درون‌حافظه.
 */
class AccountWriteRulesTest {
    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/accounts/js-account-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private val key = "hesabno:accounts_v5"

    private fun accounts(list: JsonArray): List<Account> = list.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i, key) }

    private fun records(list: JsonArray): List<AccountRecord> = accounts(list).map(AccountRecordMapper::record)

    private val base: JsonArray get() = fixture["accounts"]!!.jsonArray

    private fun json(record: AccountRecord, base: Account? = null): JsonObject =
        AccountJsonMapper.toJson(AccountRecordMapper.account(record, 0, key, base))

    private fun json(account: Account): JsonObject = AccountJsonMapper.toJson(account)

    private fun id(e: JsonElement?): LegacyId? = when {
        e == null || e is JsonNull -> null
        else -> e.jsonPrimitive.let { LegacyId(it.content, !it.isString) }
    }

    private fun text(e: JsonElement?): String? = (e as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

    @Test
    fun groupsAndLockedCodesMatchTheWebView() {
        val groups = fixture["groups"]!!.jsonArray.map { it.jsonObject }
        assertEquals(groups.map { text(it["id"]) }, AccountPickerRules.GROUPS.map { it.id })
        assertEquals(groups.map { text(it["code"]) }, AccountPickerRules.GROUPS.map { it.code })
        assertEquals(fixture["lockedCodes"]!!.jsonArray.map { text(it) }.toSet(), AccountWriteRules.LOCKED_CODES)
    }

    @Test
    fun automaticCodesMatchPageAndPicker() {
        val list = records(base)
        for (c in fixture["codes"]!!.jsonArray.map { it.jsonObject }) {
            val code = AccountWriteRules.nextCode(list, text(c["group"])!!, id(c["parentId"]))
            assertEquals(c.toString(), text(c["page"]), code)
            assertEquals(c.toString(), text(c["picker"]), code)
        }
    }

    @Test
    fun newDraftsMatchPageAndPicker() {
        val list = records(base)
        for (c in fixture["drafts"]!!.jsonArray.map { it.jsonObject }) {
            val group = text(c["group"])!!
            val parent = id(c["parentId"])
            val page = AccountWriteRules.newDraft(list, group, parent, LegacyId("9000", true), picker = false)
            val picker = AccountWriteRules.newDraft(list, group, parent, LegacyId("9000", true), picker = true)
            assertEquals(c.toString(), c["page"]!!.jsonObject, json(page))
            assertEquals(c.toString(), c["picker"]!!.jsonObject, json(picker))
        }
    }

    @Test
    fun bankAccountNamesMatchJd() {
        for (c in fixture["bankNames"]!!.jsonArray.map { it.jsonObject }) {
            assertEquals(
                c.toString(),
                text(c["name"]),
                AccountFormRules.bankAccountName(text(c["bank"]), text(c["account"]), text(c["title"]), text(c["card"])),
            )
        }
    }

    @Test
    fun formHandlersAndSubmitMatchWk() {
        for (c in fixture["forms"]!!.jsonArray.map { it.jsonObject }) {
            val name = text(c["name"])
            val draftJson = c["draft"]!!.jsonObject
            val draftAccount = AccountJsonMapper.fromJson(draftJson, 0, key)
            var state: AccountFormState = AccountFormRules.open(AccountRecordMapper.record(draftAccount), text(c["group"]) == "bank", true, true)
            var saved: AccountRecord? = null
            for (step in c["steps"]!!.jsonArray.map { it.jsonObject }) {
                val value = text(step["value"]).orEmpty()
                state = when (text(step["op"])) {
                    "bank" -> AccountFormRules.selectBank(state, value)
                    "account" -> AccountFormRules.accountNumber(state, value)
                    "title" -> AccountFormRules.title(state, value)
                    "card" -> AccountFormRules.cardNumber(state, value)
                    "sheba" -> AccountFormRules.sheba(state, value)
                    "balance" -> AccountFormRules.balance(state, value)
                    "name" -> AccountFormRules.name(state, value)
                    "description" -> AccountFormRules.description(state, value)
                    "branch" -> AccountFormRules.branch(state, value)
                    "picture" -> AccountFormRules.picture(state, value)
                    else -> AccountFormRules.submit(state).let { (next, record) -> saved = record; next }
                }
            }
            assertEquals("$name state", c["state"]!!.jsonObject, json(state.draft, draftAccount))
            assertEquals("$name title", text(c["customTitle"]), state.customTitle)
            assertEquals("$name balance", text(c["balanceText"]), state.balanceText)
            assertEquals("$name error", text(c["error"]), state.error)
            assertEquals("$name submitted", c["submitted"]!!.jsonPrimitive.boolean, state.submitted)
            val expected = c["saved"]
            if (expected == null || expected is JsonNull) assertNull(name, saved) else assertEquals("$name saved", expected.jsonObject, json(saved!!, draftAccount))
        }
    }

    /** WebView `ee`: جایگزینی هر هم‌شناسه با `{...he, ...K}` یا افزودن به انتها. */
    private fun webViewPageSave(list: List<Account>, record: AccountRecord): List<JsonObject> {
        val same = list.filter { AccountRecordMapper.record(it).id == record.id }
        if (same.isEmpty()) return list.map(::json) + json(record)
        return list.map { a -> if (a in same) AccountJsonMapper.toJson(AccountRecordMapper.account(record, a.position, key, a)) else json(a) }
    }

    @Test
    fun pageSavesMatchEeAndExpandTheParent() {
        val list = accounts(base)
        for (c in fixture["pageSaves"]!!.jsonArray.map { it.jsonObject }) {
            val record = AccountRecordMapper.record(AccountJsonMapper.fromJson(c["record"]!!.jsonObject, 0, key))
            assertEquals(text(c["name"]), c["result"]!!.jsonArray.map { it.jsonObject }, webViewPageSave(list, record))
            val expanded = c["expanded"]!!.jsonArray.map { id(it)!! }
            assertEquals(text(c["name"]), c["expandedAfter"]!!.jsonArray.map { id(it) }, AccountWriteRules.expandAfterSave(expanded, record))
        }
    }

    @Test
    fun pinsAndTogglesMatchTheWebViewById() {
        for (c in fixture["pins"]!!.jsonArray.map { it.jsonObject }) {
            val list = accounts(c["list"]!!.jsonArray)
            val recs = list.map(AccountRecordMapper::record)
            val index = c["index"]!!.jsonPrimitive.content.toInt()
            val outcome = AccountWriteRules.pinOutcome(recs, index)
            val changed = if (outcome == AccountPinOutcome.LIMIT) {
                emptyList()
            } else {
                AccountWriteRules.togglePinned(recs, AccountWriteRules.samePositions(recs, index, webView = true))
            }
            val result = list.map { a -> changed.firstOrNull { it.position == a.position }?.let { json(AccountRecordMapper.account(it, a.position, key, a, AccountWriteRules.PIN_KEYS)) } ?: json(a) }
            val page = c["page"]!!.jsonObject
            val app = c["app"]!!.jsonObject
            assertEquals(text(c["name"]), page["result"]!!.jsonArray.map { it.jsonObject }, result)
            assertEquals(text(c["name"]), app["result"]!!.jsonArray.map { it.jsonObject }, result)
            assertEquals(page["alerts"]!!.jsonArray.map { text(it) }, if (outcome == AccountPinOutcome.LIMIT) listOf(AccountWriteRules.PAGE_PIN_LIMIT_ALERT) else emptyList())
            val toast = when (outcome) {
                AccountPinOutcome.LIMIT -> AccountWriteRules.PICKER_PIN_LIMIT_TOAST
                AccountPinOutcome.UNPINNED -> AccountWriteRules.PICKER_UNPIN_TOAST
                AccountPinOutcome.PINNED -> AccountWriteRules.PICKER_PIN_TOAST
            }
            assertEquals(app["toasts"]!!.jsonArray.map { text(it) }, listOf(toast))
        }
        val list = accounts(base)
        val recs = list.map(AccountRecordMapper::record)
        for (c in fixture["toggles"]!!.jsonArray.map { it.jsonObject }) {
            val index = c["index"]!!.jsonPrimitive.content.toInt()
            val changed = AccountWriteRules.toggleActive(recs, AccountWriteRules.samePositions(recs, index, webView = true))
            val result = list.map { a -> changed.firstOrNull { it.position == a.position }?.let { json(AccountRecordMapper.account(it, a.position, key, a, AccountWriteRules.ACTIVE_KEYS)) } ?: json(a) }
            assertEquals(c["result"]!!.jsonArray.map { it.jsonObject }, result)
        }
    }

    @Test
    fun deletePlansMatchCe() {
        val list = accounts(base)
        val recs = list.map(AccountRecordMapper::record)
        for (c in fixture["deletes"]!!.jsonArray.map { it.jsonObject }) {
            val name = text(c["name"])
            val index = c["index"]!!.jsonPrimitive.content.toInt()
            val used = c["used"]!!.jsonArray.map { text(it)!! }.toSet()
            val confirm = c["confirm"]!!.jsonPrimitive.boolean
            val plan = AccountWriteRules.deletePlan(recs, index, used, webView = true)
            val alerts = c["alerts"]!!.jsonArray.map { text(it) }
            val confirms = c["confirms"]!!.jsonArray.map { text(it) }
            val expected = c["result"]!!.jsonArray.map { it.jsonObject }
            when (plan) {
                AccountDeletePlan.None -> {
                    assertTrue(name, alerts.isEmpty() && confirms.isEmpty())
                    assertEquals(name, list.map(::json), expected)
                }
                is AccountDeletePlan.Locked -> {
                    assertEquals(name, listOf(plan.message), alerts)
                    assertEquals(name, list.map(::json), expected)
                }
                is AccountDeletePlan.Deactivate -> {
                    assertEquals(name, listOf(plan.message), confirms)
                    val changed = AccountWriteRules.deactivate(recs, plan.positions)
                    val result = list.map { a -> changed.firstOrNull { it.position == a.position }?.let { json(AccountRecordMapper.account(it, a.position, key, a, AccountWriteRules.DEACTIVATE_KEYS)) } ?: json(a) }
                    assertEquals(name, expected, if (confirm) result else list.map(::json))
                }
                is AccountDeletePlan.Delete -> {
                    assertEquals(name, listOf(plan.message), confirms)
                    val result = list.filter { it.position !in plan.positions }.map(::json)
                    assertEquals(name, expected, if (confirm) result else list.map(::json))
                    if (confirm) assertEquals(name, listOf("hesabno:account-deleted"), c["events"]!!.jsonArray.map { text(it) })
                }
            }
        }
    }

    @Test
    fun pickerSavesAppendWithToastAndOpenTheParent() {
        val list = accounts(base)
        for (c in fixture["pickerSaves"]!!.jsonArray.map { it.jsonObject }) {
            val record = AccountRecordMapper.record(AccountJsonMapper.fromJson(c["record"]!!.jsonObject, 0, key))
            // `Oe`: جایگزینی اولین هم‌شناسه (`Se[Le] = L`، کل قلم) یا افزودن به انتها.
            val index = list.indexOfFirst { AccountRecordMapper.record(it).id == record.id }
            val result = if (index < 0) list.map(::json) + json(record) else list.mapIndexed { i, a -> if (i == index) json(record) else json(a) }
            assertEquals(text(c["name"]), c["result"]!!.jsonArray.map { it.jsonObject }, result)
            assertEquals(listOf(AccountWriteRules.pickerSavedToast(record.name)), c["toasts"]!!.jsonArray.map { text(it) })
            assertEquals(c["expanded"]!!.jsonArray.map { id(it) }, AccountWriteRules.expandAfterSave(emptyList(), record))
            assertEquals(text(c["groupAfter"]), record.group)
        }
    }

    // ---------- Native روی مخزن واقعی با DAO درون‌حافظه ----------

    /** DAO درون‌حافظه با همان معنای کوئری‌های [AccountWriteDao]. */
    class FakeAccountWriteDao(initial: List<AccountEntity>, private val used: List<String> = emptyList()) : AccountWriteDao {
        val rows: MutableList<AccountEntity> = initial.toMutableList()
        private var nextRow = 10_000L
        override suspend fun getBySource(sourceKey: String) = rows.filter { it.sourceKey == sourceKey }.sortedBy { it.position }
        override suspend fun getAt(sourceKey: String, position: Int) = rows.firstOrNull { it.sourceKey == sourceKey && it.position == position }
        override suspend fun countBySource(sourceKey: String) = rows.count { it.sourceKey == sourceKey }
        override suspend fun insert(item: AccountEntity) { rows += item.copy(rowId = if (item.rowId == 0L) nextRow++ else item.rowId) }
        override suspend fun insertAll(items: List<AccountEntity>) { items.forEach { insert(it) } }
        override suspend fun update(item: AccountEntity) {
            val i = rows.indexOfFirst { it.rowId == item.rowId }
            if (i >= 0) rows[i] = item
        }
        override suspend fun deleteBySource(sourceKey: String) { rows.removeAll { it.sourceKey == sourceKey } }
        override suspend fun usedNames(): List<String> = used
    }

    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    private fun dao(used: List<String> = emptyList(), extra: List<AccountEntity> = emptyList()) =
        FakeAccountWriteDao(accounts(base).mapIndexed { i, a -> a.toEntity().copy(rowId = i + 1L) } + extra, used)

    private fun names(dao: FakeAccountWriteDao): List<String?> = runBlocking { dao.getBySource(key) }.map { it.name }

    @Test
    fun b71PinActivateAndDeleteTouchOnlyTheTappedDuplicate() = runBlocking {
        val dao = dao()
        val use = EditAccountsUseCase(AccountWriteRepositoryImpl(dao, DirectRunner, kotlinx.coroutines.Dispatchers.Unconfined), { 1000L })
        // «علی رضایی» (۱۱) و «علی رضایی تکراری» (۱۴) هر دو id 40 دارند.
        assertEquals(AccountPinOutcome.PINNED, use.togglePin(11))
        var rows = dao.getBySource(key)
        assertEquals(true, rows[11].pinned)
        assertEquals(false, rows[14].pinned)
        use.toggleActive(14)
        rows = dao.getBySource(key)
        assertEquals(true, rows[11].active)
        assertEquals(false, rows[14].active)
        val plan = use.deletePlan(14)
        assertTrue(plan is AccountDeletePlan.Delete)
        assertEquals(listOf(14), (plan as AccountDeletePlan.Delete).positions)
        val undo = use.delete(plan)
        assertEquals(14, names(dao).size)
        assertTrue("علی رضایی" in names(dao))
        // B74: «برگرداندن» سر جای اصلی (WebView به انتها می‌افزود).
        use.undo(undo)
        assertEquals("علی رضایی تکراری", dao.getBySource(key)[14].name)
        assertEquals(15, names(dao).size)
    }

    @Test
    fun deleteRestoresMiddleGroupAtItsPlaceAndKeepsUnknownKeys() = runBlocking {
        val dao = dao()
        val use = EditAccountsUseCase(AccountWriteRepositoryImpl(dao, DirectRunner, kotlinx.coroutines.Dispatchers.Unconfined), { 1000L })
        val before = dao.getBySource(key).map { AccountJsonMapper.toJson(it.toDomain()) }
        val plan = use.deletePlan(4) as AccountDeletePlan.Delete
        assertEquals(listOf(4, 5, 6), plan.positions)
        val undo = use.delete(plan)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11), dao.getBySource(key).map { it.position })
        use.undo(undo)
        assertEquals(before, dao.getBySource(key).map { AccountJsonMapper.toJson(it.toDomain()) })
    }

    @Test
    fun b72UsedNamesIncludeFeeAndCompoundLegsSoTheAccountIsDeactivated() = runBlocking {
        // «تست فرزند» فقط کارمزد یا ردیف مرکب است: WebView (`usedAccountNames`) آن را حذف می‌کرد؛ Native غیرفعال می‌کند.
        val dao = dao(used = listOf("تست فرزند"))
        val use = EditAccountsUseCase(AccountWriteRepositoryImpl(dao, DirectRunner, kotlinx.coroutines.Dispatchers.Unconfined), { 1000L })
        val plan = use.deletePlan(4)
        assertTrue(plan is AccountDeletePlan.Deactivate)
        use.deactivate(plan as AccountDeletePlan.Deactivate)
        val rows = dao.getBySource(key)
        assertEquals(listOf(false, false, false), listOf(rows[4].active, rows[5].active, rows[6].active).map { it == true })
        assertEquals(15, rows.size)
    }

    @Test
    fun lockedAndSystemAccountsAreNeverDeleted() = runBlocking {
        val dao = dao()
        val use = EditAccountsUseCase(AccountWriteRepositoryImpl(dao, DirectRunner, kotlinx.coroutines.Dispatchers.Unconfined), { 1000L })
        assertTrue(use.deletePlan(0) is AccountDeletePlan.Locked)
        assertTrue(use.deletePlan(10) is AccountDeletePlan.Locked)
        assertEquals(AccountDeletePlan.None, use.deletePlan(13))
    }

    @Test
    fun saveAppendsNewAndEditsInPlaceKeepingUnknownKeys() = runBlocking {
        val dao = dao()
        val use = EditAccountsUseCase(AccountWriteRepositoryImpl(dao, DirectRunner, kotlinx.coroutines.Dispatchers.Unconfined), { 9000L })
        val draft = use.newDraft("expense", 0, picker = false)
        assertEquals("50110", draft.code)
        assertEquals(LegacyId("1", true), draft.parentId)
        val (_, record) = AccountFormRules.submit(AccountFormRules.name(AccountFormRules.open(draft, false, true, true), "شیرینی"))
        assertEquals(15, use.save(record!!, null))
        assertEquals("شیرینی", dao.getBySource(key)[15].name)
        // ویرایش «کافه» (۳): کلید ناشناختهٔ `tag` می‌ماند و توضیح خالی کلید را برمی‌دارد.
        val edit = use.recordAt(3)!!
        val form = AccountFormRules.description(AccountFormRules.name(AccountFormRules.open(edit, false, false, true), "کافه و قهوه"), " ")
        val (_, saved) = AccountFormRules.submit(form)
        assertEquals(3, use.save(saved!!, 3))
        val json = AccountJsonMapper.toJson(dao.getBySource(key)[3].toDomain())
        assertEquals("کافه و قهوه", json["name"]!!.jsonPrimitive.content)
        assertEquals("x", json["tag"]!!.jsonPrimitive.content)
        assertFalse(json.containsKey("description"))
    }

    @Test
    fun pinLimitCountsInactivePinnedAccounts() = runBlocking {
        val extra = (0 until 13).map { i ->
            AccountJsonMapper.fromJson(
                LegacyJson.parseToJsonElement("""{"id":${300 + i},"group":"person","code":"1309$i","name":"p$i","parentId":null,"active":${i != 0},"pinned":true}""").jsonObject,
                15 + i, key,
            ).toEntity()
        }
        val dao = dao(extra = extra)
        val use = EditAccountsUseCase(AccountWriteRepositoryImpl(dao, DirectRunner, kotlinx.coroutines.Dispatchers.Unconfined), { 1000L })
        assertEquals(AccountPinOutcome.LIMIT, use.togglePin(2))
        assertEquals(false, dao.getBySource(key)[2].pinned)
        assertEquals(AccountPinOutcome.UNPINNED, use.togglePin(1))
        assertEquals(AccountPinOutcome.PINNED, use.togglePin(2))
    }
}
