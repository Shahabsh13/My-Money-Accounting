package com.maymoney.app.homewidgets

import com.maymoney.app.data.mapper.HomeWidgetsMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.HomeWidgetsView
import com.maymoney.app.domain.usecase.home.HomeWidgetSettingsRules
import com.maymoney.app.ui.feature.homewidgets.HomeWidgetsOrigin
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * آزمون تفاضلی «تنظیمات صفحه اول»، «حذف» منوی «…» خانه و دکمهٔ تم (فاز C، C-8b) در برابر **کد واقعی 067/095**:
 * `tools/js/native-home-widgets-fixtures.cjs` پنجرهٔ `jk` (با `cl`/`dl`/`iN`) را از هر دو ورودی (`ke`/`Ce` صفحهٔ تنظیمات و `K`/`re`
 * خانه)، `ce` خانه و `N` ریشه را بی‌تغییر با رندرکنندهٔ کوچک اجرا می‌کند و پس از هر گام ردیف‌ها، پیام‌ها و کلیدهای ذخیره را ثبت
 * می‌کند (`app/src/test/resources/home/js-home-widgets-fixtures.json`). این آزمون همان گام‌ها را روی `HomeWidgetsViewModel`،
 * `EditHomeDisplayUseCase` و `HomeDisplayWriteRepositoryImpl` واقعی با `stored_values` درون‌حافظه اجرا می‌کند.
 *
 * تفاوت‌های ثبت‌شده: شمار «سایر ویجت‌ها» و متن «تمام ویجت‌ها فعال‌اند» فقط از ردیف‌های فهرست‌شده (B120؛ WebView سه ویجت ثابت پنهان را
 * می‌شمارد)؛ از چند پیام پشت‌سرهم WebView فقط آخری دیده می‌شود و Native همان را نشان می‌دهد (پیام سراسری بی «✓» پایانی مثل
 * `__hesabnoToast`). B120/B121 هر کدام جدا سنجیده می‌شوند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeWidgetsWriteRulesTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/home/js-home-widgets-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private fun group(name: String) = fixture[name]!!.jsonArray.map { it.jsonObject }

    private fun scenario(group: String, name: String) = group(group).first { it["name"]!!.jsonPrimitive.content == name }

    private fun seed(s: JsonObject): Map<String, String> = s["seed"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    private class Run(val store: HomeWidgetsWriteTestStore) {
        /** پیام‌های دیده‌شده پس از گام: (متن، "global"/"home"). */
        fun takeToasts(extra: Pair<String, String>?): List<Pair<String, String>> {
            val out = mutableListOf<Pair<String, String>>()
            val st = store.vm.state.value
            st.toast?.let { out += it.text to "global" }
            st.homeToast?.let { out += it.text to "home" }
            extra?.let { out += it }
            store.vm.consumeToast()
            return out
        }
    }

    /** یک گام؛ پیامی که خود گام (بیرون از ViewModel) برمی‌گرداند. */
    private fun step(r: Run, name: String, arg: JsonElement?): Pair<String, String>? {
        val vm = r.store.vm
        val text = (arg as? JsonPrimitive)?.takeIf { it.isString }?.content
        when (name) {
            "openSettings" -> vm.open(HomeWidgetsOrigin.SETTINGS)
            "openHome" -> vm.open(HomeWidgetsOrigin.HOME)
            "up" -> vm.up(text!!)
            "down" -> vm.down(text!!)
            "remove" -> vm.remove(text!!)
            "add" -> vm.add(text!!)
            "drag", "touchDrag" -> {
                val (from, to) = arg!!.jsonArray.map { it.jsonPrimitive.content }
                vm.dragStart(from)
                vm.dragOver(to)
                vm.dragEnd()
            }
            "reset" -> vm.reset()
            "save" -> vm.save()
            "close" -> vm.close()
            "removeFromHome" -> return runBlocking { r.store.edit.removeWidget(text!!) } to "home"
            "toggleTheme" -> return runBlocking { r.store.edit.toggleTheme().second }.let { TransactionToastUi.clean(it) } to "global"
            else -> error("unknown step $name")
        }
        return null
    }

    /** نمای مورد انتظار Native از `dialog()` مولد: ردیف‌های پنهان 095 کنار می‌روند و شمار/متن خالی از ردیف‌های دیدنی (B120). */
    private fun expectedView(d: JsonObject): JsonObject {
        val active = d["active"]!!.jsonArray.map { it.jsonObject }
        val inactive = d["inactive"]!!.jsonArray.map { it.jsonObject }
        assertTrue("exact scenarios have no hidden active rows", active.none { it["hidden"]!!.jsonPrimitive.boolean })
        val visibleInactive = inactive.filterNot { it["hidden"]!!.jsonPrimitive.boolean }
        val row = { o: JsonObject, withNumber: Boolean ->
            val m = linkedMapOf<String, JsonElement>("key" to o["key"]!!, "label" to o["label"]!!, "desc" to o["desc"]!!)
            if (withNumber) {
                m["number"] = o["number"]!!
                m["upDisabled"] = o["upDisabled"]!!
                m["downDisabled"] = o["downDisabled"]!!
            }
            JsonObject(m)
        }
        return JsonObject(
            linkedMapOf(
                "activeCount" to d["activeCount"]!!,
                "inactiveCount" to JsonPrimitive(fa(visibleInactive.size)),
                "active" to JsonArray(active.map { row(it, true) }),
                "inactive" to JsonArray(visibleInactive.map { row(it, false) }),
                "activeEmpty" to (if (active.isEmpty()) JsonPrimitive(HomeWidgetSettingsRules.ACTIVE_EMPTY) else JsonNull),
                "inactiveEmpty" to (if (visibleInactive.isEmpty()) JsonPrimitive(HomeWidgetSettingsRules.INACTIVE_EMPTY) else JsonNull),
            ),
        )
    }

    private fun nativeView(v: HomeWidgetsView): JsonObject {
        val row = { r: com.maymoney.app.domain.model.HomeWidgetRow, withNumber: Boolean ->
            val m = linkedMapOf<String, JsonElement>("key" to JsonPrimitive(r.key), "label" to JsonPrimitive(r.label), "desc" to JsonPrimitive(r.desc))
            if (withNumber) {
                m["number"] = JsonPrimitive(r.number)
                m["upDisabled"] = JsonPrimitive(!r.upEnabled)
                m["downDisabled"] = JsonPrimitive(!r.downEnabled)
            }
            JsonObject(m)
        }
        return JsonObject(
            linkedMapOf(
                "activeCount" to JsonPrimitive(v.activeCount),
                "inactiveCount" to JsonPrimitive(v.inactiveCount),
                "active" to JsonArray(v.active.map { row(it, true) }),
                "inactive" to JsonArray(v.inactive.map { row(it, false) }),
                "activeEmpty" to (v.activeEmpty?.let { JsonPrimitive(it) } ?: JsonNull),
                "inactiveEmpty" to (v.inactiveEmpty?.let { JsonPrimitive(it) } ?: JsonNull),
            ),
        )
    }

    private fun fa(n: Int) = n.toString().map { "۰۱۲۳۴۵۶۷۸۹"[it - '0'] }.joinToString("")

    private fun parsed(raw: String?): JsonElement = raw?.let { LegacyJson.parseToJsonElement(it) } ?: JsonNull

    private fun runScenario(s: JsonObject) {
        val name = s["name"]!!.jsonPrimitive.content
        val r = Run(HomeWidgetsWriteTestStore(seed(s)))
        s["steps"]!!.jsonArray.forEachIndexed { i, el ->
            val st = el.jsonObject
            val stepName = st["step"]!!.jsonPrimitive.content
            val extra = step(r, stepName, st["arg"])
            val after = st["after"]!!.jsonObject
            val where = "$name step $i $stepName"
            // پنجره.
            val d = after["dialog"]
            val ui = r.store.vm.state.value.dialog
            if (d == null || d is JsonNull) {
                assertNull("$where: dialog closed", ui)
            } else {
                assertEquals("$where: dialog", expectedView(d.jsonObject), nativeView(ui!!.view))
            }
            // پیام: فقط آخری دیده می‌شود.
            val toasts = after["toasts"]!!.jsonArray.map { it.jsonObject }
            val got = r.takeToasts(extra)
            if (toasts.isEmpty()) {
                assertTrue("$where: no toast, got $got", got.isEmpty())
            } else {
                val lastToast = toasts.last()
                val scope = lastToast["scope"]!!.jsonPrimitive.content
                val textWv = lastToast["text"]!!.jsonPrimitive.content
                val expected = (if (scope == "global") TransactionToastUi.clean(textWv) else textWv) to scope
                assertEquals("$where: toast", listOf(expected), got)
            }
            // ذخیره.
            val storage = after["storage"]!!.jsonObject
            assertEquals("$where: homeWidgets", parsed(storage["hesabno:homeWidgets"]?.jsonPrimitive?.content), parsed(r.store.values["hesabno:homeWidgets"]))
            assertEquals("$where: theme", storage["hesabno:theme"]?.jsonPrimitive?.content, r.store.values["hesabno:theme"])
        }
    }

    @Test
    fun scenariosMatchTheRealWebViewCode() {
        val all = group("scenarios")
        assertTrue(all.size >= 9)
        all.forEach { runScenario(it) }
    }

    @Test
    fun orderLabelsAndFixedKeysMatchWebView() {
        assertEquals(fixture["cl"]!!.jsonArray.map { it.jsonPrimitive.content }, HomeWidgetSettingsRules.ORDER)
        val iN = fixture["iN"]!!.jsonObject
        assertEquals(iN.keys.toList(), HomeWidgetSettingsRules.LABELS.keys.toList())
        iN.forEach { (k, v) ->
            assertEquals(k, v.jsonObject["label"]!!.jsonPrimitive.content, HomeWidgetSettingsRules.LABELS.getValue(k).label)
            assertEquals(k, v.jsonObject["desc"]!!.jsonPrimitive.content, HomeWidgetSettingsRules.LABELS.getValue(k).desc)
        }
        assertEquals(fixture["fixed"]!!.jsonObject["keys"]!!.jsonArray.map { it.jsonPrimitive.content }.toSet(), HomeWidgetSettingsRules.FIXED)
        // `dl`: همهٔ کلیدها true و order = cl (جز سه ویجت ثابت که Native false می‌گیرد، B120).
        val dl = fixture["dl"]!!.jsonObject
        val defaults = LegacyJson.parseToJsonElement(HomeWidgetsMapper.write(HomeWidgetSettingsRules.defaults())).jsonObject
        assertEquals(dl.keys, defaults.keys)
        dl.forEach { (k, v) ->
            val expected = if (k in HomeWidgetSettingsRules.FIXED) JsonPrimitive(false) else v
            assertEquals(k, expected, defaults[k])
        }
    }

    private fun stored(r: Run): JsonObject = LegacyJson.parseToJsonElement(r.store.values.getValue("hesabno:homeWidgets")).jsonObject

    private fun wvStored(after: JsonObject): JsonObject =
        LegacyJson.parseToJsonElement(after["storage"]!!.jsonObject["hesabno:homeWidgets"]!!.jsonPrimitive.content).jsonObject

    private fun steps(s: JsonObject) = s["steps"]!!.jsonArray.map { it.jsonObject }

    private fun keys(list: JsonArray) = list.map { it.jsonObject["key"]!!.jsonPrimitive.content }

    @Test
    fun b120FixedWidgetsAreNeverListedCountedOrTurnedOn() {
        val s = scenario("bugs", "B120-fixed-widgets-counted")
        val wv = steps(s)
        // WebView: «پیش‌فرض» سه ویجت ثابت را فعال (پنهان) می‌کند؛ شمار ۱۲ و شماره‌ها ۱، ۴، ۵…
        val wvReset = wv[1]["after"]!!.jsonObject["dialog"]!!.jsonObject
        assertEquals("۱۲", wvReset["activeCount"]!!.jsonPrimitive.content)
        assertEquals(3, wvReset["active"]!!.jsonArray.count { it.jsonObject["hidden"]!!.jsonPrimitive.boolean })
        assertTrue(wvStored(wv[3]["after"]!!.jsonObject)["payamBank"]!!.jsonPrimitive.boolean)

        val r = Run(HomeWidgetsWriteTestStore(seed(s)))
        val vm = r.store.vm
        vm.open(HomeWidgetsOrigin.SETTINGS)
        assertEquals("۰", vm.state.value.dialog!!.view.inactiveCount)
        assertEquals(HomeWidgetSettingsRules.INACTIVE_EMPTY, vm.state.value.dialog!!.view.inactiveEmpty)
        vm.reset()
        val view = vm.state.value.dialog!!.view
        assertEquals("۹", view.activeCount)
        assertEquals(HomeWidgetSettingsRules.ORDER.filter { it !in HomeWidgetSettingsRules.FIXED }, view.active.map { it.key })
        assertEquals((1..9).map { fa(it) }, view.active.map { it.number })
        assertTrue(view.inactive.isEmpty())
        vm.remove("todayExpenses")
        vm.save()
        val out = stored(r)
        HomeWidgetSettingsRules.FIXED.forEach { assertFalse(it, out[it]!!.jsonPrimitive.boolean) }
        assertFalse(out["todayExpenses"]!!.jsonPrimitive.boolean)
        assertFalse(out["todayIncomes"]!!.jsonPrimitive.boolean)
        assertEquals("todayExpenses", out["order"]!!.jsonArray.last().jsonPrimitive.content)
    }

    @Test
    fun b120WithoutStoredValueOrBrokenJsonAndHomeRemoval() {
        // بی مقدار ذخیره‌شده: WebView ۱۲ فعال (سه پنهان)؛ Native ۹.
        val fresh = scenario("bugs", "B120-no-stored-value")
        assertEquals("۱۲", steps(fresh)[0]["after"]!!.jsonObject["dialog"]!!.jsonObject["activeCount"]!!.jsonPrimitive.content)
        val r1 = Run(HomeWidgetsWriteTestStore(seed(fresh)))
        r1.store.vm.open(HomeWidgetsOrigin.SETTINGS)
        assertEquals("۹", r1.store.vm.state.value.dialog!!.view.activeCount)
        r1.store.vm.remove("recentTransactions")
        r1.store.vm.save()
        HomeWidgetSettingsRules.FIXED.forEach { assertFalse(it, stored(r1)[it]!!.jsonPrimitive.boolean) }
        assertFalse(stored(r1)["recentTransactions"]!!.jsonPrimitive.boolean)

        // ذخیرهٔ خراب: «پایین» ردیف اول WebView با پیامبانک پنهان جابه‌جا می‌شود (ترتیب دیدنی همان)؛ Native ردیف بعدی دیدنی.
        val broken = scenario("bugs", "B120-broken-json")
        val wvDown = steps(broken)[1]["after"]!!.jsonObject["dialog"]!!.jsonObject["active"]!!.jsonArray
        assertEquals("payamBank", keys(wvDown).first())
        val r2 = Run(HomeWidgetsWriteTestStore(seed(broken)))
        r2.store.vm.open(HomeWidgetsOrigin.SETTINGS)
        r2.store.vm.down("receivablesPayables")
        assertEquals(listOf("todayExpenses", "receivablesPayables"), r2.store.vm.state.value.dialog!!.view.active.take(2).map { it.key })

        // «حذف» منوی خانه بی مقدار ذخیره‌شده: WebView سه ویجت ثابت را true می‌نویسد؛ Native false.
        val home = scenario("bugs", "B120-home-remove-fresh")
        assertTrue(wvStored(steps(home)[0]["after"]!!.jsonObject)["checksCard"]!!.jsonPrimitive.boolean)
        val r3 = Run(HomeWidgetsWriteTestStore(seed(home)))
        assertEquals(HomeWidgetSettingsRules.TOAST_REMOVED, runBlocking { r3.store.edit.removeWidget("banksCard") })
        val out = stored(r3)
        assertFalse(out["banksCard"]!!.jsonPrimitive.boolean)
        HomeWidgetSettingsRules.FIXED.forEach { assertFalse(it, out[it]!!.jsonPrimitive.boolean) }
        // بقیه همان نوشتهٔ WebView.
        val wv = wvStored(steps(home)[0]["after"]!!.jsonObject)
        wv.keys.filter { it !in HomeWidgetSettingsRules.FIXED }.forEach { assertEquals(it, wv[it], out[it]) }
    }

    @Test
    fun b121UnknownAndRemovedKeysAreNotListed() {
        val s = scenario("bugs", "B121-unknown-keys-listed")
        val wv = steps(s)
        val wvActive = keys(wv[0]["after"]!!.jsonObject["dialog"]!!.jsonObject["active"]!!.jsonArray)
        assertTrue(wvActive.containsAll(listOf("chartTrend", "todayIncomes")))
        assertTrue(keys(wv[0]["after"]!!.jsonObject["dialog"]!!.jsonObject["inactive"]!!.jsonArray).contains("legacyWidget"))
        assertTrue(wvStored(wv[1]["after"]!!.jsonObject).containsKey("chartTrend"))

        val r = Run(HomeWidgetsWriteTestStore(seed(s)))
        val vm = r.store.vm
        vm.open(HomeWidgetsOrigin.HOME)
        val view = vm.state.value.dialog!!.view
        val listed = view.active.map { it.key } + view.inactive.map { it.key }
        assertTrue(listed.none { it == "chartTrend" || it == "todayIncomes" || it == "legacyWidget" })
        assertEquals(wvActive.filter { it != "chartTrend" && it != "todayIncomes" }, view.active.map { it.key })
        // «پایین» ردیف اول با ردیف دیدنی بعدی جابه‌جا می‌شود، نه با todayIncomes نامرئی.
        vm.down("receivablesPayables")
        assertEquals(listOf("todayExpenses", "receivablesPayables"), vm.state.value.dialog!!.view.active.take(2).map { it.key })
        vm.save()
        val out = stored(r)
        assertFalse(out.containsKey("chartTrend"))
        assertFalse(out["order"]!!.jsonArray.any { it.jsonPrimitive.content == "chartTrend" })
        // کلید ناشناخته در ترتیب می‌ماند (پشت ردیف‌های فهرست‌شده).
        assertTrue(out["order"]!!.jsonArray.any { it.jsonPrimitive.content == "legacyWidget" })
        assertEquals("home", r.takeToasts(null).single().second)
    }

    @Test
    fun closeAndCurrencyAreNeverWritten() {
        val r = Run(HomeWidgetsWriteTestStore(mapOf("hesabno:homeWidgets" to "{\"chartDonut\":false}")))
        val vm = r.store.vm
        vm.open(HomeWidgetsOrigin.SETTINGS)
        vm.remove("shortcuts")
        vm.reset()
        vm.close()
        assertEquals(0, r.store.upserts)
        assertNull(vm.state.value.dialog)
        assertFalse(r.store.values.containsKey(HomeWidgetsWriteTestStore.CURRENCY))
        // «پیش‌فرض» پیام دارد ولی چیزی نمی‌نویسد.
        assertEquals(HomeWidgetSettingsRules.TOAST_RESET, r.takeToasts(null).single().first)
    }

    @Test
    fun mapperKeepsUnknownValuesAndRejectsNonObjects() {
        listOf(null, "", "{oops", "[1,2]", "5", "null").forEach { assertNull(it, HomeWidgetsMapper.parse(it)) }
        val raw = "{\"chartDonut\":0,\"extra\":{\"a\":[1,\"x\"]},\"order\":[\"chartDonut\",5,\"shortcuts\"],\"note\":\"\"}"
        val d = HomeWidgetsMapper.parse(raw)!!
        assertEquals(listOf("chartDonut", "shortcuts"), d.order)
        assertFalse(HomeWidgetSettingsRules.truthy(d, "chartDonut"))
        assertFalse(HomeWidgetSettingsRules.truthy(d, "note"))
        assertTrue(HomeWidgetSettingsRules.truthy(d, "extra"))
        val out = LegacyJson.parseToJsonElement(HomeWidgetsMapper.write(d)).jsonObject
        assertEquals(LegacyJson.parseToJsonElement("{\"a\":[1,\"x\"]}"), out["extra"])
        assertEquals(JsonPrimitive(0), out["chartDonut"])
    }
}
