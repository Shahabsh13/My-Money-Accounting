package com.maymoney.app.cheques

import com.maymoney.app.data.mapper.ChequeWriteMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ChequeWriteItem
import com.maymoney.app.domain.model.ChequeWriteOutcome
import com.maymoney.app.domain.model.ChequeWritePlan
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.cheques.ChequeWriteRules
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * دکمه‌های نوشتن «مدیریت چک‌ها» (فاز C، برش C-4) در برابر **کد واقعی WebView**: fixture `js-cheque-write-fixtures.json`
 * (`tools/js/native-cheque-write-fixtures.cjs`) از `De` اجرای 067، 142 (تاریخ وصول)، 134 (لغو معامله، پرداخت جایگزین) و 143 (قفل،
 * لغو حساب جایگزین، بازگرداندن لغو معامله). Native: [ChequeWriteRules] + [ChequeWriteMapper] روی همان اسناد؛ اسناد پس از کنش باید
 * برابر باشند (ترتیب کلیدها مهم نیست). اصلاح‌های فقط Native B80/B81/B82 آزمون صریح دارند.
 */
class ChequeWriteRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/cheques/js-cheque-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    private fun parse(list: List<JsonElement>): List<Transaction> = list.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }

    private fun items(): List<ChequeWriteItem> = parse(fixture["transactions"]!!.jsonArray).map(ChequeWriteMapper::item)

    private val today get() = fixture["today"]!!.jsonPrimitive.content

    private fun item(list: List<ChequeWriteItem>, id: Int) = list.first { it.transaction.id?.text == id.toString() }

    /** سند پس از اعمال [plan] (چک + پرداخت در انتها) به شکل JSON برای مقایسه. */
    private fun after(list: List<ChequeWriteItem>, plan: ChequeWritePlan?): List<JsonObject> {
        val docs = list.map { it.transaction }.toMutableList()
        if (plan != null) {
            docs[plan.position] = ChequeWriteMapper.applyPatch(plan.updated, plan.checkPatch)
            plan.payment?.let { docs += ChequeWriteMapper.payment(it, docs.size) }
        }
        return docs.mapIndexed { i, t -> TransactionJsonMapper.toJson(t.copy(position = i)) }
    }

    private fun json(o: JsonElement): JsonObject = TransactionJsonMapper.toJson(TransactionJsonMapper.fromJson(o.jsonObject, 0))

    @Test
    fun statusChangesMatchDeAndSettlementDates() {
        var compared = 0
        for (element in fixture["status"]!!.jsonArray) {
            val c = element.jsonObject
            val note = c["note"]!!.jsonPrimitive.content
            val list = items()
            val target = item(list, c["id"]!!.jsonPrimitive.int)
            val status = c["status"]!!.jsonPrimitive.content
            val chosen = (c["chosen"] as? JsonPrimitive)?.contentOrNull
            val settlement = (c["settlementDate"] as? JsonPrimitive)?.contentOrNull
            if (settlement != null) {
                val min = ChequeWriteRules.normalizeDate(target.transaction.check?.dueDate).ifEmpty { null }
                assertEquals(note, settlement, ChequeWriteRules.settlementDefault(c["settlement"]!!.jsonPrimitive.content, min, today))
            }
            val outcome = ChequeWriteRules.changeStatus(target, status, chosen, settlement)
            if (note.startsWith("B80")) {
                // WebView می‌نوشت «پاس شد» با حساب «اسناد پرداختنی»؛ Native شرط حساب بانکی را اجرا می‌کند.
                assertEquals(ChequeWriteOutcome.Blocked(ChequeWriteRules.NO_BANK), outcome)
                assertEquals("اسناد پرداختنی", c["after"]!!.jsonObject["account"]!!.jsonPrimitive.content)
                continue
            }
            val toast = (c["toast"] as? JsonPrimitive)?.contentOrNull
            val plan = (outcome as? ChequeWriteOutcome.Saved)?.plan
            when {
                outcome is ChequeWriteOutcome.Blocked -> assertEquals(note, toast, outcome.message)
                else -> assertEquals(note, toast, plan?.toast)
            }
            val actual = after(list, plan)[target.transaction.position]
            assertEquals(note, json(c["after"]!!), actual)
            compared++
        }
        assertTrue(compared >= 11)
    }

    @Test
    fun resolutionsMatchScript134() {
        var saved = 0
        for (element in fixture["resolve"]!!.jsonArray) {
            val c = element.jsonObject
            val note = c["note"]!!.jsonPrimitive.content
            val list = items()
            val target = item(list, c["id"]!!.jsonPrimitive.int)
            val outcome = if (c["action"]!!.jsonPrimitive.content == "cancelDebt") {
                ChequeWriteRules.cancelDebt(target, list, c["date"]!!.jsonPrimitive.content)
            } else {
                ChequeWriteRules.replacementPayment(
                    target, list, c["account"]!!.jsonPrimitive.content, c["date"]!!.jsonPrimitive.content,
                    c["amount"]!!.jsonPrimitive.content, c["notes"]!!.jsonPrimitive.content, null, null, today, 1796977805000L, "12:00:05",
                    ChequeWriteRules.nextDocumentNumber(list.map { it.transaction.id?.text to it.transaction.documentNumber?.text }),
                )
            }
            val ok = c["ok"]!!.jsonPrimitive.boolean
            if (!ok) {
                assertEquals(note, ChequeWriteOutcome.Unchanged, outcome)
                continue
            }
            val plan = (outcome as ChequeWriteOutcome.Saved).plan
            val expected = c["after"]!!.jsonArray.map(::json)
            assertEquals(note, expected, after(list, plan))
            saved++
        }
        assertEquals(4, saved)
    }

    @Test
    fun locksCancelAccountAndResumeMatchScript143() {
        val list = items()
        val lock = fixture["lock"]!!.jsonObject
        for (element in lock["locks"]!!.jsonArray) {
            val l = element.jsonObject
            val id = l["id"]!!.jsonPrimitive.int
            val expected = (l["label"] as? JsonPrimitive)?.contentOrNull
            val actual = ChequeWriteRules.lockMessage(item(list, id), list)
            if (id == 3014) {
                // B81: `refundAmount: 14` سند «هدیه» با کلید پهن 143 چک #14 را قفل می‌کرد؛ Native کلیدهای مرجع 201 را می‌خواند.
                assertTrue(expected!!.contains("سند پیوست شماره #13"))
                assertNull(actual)
                continue
            }
            assertEquals("lock $id", expected, actual)
        }
        val cancel = ChequeWriteRules.cancelResolution(item(list, 3007)) as ChequeWriteOutcome.Saved
        assertEquals(json(lock["cancelAccount"]!!), after(list, cancel.plan)[cancel.plan.position])
        val resume = ChequeWriteRules.resumeDebtCanceled(item(list, 3006)) as ChequeWriteOutcome.Saved
        assertEquals(json(lock["resume"]!!), after(list, resume.plan)[resume.plan.position])
        assertEquals(ChequeWriteOutcome.Unchanged, ChequeWriteRules.cancelResolution(item(list, 3005)))
    }

    @Test
    fun b82IncomeReturnsGoStraightToDe() {
        val list = items()
        assertTrue(ChequeWriteRules.directReturn(item(list, 3001).transaction))
        assertTrue(!ChequeWriteRules.directReturn(item(list, 3002).transaction))
        // WebView: پنجرهٔ 144 برای چک دریافتی هیچ‌کدام از دو گزینه را نمی‌پذیرفت (resolve ⇒ false).
        assertEquals(ChequeWriteOutcome.Unchanged, ChequeWriteRules.cancelDebt(item(list, 3001), list, today))
    }

    @Test
    fun returnDialogAndPaymentFormFollowScript144() {
        val list = items()
        val partial = ChequeWriteRules.returnDialog(item(list, 3008).transaction, list)
        assertEquals("۴٬۰۰۰٬۰۰۰ ریال", partial.amountText)
        assertEquals("۸۰۰", partial.numberText)
        assertEquals(false, partial.settled)
        assertEquals(ChequeWriteRules.RETURN_NOTE, partial.note)
        val form = ChequeWriteRules.paymentForm(item(list, 3008).transaction, list, emptyList())
        assertEquals("پرداخت‌شده: ۱٬۵۰۰٬۰۰۰ · مانده: ۲٬۵۰۰٬۰۰۰ ریال", form.remainingText)
        assertEquals("2500000", form.amountDigits)
        assertEquals(false, form.canSave)
        assertEquals("حساب بانکی یا صندوق فعال برای انتخاب پیدا نشد.", form.intro)
        assertEquals("1405/09/08", form.minDate)
        val keys = list.map { it.transaction.id?.text to it.transaction.documentNumber?.text }
        assertEquals(16L, ChequeWriteRules.nextDocumentNumber(keys))
        // شمارهٔ فارسی خوانده می‌شود.
        assertEquals(31L, ChequeWriteRules.nextDocumentNumber(keys + ("x" to "۳۰")))
    }
}
