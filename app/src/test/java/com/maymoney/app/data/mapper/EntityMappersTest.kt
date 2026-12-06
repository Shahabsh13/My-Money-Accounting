package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import com.maymoney.app.domain.model.StoredValue
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** رفت‌وبرگشت «مدل دامنه ⇄ سطر Room» نباید هیچ فیلدی (از جمله نوع شناسه و چکِ داخل سند) را از دست بدهد. */
class EntityMappersTest {

    private fun obj(json: String) = LegacyJson.parseToJsonElement(json).jsonObject

    @Test
    fun transactionWithCheckFlattensIntoColumnsAndComesBack() {
        val model = TransactionJsonMapper.fromJson(
            obj(
                """{"id":"tx-1","documentNumber":7,"amount":850000,"date":"1404/01/02","type":"income",
                   "method":"check","check":{"number":"55","status":"cleared","extra":1},"legacy":true}""",
            ),
            4,
        )
        val entity = model.toEntity()
        assertTrue(entity.hasCheck)
        assertEquals("cleared", entity.checkStatus)
        assertEquals("""{"extra":1}""", entity.checkExtraJson)
        assertEquals("tx-1", entity.jsId)
        assertEquals(false, entity.jsIdIsNumber)
        assertEquals(true, entity.documentNumberIsNumber)
        assertEquals(model, entity.toDomain())
    }

    @Test
    fun transactionWithoutCheckKeepsCheckNull() {
        val model = TransactionJsonMapper.fromJson(obj("""{"id":1,"amount":10}"""), 0)
        val entity = model.toEntity()
        assertFalse(entity.hasCheck)
        assertEquals(model, entity.toDomain())
    }

    @Test
    fun everyListModelSurvivesTheEntityRoundTrip() {
        val account = AccountJsonMapper.fromJson(obj("""{"id":3,"group":"bank","name":"بانک ملت","parentId":null,"initialBalance":-5}"""), 1, "hesabno:accounts")
        assertEquals(account, account.toEntity().toDomain())
        assertEquals("bank", account.toEntity().group)

        val loan = LoanJsonMapper.fromJson(obj("""{"id":9,"type":"purchase","name":"یخچال","amount":90000000,"hasDownPayment":true}"""), 0)
        assertEquals(loan, loan.toEntity().toDomain())

        val installment = InstallmentJsonMapper.fromJson(obj("""{"id":901,"loanId":9,"installmentNumber":1,"transactionId":"tx-1"}"""), 0)
        assertEquals(installment, installment.toEntity().toDomain())

        val budget = BudgetJsonMapper.fromJson(obj("""{"id":1,"limitAmount":100,"rollover":true}"""), 0)
        assertEquals(budget, budget.toEntity().toDomain())

        val year = FiscalYearJsonMapper.fromJson(obj("""{"id":"fy-1","summary":{"a":1},"archivedTransactions":[]}"""), 0)
        assertEquals(year, year.toEntity().toDomain())

        val shortcut = ShortcutJsonMapper.fromJson(obj("""{"id":2,"from":"بانک","to":"نان","amount":""}"""), 0)
        assertEquals(shortcut, shortcut.toEntity().toDomain())
        assertEquals("بانک", shortcut.toEntity().fromAccount)

        val rule = RecurringRuleJsonMapper.fromJson(obj("""{"id":5,"frequency":"weekly","intervalValue":2}"""), 0)
        assertEquals(rule, rule.toEntity().toDomain())

        val sms = BankSmsJsonMapper.fromJson(obj("""{"id":"sms-1","amount":1,"registeredDocNumber":"104"}"""), 0)
        assertEquals(sms, sms.toEntity().toDomain())

        val cheque = ChequeJsonMapper.fromJson(obj("""{"id":"chk-1","amount":5,"status":"pending"}"""), 0)
        assertEquals(cheque, cheque.toEntity().toDomain())
    }

    @Test
    fun singletonAndKeyValueModelsSurviveTheEntityRoundTrip() {
        val profile = UserProfileJsonMapper.fromJson(obj("""{"fullName":"شهاب","subscriptionDaysLeft":215}"""))
        assertEquals(1, profile.toEntity().id)
        assertEquals(profile, profile.toEntity().toDomain())

        val item = CatalogItem("hesabno:projects", 0, "خانه", null)
        assertEquals(item, item.toEntity().toDomain())
        val meta = CatalogMeta("hesabno:projectMeta", 0, "خانه", "🏠", null, null, """{"color":"teal"}""")
        assertEquals(meta, meta.toEntity().toDomain())
        val value = StoredValue("hesabno:active_fiscal_year_id", "fy-1405")
        assertEquals(value, value.toEntity().toDomain())
    }
}
