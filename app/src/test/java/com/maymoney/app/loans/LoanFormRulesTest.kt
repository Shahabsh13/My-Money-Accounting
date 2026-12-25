package com.maymoney.app.loans

import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.LoanWriteMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LoanFormDraft
import com.maymoney.app.domain.model.LoanFormResult
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.model.LoanWritePlan
import com.maymoney.app.domain.model.LoanWriteSnapshot
import com.maymoney.app.domain.usecase.loans.LoanFormRules
import com.maymoney.app.domain.usecase.transactions.TransactionDateLimitRules
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * فرم افزودن/ویرایش وام یا خرید اقساطی (فاز C، برش C-5b) در برابر **کد واقعی WebView**: fixture `js-loan-form-fixtures.json`
 * (`tools/js/native-loan-form-fixtures.cjs`) که کامپوننت `_q` را با اجراکنندهٔ کوچک React اجرا می‌کند و با کنش‌های `yt`/`gt` صفحهٔ
 * `Sq` و `onAddTransaction` لایهٔ `wrapPaymentJsx` ذخیره می‌کند. Native همان گام‌ها را با [LoanFormRules] بازپخش می‌کند؛ مقدارهای فرم پس از
 * باز شدن و پس از هر ارسال (ورودی‌ها، تاریخ‌ها، کلیدها، حساب‌ها، کارت خلاصه، خطا، حلقه‌های نامعتبر) و آرایه‌های وام/اقساط/اسناد پس از
 * ذخیره باید برابر باشند. اصلاح‌های فقط Native B93/B94/B96 آزمون صریح دارند (رفتار WebView هم سنجیده می‌شود).
 */
class LoanFormRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/loans/js-loan-form-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val today get() = fixture["today"]!!.jsonPrimitive.content
    private val fiscalEnd get() = fixture["fiscalEnd"]!!.jsonPrimitive.content
    private val loanId get() = fixture["loanId"]!!.jsonPrimitive.long
    private val idStart get() = fixture["idStart"]!!.jsonPrimitive.long

    private fun snapshot(data: JsonObject) = LoanWriteSnapshot(
        loans = data["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i) },
        installments = data["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i) },
        documents = data["transactions"]!!.jsonArray.mapIndexed { i, o -> LoanWriteMapper.ref(TransactionJsonMapper.fromJson(o.jsonObject, i)) },
    )

    private fun loanJson(o: JsonObject) = LoanJsonMapper.toJson(LoanJsonMapper.fromJson(o, 0))
    private fun instJson(o: JsonObject) = InstallmentJsonMapper.toJson(InstallmentJsonMapper.fromJson(o, 0))
    private fun docJson(o: JsonObject) = TransactionJsonMapper.toJson(TransactionJsonMapper.fromJson(o, 0))

    private fun firstAccount(case: JsonObject): String {
        val accounts = (case["setup"]!!.jsonObject["accounts"] as? kotlinx.serialization.json.JsonArray) ?: fixture["accounts"]!!.jsonArray
        return accounts.map { it.jsonObject }.firstOrNull {
            val g = it["group"]!!.jsonPrimitive.content
            g == "bank" || g == "cash"
        }?.get("name")?.jsonPrimitive?.content.orEmpty()
    }

    private class Run(val draft: LoanFormDraft, val results: List<LoanFormResult>)

    /** باز کردن فرم و بازپخش گام‌ها. */
    private fun replay(case: JsonObject, snapshot: LoanWriteSnapshot, onOpened: (LoanFormDraft) -> Unit, onSubmit: (Int, LoanFormDraft, LoanFormResult) -> Unit): Run {
        val setup = case["setup"]!!.jsonObject
        val first = firstAccount(case)
        val editIndex = (setup["editIndex"] as? JsonPrimitive)?.contentOrNull?.toInt()
        var d = if (editIndex != null) {
            LoanFormRules.openEdit(snapshot.loans[editIndex], editIndex, first, today)
        } else {
            LoanFormRules.openNew(setup["domain"]!!.jsonPrimitive.content, (setup["initialType"] as? JsonPrimitive)?.contentOrNull, first, today)
        }
        onOpened(d)
        val stored = (setup["stored"] as? JsonObject)?.get("hesabno:checkAlertDays")?.jsonPrimitive?.content
        val results = mutableListOf<LoanFormResult>()
        var current = snapshot
        var ids = idStart
        for (step in case["steps"]!!.jsonArray.map { it.jsonObject }) {
            val value = (step["value"] as? JsonPrimitive)?.content.orEmpty()
            d = when (step["op"]!!.jsonPrimitive.content) {
                "name" -> d.copy(name = value)
                "principal" -> LoanFormRules.principal(d, value)
                "count" -> LoanFormRules.count(d, value)
                "installment" -> LoanFormRules.installment(d, value)
                "down" -> LoanFormRules.down(d, value)
                "fee" -> d.copy(feeText = value)
                "seller" -> d.copy(seller = value)
                "note" -> d.copy(lotteryNote = value)
                "description" -> d.copy(description = value)
                "toggle" -> when (step["what"]!!.jsonPrimitive.content) {
                    "spent" -> LoanFormRules.toggleSpent(d)
                    "down" -> d.copy(hasDown = !d.hasDown)
                    "fee" -> d.copy(hasFee = !d.hasFee)
                    else -> d.copy(lotteryReceived = !d.lotteryReceived)
                }
                "spentConfirm" -> LoanFormRules.confirmSpent(d)
                "account" -> when (step["which"]!!.jsonPrimitive.content) {
                    "down" -> d.copy(downAccount = value)
                    "lottery" -> d.copy(lotteryAccount = value)
                    "destination" -> d.copy(destination = value)
                    else -> d.copy(feeAccount = value)
                }
                "date" -> when (step["which"]!!.jsonPrimitive.content) {
                    "receive" -> d.copy(receiveDate = value)
                    "lottery" -> d.copy(lotteryDate = value)
                    else -> d.copy(firstDue = value)
                }
                "period" -> d.copy(period = value.toLong())
                "icon" -> d.copy(icon = value, iconsOpen = false)
                "submit" -> {
                    val result = LoanFormRules.submit(
                        d, current, loanId, { ids++ }, today, LoanFormRules.alertDays(stored), TransactionDateLimitRules::fiscalDateKey, fiscalEnd,
                    )
                    onSubmit(results.size, d, result)
                    results += result
                    if (result is LoanFormResult.Invalid) result.draft else d.copy(submitted = true, error = null)
                }
                else -> error("op")
            }
            d = LoanFormRules.settle(d, first)
        }
        return Run(d, results)
    }

    private fun digits(text: String) = LoanFormRules.digits(text)

    /** مقایسهٔ نمای WebView با فرم Native. */
    private fun assertView(name: String, view: JsonObject, d: LoanFormDraft) {
        val inputs = view["inputs"]!!.jsonArray.map { it.jsonObject }
        fun input(match: (String) -> Boolean) = inputs.firstOrNull { match(it["placeholder"]!!.jsonPrimitive.content) }
        fun value(o: JsonObject?) = (o?.get("value") as? JsonPrimitive)?.contentOrNull.orEmpty()
        val s = LoanFormRules.sections(d)
        assertEquals("$name name", value(inputs.first()), d.name)
        assertEquals("$name principal", digits(value(input { it.contains("۵۰,۰۰۰,۰۰۰") })), digits(d.principalText))
        assertEquals("$name count", digits(value(input { it == "مثلاً ۱۲" })), d.countText)
        assertEquals("$name installment", digits(value(input { it == "مبلغ قسط" || it.startsWith("سهم ماهانه") })), digits(d.installmentText))
        assertEquals("$name description", value(input { it.startsWith("مثلاً ضامن") }), d.description)
        val down = input { it.contains("۳,۰۰۰,۰۰۰") }
        assertEquals("$name down shown", down != null, s.downFields)
        if (down != null) assertEquals("$name down", digits(value(down)), digits(d.downText))
        val fee = input { it.contains("۲,۰۰۰,۰۰۰") }
        assertEquals("$name fee shown", fee != null, s.feeFields)
        if (fee != null) assertEquals("$name fee", digits(value(fee)), digits(d.feeText))
        val seller = input { it.startsWith("مثلاً دیجی‌کالا") || it.startsWith("مثلاً دانشگاه تهران") }
        assertEquals("$name seller shown", seller != null, s.seller)
        if (seller != null) assertEquals("$name seller", value(seller), d.seller)
        val note = input { it.startsWith("مثلاً نوبت سوم") }
        assertEquals("$name note shown", note != null, s.lottery)
        if (note != null) assertEquals("$name note", value(note), d.lotteryNote)
        val dates = view["dates"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals("$name dates", dates, listOfNotNull(d.receiveDate, d.lotteryDate.takeIf { s.lotteryFields }, d.firstDue))
        assertEquals("$name period", view["period"]!!.jsonPrimitive.long, d.period)
        assertEquals("$name icon", view["icon"]!!.jsonPrimitive.content, d.icon)
        val toggles = view["toggles"]!!.jsonObject.mapValues { it.value.jsonPrimitive.boolean }
        val native = buildMap {
            if (s.bank) put("spent", d.alreadySpent == true)
            if (s.down) put("down", d.hasDown)
            if (s.feeToggle) put("fee", d.hasFee)
            if (s.lottery) put("lottery", d.lotteryReceived)
        }
        assertEquals("$name toggles", toggles, native)
        val accounts = view["accounts"]!!.jsonObject.mapValues { (it.value as? JsonPrimitive)?.contentOrNull.orEmpty() }
        val nativeAccounts = buildMap {
            if (s.downFields) put("حساب کسر پیش‌پرداخت نقدی:", d.downAccount)
            if (s.lotteryFields) put("حساب واریز مبلغ قرعه‌کشی:", d.lotteryAccount)
            if (s.destination) put("حساب واریز مبلغ وام (بانک دریافت‌کننده):", d.destination)
            if (s.feeFields) put("حساب کسر کارمزد اولیه:", d.feeAccount)
        }
        assertEquals("$name accounts", accounts, nativeAccounts)
        assertEquals("$name spent dialog", view["spentDialog"]!!.jsonPrimitive.boolean, d.spentDialog)
        val preview = view["preview"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals("$name preview", preview, LoanFormRules.preview(d).map { it.label + (it.amount?.toString() ?: it.text.orEmpty()) })
        assertEquals("$name error", (view["error"] as? JsonPrimitive)?.contentOrNull, d.error)
        val invalid = LoanFormRules.invalid(d)
        assertEquals("$name name ring", inputs.first()["invalid"]!!.jsonPrimitive.boolean, invalid.name)
        assertEquals("$name principal ring", input { it.contains("۵۰,۰۰۰,۰۰۰") }!!["invalid"]!!.jsonPrimitive.boolean, invalid.principal)
        assertEquals("$name count ring", input { it == "مثلاً ۱۲" }!!["invalid"]!!.jsonPrimitive.boolean, invalid.count)
        assertEquals("$name installment ring", input { it == "مبلغ قسط" || it.startsWith("سهم ماهانه") }!!["invalid"]!!.jsonPrimitive.boolean, invalid.installment)
        if (down != null) assertEquals("$name down ring", down["invalid"]!!.jsonPrimitive.boolean, invalid.down)
        if (fee != null) assertEquals("$name fee ring", fee["invalid"]!!.jsonPrimitive.boolean, invalid.fee)
    }

    private fun assertAfter(name: String, snapshot: LoanWriteSnapshot, data: JsonObject, plan: LoanWritePlan?, expected: JsonObject) {
        val loans = plan?.loans ?: snapshot.loans
        val installments = plan?.installments ?: snapshot.installments
        assertEquals("$name loans", expected["loans"]!!.jsonArray.map { loanJson(it.jsonObject) }, loans.map { LoanJsonMapper.toJson(it) })
        assertEquals("$name installments", expected["installments"]!!.jsonArray.map { instJson(it.jsonObject) }, installments.map { InstallmentJsonMapper.toJson(it) })
        val after = data["transactions"]!!.jsonArray.map { docJson(it.jsonObject) }.toMutableList()
        for (d in plan?.newDocuments.orEmpty()) after.add(0, TransactionJsonMapper.toJson(LoanWriteMapper.transaction(d, 0)))
        assertEquals("$name documents", expected["transactions"]!!.jsonArray.map { docJson(it.jsonObject) }, after)
        assertEquals("$name toast", expected["toasts"]!!.jsonArray.lastOrNull()?.jsonPrimitive?.content, plan?.toast)
    }

    private val nativeOnly = setOf(
        "new-bank-loan-fiscal-refused", "new-bank-loan-fee-hidden-by-spent", "new-bank-loan-fee-empty-hidden-by-spent",
        "edit-personal-non-numeric-id", "edit-fee-loan-spent",
    )

    @Test
    fun formMatchesTheRealWebViewForm() {
        var compared = 0
        val data = fixture["data"]!!.jsonObject
        for (case in fixture["scenarios"]!!.jsonArray.map { it.jsonObject }) {
            val name = case["name"]!!.jsonPrimitive.content
            if (name in nativeOnly) continue
            val snapshot = snapshot(data)
            val submits = case["submits"]!!.jsonArray.map { it.jsonObject }
            val run = replay(case, snapshot, { assertView("$name opened", case["opened"]!!.jsonObject, it) }) { i, _, result ->
                if (result is LoanFormResult.Invalid) assertView("$name submit $i", submits[i], result.draft)
                else assertNull("$name submit $i error", (submits[i]["error"] as? JsonPrimitive)?.contentOrNull)
            }
            assertView("$name final", case["final"]!!.jsonObject, run.draft)
            val written = run.results.filterIsInstance<LoanFormResult.Written>()
            assertTrue("$name at most one save", written.size <= 1)
            val plan = (written.firstOrNull()?.outcome as? LoanWriteOutcome.Saved)?.plan
            assertEquals("$name closed", case["closed"]!!.jsonPrimitive.long, if (plan != null) 1L else 0L)
            assertAfter(name, snapshot, data, plan, case)
            compared++
        }
        assertEquals(fixture["scenarios"]!!.jsonArray.size - nativeOnly.size, compared)
    }

    private fun case(name: String) = fixture["scenarios"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == name }

    private fun savedPlan(name: String): Pair<JsonObject, LoanFormResult?> {
        val case = case(name)
        val run = replay(case, snapshot(fixture["data"]!!.jsonObject), {}) { _, _, _ -> }
        return case to run.results.lastOrNull()
    }

    @Test
    fun b93FiscalEndRefusesTheWholeSave() {
        val (case, result) = savedPlan("new-bank-loan-fiscal-refused")
        // WebView: وام و اقساط ذخیره و فرم بسته می‌شود، فقط سند واریز وام رد می‌شود.
        assertEquals(6, case["loans"]!!.jsonArray.size)
        assertEquals(2, case["transactions"]!!.jsonArray.size)
        assertEquals(1L, case["closed"]!!.jsonPrimitive.long)
        val outcome = (result as LoanFormResult.Written).outcome as LoanWriteOutcome.Refused
        assertEquals(case["toasts"]!!.jsonArray[0].jsonPrimitive.content, outcome.message)
    }

    @Test
    fun b94NonNumericLoanIdGetsUniqueInstallmentIds() {
        val (case, result) = savedPlan("edit-personal-non-numeric-id")
        val js = case["installments"]!!.jsonArray.map { it.jsonObject }.filter { it["loanId"]!!.jsonPrimitive.content == "abc" }
        assertTrue("WebView writes id null", js.all { it["id"] is JsonNull })
        val plan = ((result as LoanFormResult.Written).outcome as LoanWriteOutcome.Saved).plan
        val rows = plan.installments.filter { it.loanId?.text == "abc" }
        assertEquals(2, rows.size)
        assertEquals(listOf("${loanId * 100 + 1}", "${loanId * 100 + 2}"), rows.map { it.id!!.text })
        // جز شناسه همه چیز همان WebView.
        assertEquals(js.map { instJson(JsonObject(it - "id")) }, rows.map { InstallmentJsonMapper.toJson(it.copy(id = null)) })
        assertEquals(case["loans"]!!.jsonArray.map { loanJson(it.jsonObject) }, plan.loans.map { LoanJsonMapper.toJson(it) })
    }

    @Test
    fun b96HiddenUpfrontFeeIsOff() {
        val (hidden, hiddenResult) = savedPlan("new-bank-loan-fee-hidden-by-spent")
        assertEquals("WebView creates the fee document", "کارمزد و هزینه بانکی", hidden["transactions"]!!.jsonArray[0].jsonObject["category"]!!.jsonPrimitive.content)
        val plan = ((hiddenResult as LoanFormResult.Written).outcome as LoanWriteOutcome.Saved).plan
        assertTrue(plan.newDocuments.isEmpty())
        assertEquals(false, plan.loans[0].hasUpfrontFee)
        assertNull(plan.loans[0].upfrontFeeAmount)
        assertNull(plan.toast)

        val (empty, emptyResult) = savedPlan("new-bank-loan-fee-empty-hidden-by-spent")
        assertTrue("WebView blocks on the hidden fee", empty["submits"]!!.jsonArray[0].jsonObject["error"]!!.jsonPrimitive.content.startsWith("شما گزینه کارمزد"))
        assertTrue((emptyResult as LoanFormResult.Written).outcome is LoanWriteOutcome.Saved)

        val (edit, editResult) = savedPlan("edit-fee-loan-spent")
        val jsLoan = edit["loans"]!!.jsonArray[4].jsonObject
        assertEquals(true, jsLoan["hasUpfrontFee"]!!.jsonPrimitive.boolean)
        val editPlan = ((editResult as LoanFormResult.Written).outcome as LoanWriteOutcome.Saved).plan
        assertEquals(false, editPlan.loans[4].hasUpfrontFee)
        assertNull(editPlan.loans[4].upfrontFeeAccount)
        // بقیه همان WebView.
        assertEquals(
            loanJson(JsonObject(jsLoan - "hasUpfrontFee" - "upfrontFeeAmount" - "upfrontFeeAccount")),
            LoanJsonMapper.toJson(editPlan.loans[4].copy(hasUpfrontFee = null)),
        )
    }

    @Test
    fun b97EditWithoutInstallmentsCountOpensWithEmptyCount() {
        val loan = snapshot(fixture["data"]!!.jsonObject).loans[0].copy(installmentsCount = null)
        val d = LoanFormRules.openEdit(loan, 0, "بانک ملی", today)
        assertEquals("", d.countText)
        val result = LoanFormRules.submit(d, snapshot(fixture["data"]!!.jsonObject), loanId, { 1 }, today, 3, TransactionDateLimitRules::fiscalDateKey, fiscalEnd)
        assertEquals("لطفاً تعداد اقساط را وارد کنید.", (result as LoanFormResult.Invalid).draft.error)
    }

    @Test
    fun alertDaysAndAddMonthsFollowJs() {
        assertEquals(3L, LoanFormRules.alertDays(null))
        assertEquals(3L, LoanFormRules.alertDays(""))
        assertEquals(3L, LoanFormRules.alertDays("abc"))
        assertEquals(7L, LoanFormRules.alertDays(" 7 "))
        assertEquals("1405/07/30", LoanFormRules.addMonths("1405/06/31", 1, today))
        assertEquals("1404/12/29", LoanFormRules.addMonths("1404/11/30", 1, today))
        assertEquals("1403/12/30", LoanFormRules.addMonths("1403/11/30", 1, today))
        assertEquals("1406/01/31", LoanFormRules.addMonths("۱۴۰۵/۰۱/۳۱", 12, today))
        assertEquals(today, LoanFormRules.addMonths("", 1, today))
        assertEquals("x/y", LoanFormRules.addMonths("x/y", 1, today))
        assertFalse(LoanFormRules.isPurchaseType("bank_loan"))
    }
}
