package com.maymoney.app.loans

import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.LoanWriteMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanDocumentRef
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.model.LoanWritePlan
import com.maymoney.app.domain.model.LoanWriteSnapshot
import com.maymoney.app.domain.usecase.loans.LoanWriteRules
import com.maymoney.app.domain.usecase.transactions.TransactionDateLimitRules
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * دکمه‌های نوشتن صفحهٔ وام‌ها (فاز C، برش C-5) در برابر **کد واقعی WebView**: fixture `js-loan-write-fixtures.json`
 * (`tools/js/native-loan-write-fixtures.cjs`) از `Xt`/`Lt`/`zt`/`Et` صفحهٔ `Sq`، `onAddTransaction` لایهٔ `wrapPaymentJsx` و
 * `hasLinkedTransactions` اسکریپت 194. Native: [LoanWriteRules] + [LoanWriteMapper] روی همان آرایه‌ها؛ وام‌ها، اقساط و اسناد پس از کنش
 * باید برابر باشند (ترتیب کلیدها مهم نیست). اصلاح فقط Native B90 آزمون صریح دارد.
 */
class LoanWriteRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/loans/js-loan-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val idStart get() = fixture["idStart"]!!.jsonPrimitive.long
    private val fiscalEnd get() = fixture["fiscalEnd"]!!.jsonPrimitive.content

    private fun snapshot(data: JsonObject): Pair<LoanWriteSnapshot, List<JsonObject>> {
        val docs = data["transactions"]!!.jsonArray.map { it.jsonObject }
        return LoanWriteSnapshot(
            loans = data["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i) },
            installments = data["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i) },
            documents = docs.mapIndexed { i, o -> LoanWriteMapper.ref(TransactionJsonMapper.fromJson(o, i)) },
        ) to docs
    }

    private fun loanJson(o: JsonObject) = LoanJsonMapper.toJson(LoanJsonMapper.fromJson(o, 0))
    private fun instJson(o: JsonObject) = InstallmentJsonMapper.toJson(InstallmentJsonMapper.fromJson(o, 0))
    private fun docJson(o: JsonObject) = TransactionJsonMapper.toJson(TransactionJsonMapper.fromJson(o, 0))

    private fun assertAfter(name: String, snapshot: LoanWriteSnapshot, docs: List<JsonObject>, plan: LoanWritePlan, expected: JsonObject) {
        assertEquals("$name loans", expected["loans"]!!.jsonArray.map { loanJson(it.jsonObject) }, plan.loans.map { LoanJsonMapper.toJson(it) })
        assertEquals("$name installments", expected["installments"]!!.jsonArray.map { instJson(it.jsonObject) }, plan.installments.map { InstallmentJsonMapper.toJson(it) })
        val after = docs.filterIndexed { i, _ -> i !in plan.removeDocuments }.map(::docJson).toMutableList()
        for (d in plan.newDocuments) after.add(0, TransactionJsonMapper.toJson(LoanWriteMapper.transaction(d, 0)))
        assertEquals("$name documents", expected["transactions"]!!.jsonArray.map { docJson(it.jsonObject) }, after)
        assertEquals("$name toast", expected["toasts"]!!.jsonArray.firstOrNull()?.jsonPrimitive?.content, plan.toast)
    }

    private fun position(snapshot: LoanWriteSnapshot, id: JsonElement): Int {
        val text = id.jsonPrimitive.content
        return snapshot.installments.indexOfFirst { it.id?.text == text }
    }

    /** دادهٔ ورودی مورد: «input» خودش (نگهبان‌ها و تکمیل وام) یا دادهٔ مشترک. */
    private fun payInput(case: JsonObject): JsonObject = (case["input"] as? JsonObject) ?: fixture["data"]!!.jsonObject

    @Test
    fun payMatchesXtAndTheDocumentLayer() {
        var compared = 0
        for (case in fixture["pays"]!!.jsonArray.map { it.jsonObject }) {
            val name = case["name"]!!.jsonPrimitive.content
            val (snapshot, docs) = snapshot(payInput(case))
            val draft = case["draft"] as? JsonObject
            val date = case["date"]!!.jsonPrimitive.content
            val outcome = LoanWriteRules.pay(
                snapshot, position(snapshot, case["installmentId"]!!), date, case["account"]!!.jsonPrimitive.content,
                draft?.get("description")?.jsonPrimitive?.content.orEmpty(), draft?.get("attachment")?.jsonPrimitive?.content,
                idStart, TransactionDateLimitRules.fiscalDateKey(date), fiscalEnd,
            )
            when {
                name.startsWith("guard-") -> {
                    assertEquals(name, LoanWriteOutcome.Unchanged, outcome)
                    assertEquals(name, 0, case["closed"]!!.jsonArray.size)
                }
                name == "fiscal-refused-document" -> {
                    // B90: WebView قسط را پرداخت‌شده می‌کند و فقط سند را نمی‌سازد؛ Native کل کنش را با همان پیام رد می‌کند.
                    assertEquals(case["toasts"]!!.jsonArray[0].jsonPrimitive.content, (outcome as LoanWriteOutcome.Refused).message)
                    assertEquals("paid", case["installments"]!!.jsonArray.first { it.jsonObject["id"]!!.jsonPrimitive.content == "102" }.jsonObject["status"]!!.jsonPrimitive.content)
                }
                else -> {
                    assertAfter(name, snapshot, docs, (outcome as LoanWriteOutcome.Saved).plan, case)
                    compared++
                }
            }
        }
        assertEquals(7, compared)
    }

    @Test
    fun cancelMatchesLt() {
        for (case in fixture["cancels"]!!.jsonArray.map { it.jsonObject }) {
            val (snapshot, docs) = snapshot(fixture["data"]!!.jsonObject)
            val outcome = LoanWriteRules.cancelPayment(snapshot, position(snapshot, case["installmentId"]!!))
            assertAfter(case["name"]!!.jsonPrimitive.content, snapshot, docs, (outcome as LoanWriteOutcome.Saved).plan, case)
        }
    }

    @Test
    fun lotteryMatchesZt() {
        for (case in fixture["lotteries"]!!.jsonArray.map { it.jsonObject }) {
            val name = case["name"]!!.jsonPrimitive.content
            val (snapshot, docs) = snapshot(fixture["data"]!!.jsonObject)
            val loanPos = snapshot.loans.indexOfFirst { it.id?.text == case["loanId"]!!.jsonPrimitive.content }
            val date = case["date"]!!.jsonPrimitive.content
            val outcome = LoanWriteRules.lotteryReceived(
                snapshot, loanPos, date, case["account"]!!.jsonPrimitive.content, idStart, TransactionDateLimitRules.fiscalDateKey(date), fiscalEnd,
            )
            if (name == "fiscal-refused-document") {
                // B90: WebView وجه را دریافت‌شده علامت می‌زند و سند را نمی‌سازد.
                assertEquals(case["toasts"]!!.jsonArray[0].jsonPrimitive.content, (outcome as LoanWriteOutcome.Refused).message)
                assertTrue(case["loans"]!!.jsonArray[2].jsonObject["isLotteryReceived"]!!.jsonPrimitive.boolean)
            } else {
                assertAfter(name, snapshot, docs, (outcome as LoanWriteOutcome.Saved).plan, case)
            }
        }
    }

    @Test
    fun deleteMatchesEt() {
        for (case in fixture["deletes"]!!.jsonArray.map { it.jsonObject }) {
            val (snapshot, docs) = snapshot(fixture["data"]!!.jsonObject)
            val loanPos = snapshot.loans.indexOfFirst { it.id?.text == case["loanId"]!!.jsonPrimitive.content }
            val outcome = LoanWriteRules.delete(snapshot, loanPos)
            assertAfter(case["name"]!!.jsonPrimitive.content, snapshot, docs, (outcome as LoanWriteOutcome.Saved).plan, case)
        }
    }

    @Test
    fun lockMatches194() {
        val messages = fixture["lockMessages"]!!.jsonObject
        assertEquals(messages["edit"]!!.jsonPrimitive.content, LoanWriteRules.EDIT_LOCKED)
        assertEquals(messages["delete"]!!.jsonPrimitive.content, LoanWriteRules.DELETE_LOCKED)
        val loans = fixture["data"]!!.jsonObject["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i) }
        for (case in fixture["locks"]!!.jsonArray.map { it.jsonObject }) {
            val loan = loans.first { it.id?.text == case["loanId"]!!.jsonPrimitive.content }
            val inst = case["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i) }
            val docs = case["transactions"]!!.jsonArray.mapIndexed { i, o -> LoanWriteMapper.ref(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
            assertEquals(case["name"]!!.jsonPrimitive.content, case["locked"]!!.jsonPrimitive.boolean, LoanWriteRules.isLinked(loan, inst, docs))
        }
        // دکمهٔ حذف وام قفل‌شده: پیام 194 و هیچ نوشتنی.
        val (snapshot, _) = snapshot(fixture["data"]!!.jsonObject)
        assertEquals(LoanWriteOutcome.Locked(LoanWriteRules.DELETE_LOCKED), LoanWriteRules.delete(snapshot, 0))
        assertEquals(LoanWriteRules.EDIT_LOCKED, LoanWriteRules.editLock(snapshot, 0))
        assertNull(LoanWriteRules.editLock(snapshot, 4))
    }

    @Test
    fun b92LockFollowsTheTappedCardNotItsText() {
        // 194 وام را با متن کارت پیدا می‌کند: کارت «وام مسکن» شامل نام وام دیگری به نام «وام» هم هست ⇒ دو مورد، مبلغ‌ها هم در متن ⇒
        // وام پیدا نمی‌شود و قفل جا می‌افتد. Native همان کارت لمس‌شده (ترتیب ۰) را قفل می‌کند.
        val (snapshot, _) = snapshot(fixture["data"]!!.jsonObject)
        assertEquals("وام", snapshot.loans[4].name)
        assertTrue(snapshot.loans[0].name!!.contains(snapshot.loans[4].name!!))
        assertTrue(LoanWriteRules.delete(snapshot, 0) is LoanWriteOutcome.Locked)
        assertTrue(LoanWriteRules.delete(snapshot, 4) is LoanWriteOutcome.Saved)
    }

    @Test
    fun documentNumberAndHelpers() {
        val docs = listOf(
            LoanDocumentRef(0, LegacyId("1796000000002", true), LegacyId("1796000000002", true), "income", null, null),
            LoanDocumentRef(1, LegacyId("5", true), LegacyId(" 20 ", false), "expense", null, null),
            LoanDocumentRef(2, LegacyId("6", true), LegacyId("abc", false), "expense", null, null),
        )
        assertEquals(LegacyId("21", true), LoanWriteRules.nextDocumentNumber(docs))
        assertEquals(LegacyId("1", true), LoanWriteRules.nextDocumentNumber(emptyList()))
        assertEquals("پرداخت قسط وام", LoanWriteRules.installmentCategory("bank_loan"))
        assertEquals("قسط خرید کالا و خدمات", LoanWriteRules.installmentCategory("other_installment"))
        assertEquals("سهم قرعه‌کشی خانگی", LoanWriteRules.installmentCategory("lottery"))
        assertTrue(LoanWriteRules.afterFiscalEnd("1406/01/01", "1405/12/29"))
        assertTrue(!LoanWriteRules.afterFiscalEnd("1406/01/01", ""))
    }
}
