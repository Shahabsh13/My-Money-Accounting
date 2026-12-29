package com.maymoney.app.fiscal

import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.FiscalYearWriteMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.fiscal.FiscalPeriodWriteRules
import com.maymoney.app.domain.usecase.fiscal.FiscalReopenRules
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * نوشتن‌های «سال مالی و دوره‌ها» (فاز C، C-9 بخش ۱) در برابر **کد واقعی `Lq`** در `067-inline.js`: مولد
 * `tools/js/native-fiscal-write-fixtures.cjs` همان گام‌ها («+»، عنوان، بازهٔ `ul`، یادداشت، «انصراف»/✕، «ثبت دوره مالی»، نوار بستن
 * اتوماتیک و تیک، «بازگشایی») را روی کامپوننت کامل با دفترکل واقعی اجرا و پس از هر گام `hesabno:fiscal_years`، سال فعال، پیام‌ها و
 * پنجره‌ها را ثبت می‌کند (`fiscal/js-fiscal-write-fixtures.json`)؛ این آزمون همان گام‌ها را روی ViewModel + use case + مخزن Room
 * واقعی روی جدول‌های درون‌حافظه ([FiscalYearsWriteTestStore]) اجرا و همه را مقایسه می‌کند. تفاوت‌های عمدی: Native هنگام باز شدن
 * دورهٔ پیش‌فرض را نمی‌نویسد (تصمیم بند ۶) و برای عنوان بی‌رقم ۱۴۰۶ پیش‌نهاد می‌دهد (اصلاح بند ۶).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FiscalYearsWriteRulesTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/fiscal/js-fiscal-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private fun JsonElement?.textOrNull(): String? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

    @Test
    fun everyScenarioMatchesTheRealWebViewCode() {
        val now = fixture["now"]!!.jsonPrimitive.long
        assertEquals(JsonArray(emptyList()), fixture["stubs"])
        for (sc in fixture["scenarios"]!!.jsonArray.map { it.jsonObject }) {
            val name = sc["name"]!!.jsonPrimitive.content
            val seed = sc["seed"]!!.jsonObject
            val st = FiscalYearsWriteTestStore(seed["hesabno:fiscal_years"].textOrNull(), seed["hesabno:active_fiscal_year_id"].textOrNull(), now = now)
            for ((i, step) in sc["steps"]!!.jsonArray.map { it.jsonObject }.withIndex()) {
                val action = step["action"]!!.jsonPrimitive.content
                val arg = step["arg"]!!
                perform(st, action, arg)
                compare("$name#$i:$action", st, step["after"]!!.jsonObject)
            }
        }
    }

    /**
     * B129 (C-9 بخش ۲، تصمیم مالک ۲۰۲۶-۱۲-۲۹): در دادهٔ `main` سال ۱۴۰۴ بسته است ولی سال بعدش ۳۹ سند زنده دارد؛ WebView پنجرهٔ بازگشایی را
     * باز می‌کند (و `Bq` آن ۳۹ سند را پاک می‌کرد)، Native دکمه را غیرفعال و پیام نگهبان را نشان می‌دهد. این واگرایی ثبت‌شده صریح سنجیده می‌شود.
     */
    private val reopenBlocked = mutableSetOf<FiscalYearsWriteTestStore>()

    private fun perform(st: FiscalYearsWriteTestStore, action: String, arg: JsonElement) {
        val vm = st.vm
        val s = vm.state.value
        when (action) {
            "open" -> Unit
            "plus" -> vm.openNewPeriod()
            "title" -> vm.setNewPeriodTitle(arg.jsonPrimitive.content)
            "notes" -> vm.setNewPeriodNotes(arg.jsonPrimitive.content)
            "range" -> {
                vm.openRange()
                assertTrue(vm.state.value.picker != null)
                vm.applyRange(arg.jsonObject["start"]!!.jsonPrimitive.content, arg.jsonObject["end"]!!.jsonPrimitive.content)
            }
            "submit" -> vm.submitNewPeriod()
            "cancel", "close" -> when {
                s.newPeriod != null -> vm.closeNewPeriod()
                s.reopen != null -> vm.closeReopen()
                s.autoClose != null -> vm.closeAutoClose()
                st in reopenBlocked -> reopenBlocked.remove(st) // WebView «انصراف» پنجره‌ای را می‌بندد که Native باز نکرد.
                else -> error("no dialog to close")
            }
            "bar", "detailAutoClose" -> vm.openAutoClose()
            "check" -> vm.setAutoConfirmed(arg.jsonPrimitive.booleanOrNull == true)
            "card" -> vm.selectPeriod(arg.jsonPrimitive.int)
            "reopen" -> {
                val blocked = s.detail?.reopenBlocked
                if (blocked != null) {
                    assertEquals(FiscalReopenRules.successorHasDocuments("سال مالی 1405", 39), blocked)
                    reopenBlocked += st
                }
                vm.openReopen()
            }
            else -> error("unknown action $action")
        }
    }

    private fun compare(label: String, st: FiscalYearsWriteTestStore, after: JsonObject) {
        val s = st.vm.state.value
        // سال‌ها: Native دورهٔ پیش‌فرض `vS` را هنگام باز شدن نمی‌نویسد (بند ۶)؛ پس از نخستین نوشتن هر دو برابرند.
        val js = after["fiscalYears"] as? JsonArray
        if (st.rows.isEmpty()) {
            assertTrue(label, js == null || js.size == 1 && js[0].jsonObject["id"]!!.jsonPrimitive.content.startsWith("fy-14"))
        } else {
            assertEquals(label, js, st.yearsJson())
        }
        assertEquals(label, after["activeId"].textOrNull(), st.values["hesabno:active_fiscal_year_id"])
        val toasts = after["toasts"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(label, toasts.lastOrNull()?.let(TransactionToastUi::clean), s.toast?.text)
        st.vm.consumeToast()
        assertEquals(label, after["newPeriodOpen"]!!.jsonPrimitive.content.toBoolean(), s.newPeriod != null)
        val form = after["newPeriodForm"] as? JsonObject
        if (form != null) {
            val f = s.newPeriod!!
            val expectedTitle = form["title"]!!.jsonPrimitive.content
            // اصلاح بند ۶: عنوان سال فعال بی‌رقم ⇒ ۱۴۰۶ به‌جای «سال مالی 1».
            if (expectedTitle == "سال مالی 1") {
                assertEquals(label, "سال مالی 1406", f.title)
                assertEquals(label, listOf("1406/01/01", "1406/12/29"), listOf(f.startDate, f.endDate))
            } else {
                assertEquals(label, expectedTitle, f.title)
                assertEquals(label, form["range"]!!.jsonArray.map { it.jsonPrimitive.content }, listOf(f.startDate, f.endDate))
            }
            assertEquals(label, form["invalid"]!!.jsonPrimitive.content.toBoolean(), f.invalid)
            assertEquals(label, form["notes"].textOrNull(), f.notes)
        }
        assertEquals(label, after["autoCloseOpen"]!!.jsonPrimitive.content.toBoolean(), s.autoClose != null)
        after["autoCloseConfirmEnabled"].textOrNull()?.let { assertEquals(label, it.toBoolean(), s.autoClose!!.confirmed) }
        if (st in reopenBlocked) {
            // WebView: پنجرهٔ «بازگشایی سال مالی بسته‌شده» باز است؛ Native (B129): بی پنجره.
            assertEquals(label, true, after["reopenOpen"]!!.jsonPrimitive.content.toBoolean())
            assertEquals(label, "سال مالی 1404", after["reopenTitle"].textOrNull())
            assertNull(label, s.reopen)
        } else {
            assertEquals(label, after["reopenOpen"]!!.jsonPrimitive.content.toBoolean(), s.reopen != null)
            assertEquals(label, after["reopenTitle"].textOrNull(), s.reopen?.title)
        }
    }

    @Test
    fun autoCloseDialogShowsTheActiveYearPreview() {
        val st = FiscalYearsWriteTestStore(seedYears(), "fy-1405")
        st.vm.openAutoClose()
        val ui = st.vm.state.value.autoClose!!
        assertEquals("سال مالی 1405", ui.yearTitle)
        // C-9 بخش ۲ (B131/B133/B134): پیش‌نمایش Native همان ارقامی است که بسته می‌شود؛ WebView «+۱۵۵،۰۲۳،۰۰۰ ریال» و «۱۲ حساب»
        // (`FiscalYearPageRulesTest.c9NativeClosingPreviewUsesOwnSignedBalancesOfEveryTemporaryAccount`، `FiscalCloseRulesTest`).
        assertEquals("+۱۵۵,۶۴۳,۰۰۰ ریال", ui.netText)
        assertEquals("۱۳ حساب", ui.temporaryText)
        assertEquals("۸ حساب", ui.permanentText)
        assertEquals("سال مالی 1406", ui.newYearTitle)
        // باز کردن پنجره هیچ نمی‌نویسد (بی تیک دکمهٔ نهایی کاری نمی‌کند).
        st.vm.confirmAutoClose()
        assertEquals(0, st.writes)
    }

    @Test
    fun lossIsShownSignedInsteadOfAnEmptyAmount() {
        val st = FiscalYearsWriteTestStore(null, null, scenario = "loss")
        st.vm.openAutoClose()
        val ui = st.vm.state.value.autoClose!!
        assertTrue(ui.netText, ui.netText.startsWith("-") && ui.netText.endsWith(" ریال") && ui.netText.length > " ریال".length + 1)
        assertEquals(false, ui.netPositive)
    }

    @Test
    fun withoutTheUseCaseSubmittingWritesNothing() {
        val st = FiscalYearsWriteTestStore(seedYears(), "fy-1405", withEdit = false)
        st.vm.openNewPeriod()
        st.vm.submitNewPeriod()
        assertEquals(0, st.writes)
        assertEquals(5, st.rows.size)
    }

    @Test
    fun sampleYearIsDroppedLikeScript059AndNotesGoToExtraJson() {
        val sample = """{"id":"fy-1404","title":"سال مالی 1404","startDate":"1404/01/01","endDate":"1404/12/29","isClosed":true,"status":"closed","closedBy":"auto","closingDocNumber":142,"summary":{"totalIncome":185000000,"totalExpense":112000000,"netProfitLoss":73000000},"archivedTransactions":[{"id":991},{"id":992},{"id":993}]}"""
        val st = FiscalYearsWriteTestStore("""[{"id":"fy-1405","title":"سال مالی 1405","startDate":"1405/01/01","endDate":"1405/12/29","isClosed":false,"status":"active"},$sample]""", "fy-1405")
        assertTrue(FiscalYearPageMapper.record(com.maymoney.app.data.mapper.FiscalYearJsonMapper.fromJson(LegacyJson.parseToJsonElement(sample).jsonObject, 1)).isSample)
        st.vm.openNewPeriod()
        st.vm.setNewPeriodNotes(" یادداشت ")
        st.vm.submitNewPeriod()
        val years = st.yearsJson()
        assertEquals(listOf("fy-1767000000000", "fy-1405"), years.map { it.jsonObject["id"]!!.jsonPrimitive.content })
        assertEquals("یادداشت", years[0].jsonObject["closingNotes"]!!.jsonPrimitive.content)
        assertEquals(listOf(0, 1), st.rows.map { it.position })
        assertEquals("دوره مالی جدید «سال مالی 1406» ایجاد شد", st.vm.state.value.toast!!.text)
    }

    @Test
    fun writeMapperReplacesALegacyNonStringStatusAndKeepsOtherExtraKeys() {
        val year = FiscalYear(
            position = 3, id = LegacyId("fy-x", false), title = "x", startDate = null, endDate = null, isClosed = null, status = "closed",
            previousFiscalYearId = null, closedBy = null, closingDocNumber = null, summaryJson = null, archivedTransactionsJson = null,
            extraJson = """{"status":5,"closedAt":"1404/12/29 23:59"}""",
        )
        val e = FiscalYearWriteMapper.entity(year, 1)
        assertEquals(1, e.position)
        assertEquals("""{"closedAt":"1404/12/29 23:59"}""", e.extraJson)
        assertNull(FiscalYearWriteMapper.entity(year.copy(extraJson = null), 0).extraJson)
        assertEquals("""{"closingNotes":"n"}""", FiscalYearWriteMapper.entity(year.copy(extraJson = null), 0, "n").extraJson)
    }

    @Test
    fun blankTitleUsesJavaScriptTrim() {
        assertTrue(FiscalPeriodWriteRules.isBlankTitle(" \u00A0\uFEFF\n"))
        assertEquals(false, FiscalPeriodWriteRules.isBlankTitle(" ۱ "))
    }

    private fun seedYears(): String {
        val main = LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/fiscal/fiscal-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject["scenarios"]!!.jsonObject["main"]!!.jsonObject
        return main["fiscalYears"].toString()
    }
}
