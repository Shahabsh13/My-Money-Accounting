package com.maymoney.app.reports

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.ReportsMode
import com.maymoney.app.domain.usecase.cheques.ChequeWriteRules
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.ReportsPreferenceRules
import com.maymoney.app.ui.feature.reports.ReportsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * آزمون تفاضلی ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، C-8b3) در برابر **کد واقعی 067**: `tools/js/native-reports-preferences-fixtures.cjs`
 * صفحهٔ `aq` و گزارش سادهٔ `rq` را بی‌تغییر با اجراکنندهٔ کوچک React اجرا می‌کند و پس از هر لمس کلیدهای `hesabno:reportsMode`،
 * `hesabno:reports_dateFilter` و `hesabno:simpleReports_*` را ثبت می‌کند (`app/src/test/resources/reports/js-reports-preferences-fixtures.json`).
 * این آزمون همان گام‌ها را روی `ReportsViewModel`، `EditReportsPreferencesUseCase` و `ReportsPreferencesWriteRepositoryImpl` واقعی با
 * `stored_values` درون‌حافظه اجرا می‌کند و ذخیره باید برابر باشد.
 *
 * تفاوت ثبت‌شده: حالت ناشناخته (مثلاً «foo») در WebView منوی پیشرفته را بی دکمهٔ فعال نشان می‌دهد (B14) و `rq` سوار نیست؛ Native
 * گزارش ساده را نشان می‌دهد و همان‌جا کلیدهای `simpleReports_*` را می‌نویسد (همان مقدارهایی که WebView با لمس «ساده» می‌نویسد).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportsPreferencesWriteRulesTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/reports/js-reports-preferences-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private val today = JalaliDate(1405, 9, 19)

    private fun storage(after: JsonObject): Map<String, String> = after["storage"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    private fun text(arg: JsonElement?): String = arg!!.jsonPrimitive.content

    private fun step(store: ReportsPreferencesWriteTestStore, vm: ReportsViewModel?, action: String, arg: JsonElement?): ReportsViewModel {
        if (vm == null) {
            assertEquals("the first step opens the page", "open", action)
            return store.viewModel(today)
        }
        when (action) {
            "open" -> vm.open()
            "mode" -> vm.selectMode(if (text(arg) == "advanced") ReportsMode.ADVANCED else ReportsMode.SIMPLE)
            "previous" -> vm.previous()
            "next" -> vm.next()
            "side" -> vm.selectSide(ReportSide.fromRaw(text(arg))!!)
            "chart" -> vm.selectChartMode(ReportChartMode.fromRaw(text(arg))!!)
            "breakdown" -> vm.selectBreakdown(ReportBreakdownView.fromRaw(text(arg))!!)
            "period" -> {
                vm.openSheet()
                vm.selectPeriodType(ReportPeriodType.fromRaw(text(arg))!!)
            }
            "custom" -> {
                val o = arg!!.jsonObject
                vm.openSheet()
                vm.selectPeriodType(ReportPeriodType.CUSTOM)
                when (o["chip"]!!.jsonPrimitive.content) {
                    "yearStart" -> vm.pickerYearStart()
                    "today" -> vm.pickerToday()
                    else -> error("chip")
                }
                vm.pickerConfirm()
                assertEquals(ReportPeriodType.CUSTOM, vm.state.value.periodType)
            }
            else -> error("unknown action $action")
        }
        return vm
    }

    @Test
    fun everyStepStoresWhatTheWebViewStores() {
        val scenarios = fixture["scenarios"]!!.jsonArray.map { it.jsonObject }
        assertTrue(scenarios.size >= 10)
        for (s in scenarios) {
            val name = s["name"]!!.jsonPrimitive.content
            val seed = s["seed"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }
            val store = ReportsPreferencesWriteTestStore(seed)
            val steps = s["steps"]!!.jsonArray.map { it.jsonObject }
            var vm: ReportsViewModel? = null
            steps.forEachIndexed { i, st ->
                val action = st["action"]!!.jsonPrimitive.content
                val arg = st["arg"]?.takeUnless { it is JsonNull }
                vm = step(store, vm, action, arg)
                val after = st["after"]!!.jsonObject
                val webShown = after["simpleShown"]!!.jsonPrimitive.boolean
                val nativeShown = !vm!!.state.value.advanced
                var expected = storage(after)
                if (!webShown && nativeShown) {
                    // B14: حالت ناشناخته؛ Native گزارش ساده را نشان می‌دهد و مقدارهای نرمال‌شدهٔ گام بعدی WebView («ساده») را می‌نویسد.
                    val mode = store.values["hesabno:reportsMode"]
                    assertTrue("$name #$i: only an unknown mode differs ($mode)", mode != "advanced" && mode != "simple")
                    val next = steps.drop(i + 1).map { it["after"]!!.jsonObject }.first { it["simpleShown"]!!.jsonPrimitive.boolean }
                    expected = expected + storage(next).filterKeys { it in ReportPeriodRules.KEYS }
                } else {
                    assertEquals("$name #$i $action: simple report shown", webShown, nativeShown)
                }
                val keys = fixture["keys"]!!.jsonArray.map { it.jsonPrimitive.content }
                assertEquals("$name #$i $action ${arg ?: ""}", expected, store.values.filterKeys { it in keys })
                assertEquals("$name #$i: the page store never writes", 0, store.stored.writes)
            }
        }
    }

    @Test
    fun reopeningWithoutChangesWritesNothingAndWithoutTheUseCaseNothingIsWritten() {
        val store = ReportsPreferencesWriteTestStore(emptyMap())
        val vm = store.viewModel(today)
        val first = store.upserts
        assertEquals("date filter + eight simple-report keys", 9, first)
        vm.open()
        vm.selectSide(ReportSide.EXPENSE)
        assertEquals(first, store.upserts)
        vm.selectMode(ReportsMode.SIMPLE)
        assertEquals("the active button still writes the mode like WebView", first + 1, store.upserts)
        assertEquals("simple", store.values["hesabno:reportsMode"])

        val readOnly = ReportsPreferencesWriteTestStore(mapOf("hesabno:simpleReports_year" to "1404"))
        val vm2 = readOnly.viewModel(today, withWrites = false)
        vm2.next()
        vm2.selectMode(ReportsMode.ADVANCED)
        assertEquals(0, readOnly.upserts)
        assertEquals(mapOf("hesabno:simpleReports_year" to "1404"), readOnly.values)
    }

    @Test
    fun advancedModeNeverWritesTheSimpleReportKeys() {
        val store = ReportsPreferencesWriteTestStore(mapOf("hesabno:reportsMode" to "advanced"))
        val vm = store.viewModel(today)
        vm.next()
        assertEquals(setOf("hesabno:reportsMode", ReportsPreferenceRules.KEY_DATE_FILTER), store.values.keys)
        vm.selectMode(ReportsMode.SIMPLE)
        assertEquals("1405", store.values[ReportPeriodRules.KEY_YEAR])
        assertEquals("monthly", store.values[ReportPeriodRules.KEY_PERIOD_TYPE])
    }

    @Test
    fun dateFilterRule() {
        assertEquals("1405", ReportsPreferenceRules.dateFilter(null))
        assertEquals("1405", ReportsPreferenceRules.dateFilter(""))
        assertEquals("1405", ReportsPreferenceRules.dateFilter("week"))
        for (v in listOf("all", "1405", "month", "quarter")) assertEquals(v, ReportsPreferenceRules.dateFilter(v))
    }

    /**
     * B123: `appDate()` اسکریپت 142 (پیش‌فرض «تاریخ واقعی وصول/پاس» و برچسب «(امروز)») `hesabno:simpleReports_currentDateStr` را بر امروز
     * ترجیح می‌دهد؛ `rq` آن کلید را در هر بار باز شدن گزارش ساده می‌نویسد (روز/هفتهٔ مرورشده یا اولین روز بازدید) ⇒ پیش‌فرض کهنه.
     * Native (C-4 `settlementDefault`) همیشه امروز تهران را می‌گیرد و این کلید را نمی‌خواند.
     */
    @Test
    fun b123SettlementDefaultIgnoresTheReportDate() {
        val bug = fixture["bugs"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content.startsWith("B123") }
        val day = bug["today"]!!.jsonPrimitive.content
        var differs = 0
        for (c in bug["cases"]!!.jsonArray.map { it.jsonObject }) {
            val stored = c["stored"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content
            val web = c["webViewAppDate"]!!.jsonPrimitive.content
            val native = ChequeWriteRules.settlementDefault(day, null, day)
            assertEquals(day, native)
            if (stored != null && ChequeWriteRules.normalizeDate(stored).isNotEmpty()) {
                assertEquals("WebView follows the stored report date", ChequeWriteRules.normalizeDate(stored), web)
                assertNotEquals(native, web)
                differs++
            } else {
                assertEquals(day, web)
            }
        }
        assertEquals(3, differs)
        assertFalse(day.isEmpty())
    }
}
