package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CheckDraft
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.usecase.transactions.AddTransactionRules
import com.maymoney.app.domain.usecase.transactions.CheckFormRules
import com.maymoney.app.domain.usecase.transactions.TransactionMoreOptionsRules
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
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
 * روش «چک صیادی» فرم سند (فاز C برش C-4b) در برابر **کد واقعی WebView**: `js-check-form-fixtures.json` با
 * `tools/js/native-check-form-fixtures.cjs` از `Vq` (`067-inline.js`: `zt`، `Kt`، `nt`، `Xs`، `lr`، `$q`، `Pq`) ساخته شده است.
 * لایه‌های اعمال‌شده بر رکورد خام `Vq`: 136 (فرم چک کارمزد ندارد) و 110 (وضعیت فرم پنهان)؛ اصلاح فقط Native: B85 (بانک صادرکنندهٔ
 * چک دریافتی که 110 `required` می‌کند خطای درون‌فرم می‌شود).
 */
class CheckFormRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/transactions/js-check-form-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private fun accountsOf(key: String): List<Account> = fixture[key]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    private val accounts by lazy { accountsOf("accounts") }
    private fun text(o: JsonObject, key: String): String? = o[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content
    private fun account(list: List<Account>, name: String?): Account? = name?.let { n -> list.first { it.name == n } }

    /** مبلغ ورودی `ft = Number(St(T).replace(/\D/g, ""))`. */
    private fun amount(text: String): Long = com.maymoney.app.domain.JalaliCalendar.normalizeDigits(text).filter { it in '0'..'9' }.ifEmpty { "0" }.toLong()

    private fun draft(c: JsonObject, list: List<Account>): TransactionDraft {
        val type = text(c, "type")!!
        return TransactionDraft(
            type = type,
            date = text(c, "date"),
            amount = amount(text(c, "amountText").orEmpty()),
            party = account(list, text(c, "party")),
            wallet = account(list, text(c, "wallet")),
            description = text(c, "description").orEmpty(),
            feeEnabled = c["feeOn"]!!.jsonPrimitive.boolean,
            feeAmount = amount(text(c, "feeText").orEmpty()),
            project = text(c, "project"),
            familyMember = text(c, "familyMember"),
            method = text(c, "method")!!,
            check = CheckDraft(
                number = text(c, "number").orEmpty(),
                sayadiId = text(c, "sayadiId").orEmpty(),
                dueDate = text(c, "dueDate").orEmpty(),
                issuerBank = text(c, "issuerBank").orEmpty(),
                checkBank = account(list, text(c, "checkBank")),
                status = text(c, "status")!!,
            ),
        )
    }

    private val money: (Long) -> String = { it.toString() }

    @Test
    fun statusLabelsAndStatusesMatchPqAndDollarQ() {
        for (e in fixture["statusLabels"]!!.jsonArray) {
            val o = e.jsonObject
            assertEquals(o["label"]!!.jsonPrimitive.content, CheckFormRules.statusLabel(text(o, "status")))
        }
        val statuses = fixture["statuses"]!!.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content to it.jsonObject["label"]!!.jsonPrimitive.content }
        assertEquals(statuses, CheckFormRules.STATUSES)
    }

    @Test
    fun quickDueButtonsMatchLrFromToday() {
        for (e in fixture["quickDue"]!!.jsonArray) {
            val o = e.jsonObject
            val from = text(o, "from")!!
            if (com.maymoney.app.domain.JalaliCalendar.parse(from) == null) continue // `lr(Rt(), n)`: همیشه از امروز معتبر.
            val expected = o["plus"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(from, expected, listOf(1, 2, 3, 6).map { CheckFormRules.quickDue(from, it) })
        }
        assertEquals("سررسید: ۱۴۰۵/۰۹/۱۶", CheckFormRules.dueBadge("1405/09/16"))
        assertEquals("انتخاب نشده", CheckFormRules.dueBadge(""))
    }

    @Test
    fun validationRecordAndShortcutMatchVq() {
        val today = fixture["today"]!!.jsonPrimitive.content
        var checked = 0
        for (e in fixture["cases"]!!.jsonArray) {
            val c = e.jsonObject
            val name = c["name"]!!.jsonPrimitive.content
            val list = if (c["systemAccounts"]!!.jsonPrimitive.boolean) accounts else accountsOf("accountsWithoutSystem")
            val d = draft(c, list)
            assertEquals(name, c["zt"]!!.jsonPrimitive.boolean, CheckFormRules.applies(d))
            assertEquals(name, text(c, "systemAccount"), CheckFormRules.systemAccount(d.type, list)?.name)
            if (!CheckFormRules.applies(d)) continue
            val web = c["errors"]!!.jsonArray.map { it.jsonObject["field"]!!.jsonPrimitive.content to it.jsonObject["message"]!!.jsonPrimitive.content }
            val native = AddTransactionRules.validateAny(d, list, money).map { it.field to it.message }
            // B85: چک دریافتی بی «بانک و شعبه صادرکننده» (110 `required`) در Native خطای آخر پیش از تاریخ است.
            val b85 = d.type == "income" && d.check!!.issuerBank.isEmpty()
            val expectedErrors = if (b85) web + ("checkIssuerBank" to "بانک و شعبه صادرکنندهٔ چک وارد نشده است.") else web
            assertEquals(name, expectedErrors, native)
            val record = c["record"]!!.takeUnless { it is JsonNull }?.jsonObject ?: continue
            if (b85) continue
            // 136: فرم چک کارمزد ندارد (کلید کارمزد پنهان و خاموش)؛ رکورد خام `Vq` با کارمزد روشن آن را دارد.
            val expected = JsonObject(record.filterKeys { it != "feeAmount" && it != "feeAccount" })
            val draft = d.copy(feeEnabled = false)
            val built = AddTransactionRules.buildAny(
                draft, record["id"]!!.jsonPrimitive.long, record["documentNumber"]!!.jsonPrimitive.long, record["time"]!!.jsonPrimitive.content,
                today, list,
            )
            val json = TransactionJsonMapper.toJson(built)
            assertEquals(name, expected, json)
            val shortcut = c["shortcutRecord"]!!.takeUnless { it is JsonNull }?.jsonObject
            if (shortcut != null) {
                val native = TransactionMoreOptionsRules.simpleShortcut(draft, text(c, "shortcut").orEmpty(), built.title.orEmpty(), shortcut["id"]!!.jsonPrimitive.long, 0)
                    .copy(fromAccount = built.account)
                assertEquals(name, shortcut, ShortcutJsonMapper.toJson(native))
            }
            checked++
        }
        assertTrue(checked >= 6)
    }

    @Test
    fun feeIsNeverWrittenForCheckDocuments_136() {
        val c = fixture["cases"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == "expense-fee-on" }
        // `Vq` خام کارمزد را می‌نویسد؛ 136 کلید کارمزد را در فرم چک خاموش می‌کند و Native کارمزد را در فرم چک خاموش نگه می‌دارد.
        assertEquals(500L, c["record"]!!.jsonObject["feeAmount"]!!.jsonPrimitive.long)
        val built = CheckFormRules.build(draft(c, accounts).copy(feeEnabled = false), "اسناد پرداختنی", 1, 1, "00:00:00", "1405/09/16")
        assertNull(built.feeAmount)
        assertNull(built.feeAccount)
    }

    @Test
    fun issuerBankRequiredOnlyForIncome_B85() {
        val c = fixture["cases"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == "income-no-issuer-bank" }
        // WebView (`Vq` خام) بی بانک صادرکننده ثبت می‌کند؛ 110 فقط `required` مرورگر می‌گذارد (حباب، بی پیام درون‌فرم).
        assertTrue(c["errors"]!!.jsonArray.isEmpty())
        val d = draft(c, accounts)
        assertEquals(listOf("checkIssuerBank"), CheckFormRules.validate(d, accounts).map { it.field })
        // مثل `required`: فاصله خالی نیست و همان متن (بی trim) ذخیره می‌شود.
        assertTrue(CheckFormRules.validate(d.copy(check = d.check!!.copy(issuerBank = " ")), accounts).isEmpty())
        val expense = d.copy(type = "expense", check = d.check!!.copy(checkBank = accounts.first { it.name == "بانک ملت" }))
        assertFalse(CheckFormRules.validate(expense, accounts).any { it.field == "checkIssuerBank" })
    }

    @Test
    fun clearedAndInProgressAccounts() {
        val bank = accounts.first { it.name == "بانک ملت" }
        val cash = accounts.first { it.name == "صندوق" }
        val base = TransactionDraft("expense", "1405/09/16", 10, accounts.first { it.name == "اجاره" }, null, "", false, 0, method = "check", check = CheckDraft(number = "1", dueDate = "1405/09/16", checkBank = bank))
        assertEquals("اسناد پرداختنی" to "بانک ملت", CheckFormRules.accounts(base, "اسناد پرداختنی"))
        assertEquals("بانک ملت" to "بانک ملت", CheckFormRules.accounts(base.copy(check = base.check!!.copy(status = "cleared")), "اسناد پرداختنی"))
        val income = base.copy(type = "income", wallet = cash, check = CheckDraft(number = "1", dueDate = "1405/09/16", issuerBank = "ملت"))
        assertEquals("اسناد دریافتنی" to null, CheckFormRules.accounts(income, "اسناد دریافتنی"))
        assertEquals("صندوق" to "صندوق", CheckFormRules.accounts(income.copy(check = income.check!!.copy(status = "cleared")), "اسناد دریافتنی"))
    }
}
