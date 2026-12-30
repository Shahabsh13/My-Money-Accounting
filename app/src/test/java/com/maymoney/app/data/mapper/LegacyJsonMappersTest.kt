package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.json.mapLegacyArray
import com.maymoney.app.data.mapper.json.toLegacyArrayJson
import com.maymoney.app.domain.model.LegacyId
import java.io.File
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * نمونه‌ها عیناً به شکل اشیایی‌اند که باندل WebView در localStorage می‌نویسد (067-inline.js و
 * اسکریپت‌های asset). هر آزمون رفت‌وبرگشت JSON → مدل دامنه → JSON را بدون اتلاف بررسی می‌کند.
 */
class LegacyJsonMappersTest {

    private fun obj(json: String): JsonObject = LegacyJson.parseToJsonElement(json).jsonObject

    @Test
    fun accountRoundTripKeepsNumericIdsNullParentAndUnknownFields() {
        val source = obj(
            """{"id":2,"group":"expense","code":"50101","name":"خرید روزانه و سوپرمارکت","picture":"🛒",
               "parentId":1,"active":true,"pinned":false,"system":false,"locked":true,"initialBalance":0,
               "legacyColor":"teal"}""",
        )
        val model = AccountJsonMapper.fromJson(source, 0)
        assertEquals(LegacyId("2", true), model.id)
        assertEquals(LegacyId("1", true), model.parentId)
        assertEquals("expense", model.group)
        assertEquals(0L, model.initialBalance)
        assertEquals("""{"legacyColor":"teal"}""", model.extraJson)
        assertEquals(source, AccountJsonMapper.toJson(model))

        val root = obj("""{"id":"acc-gd","name":"بانک پاسارگاد","parentId":null}""")
        val rootModel = AccountJsonMapper.fromJson(root, 1, "hesabno:accounts")
        assertEquals(LegacyId("acc-gd", false), rootModel.id)
        assertNull(rootModel.parentId)
        assertEquals("hesabno:accounts", rootModel.sourceKey)
        assertEquals(root, AccountJsonMapper.toJson(rootModel))
    }

    @Test
    fun allDefaultAccountsFromTheWebViewSeedRoundTripWithoutExtraFields() {
        val script = listOf(
            "../webview-reference/assets/src/scripts/000-default-accounts.js",
            "webview-reference/assets/src/scripts/000-default-accounts.js",
        ).map(::File).first { it.exists() }.readText()
        val start = script.indexOf("var DEFAULTS = ") + "var DEFAULTS = ".length
        val end = script.indexOf("];", start) + 1
        val defaults = script.substring(start, end)

        val mapped = mapLegacyArray(defaults) { o, i -> AccountJsonMapper.fromJson(o, i) }
        assertEquals(197, mapped.items.size)
        assertTrue(mapped.skipped.isEmpty())
        assertTrue(mapped.items.all { it.locked == true && it.id?.isNumber == true })
        // سرفصل‌های ریشه `parentId: null` صریح دارند؛ این null عمداً در extraJson می‌ماند تا
        // «کلید با مقدار null» از «کلید ناموجود» قابل‌تشخیص بماند. هیچ کلید دیگری نباید آن‌جا برود.
        assertTrue(mapped.items.all { it.extraJson == null || it.extraJson == """{"parentId":null}""" })
        assertTrue(mapped.items.any { it.extraJson == """{"parentId":null}""" && it.parentId == null })
        assertEquals(
            LegacyJson.parseToJsonElement(defaults),
            LegacyJson.parseToJsonElement(toLegacyArrayJson(mapped.items.map(AccountJsonMapper::toJson))),
        )
    }

    @Test
    fun transactionWithEmbeddedCheckAndFeeRoundTrips() {
        val source = obj(
            """{"id":1733000000123,"documentNumber":105,"title":"پرداخت چک اجاره","category":"اجاره‌بها",
               "amount":85000000,"date":"1404/02/15","time":"10:25","type":"expense","method":"check",
               "account":"اسناد پرداختنی","project":"خانه","familyMember":"سارا","notes":"قسط اول",
               "hasManualDescription":true,"attachment":"att-1733000000123","feeAmount":12000,
               "feeAccount":"هزینه کارمزد و بهره",
               "check":{"number":"123456","sayadiId":"1234567890123456","dueDate":"1404/03/01",
                        "bank":"بانک ملت","linkedBank":"بانک ملت","status":"pending","issuerNote":"x"},
               "isReversal":false}""",
        )
        val model = TransactionJsonMapper.fromJson(source, 3)
        assertEquals(3, model.position)
        assertEquals(85_000_000L, model.amount)
        assertEquals("1404/02/15", model.date)
        assertEquals(LegacyId("105", true), model.documentNumber)
        assertEquals("pending", model.check?.status)
        assertEquals("""{"issuerNote":"x"}""", model.check?.extraJson)
        assertNull(model.extraJson)
        assertEquals(source, TransactionJsonMapper.toJson(model))
    }

    @Test
    fun compoundReversalDocumentKeepsLegsAndStringDocumentNumbers() {
        val source = obj(
            """{"id":77,"documentNumber":"12","title":"برگشت سند مرکب #11","category":"سند اصلاحی",
               "amount":3000000,"date":"1404/05/01","time":"08:00","type":"expense","method":"normal",
               "account":"","destinationAccount":"بانک ملی","isCompound":true,
               "compoundSources":[{"id":"src-1-0.5","account":"خرید روزانه و سوپرمارکت","amount":1000000,"description":"برگشت وجه"},
                                  {"id":"src-2-0.7","account":"رستوران و فست‌فود","amount":2000000}],
               "compoundDestinations":[{"id":"dst-1","account":"بانک ملی","amount":3000000}],
               "isReversal":true,"reversalOfDocNumber":11,"reversedByDocNumber":null}""",
        )
        val model = TransactionJsonMapper.fromJson(source, 0)
        assertEquals(LegacyId("12", false), model.documentNumber)
        assertEquals(LegacyId("11", true), model.reversalOfDocNumber)
        assertNull(model.reversedByDocNumber)
        assertEquals("""{"reversedByDocNumber":null}""", model.extraJson)
        assertTrue(model.compoundSourcesJson!!.contains("src-2-0.7"))
        assertNull(model.check)
        assertEquals(source, TransactionJsonMapper.toJson(model))
    }

    @Test
    fun valuesWithUnexpectedTypesStayInExtraJsonInsteadOfBeingCoerced() {
        val source = obj(
            """{"id":5,"amount":1250000.5,"date":14040101,"isCompound":"true","feeAmount":"12000",
               "check":null,"title":null}""",
        )
        val model = TransactionJsonMapper.fromJson(source, 0)
        assertNull(model.amount)
        assertNull(model.date)
        assertNull(model.isCompound)
        assertNull(model.feeAmount)
        assertNull(model.check)
        assertEquals(source, TransactionJsonMapper.toJson(model))
        assertEquals(source, obj(model.extraJson!!).let { extra -> JsonObject(extra + ("id" to source["id"]!!)) })
    }

    @Test
    fun loanAndGeneratedInstallmentsRoundTrip() {
        val loan = obj(
            """{"id":1733000000000,"type":"bank_loan","name":"وام مسکن","amount":500000000,
               "receiveDate":"1404/01/20","icon":"🏦","alreadySpent":false,"destinationAccount":"بانک ملت",
               "hasUpfrontFee":true,"upfrontFeeAmount":2500000,"upfrontFeeAccount":"بانک ملت",
               "totalRepaymentAmount":620000000,"installmentsCount":36,"installmentAmount":17222222,
               "firstDueDate":"1404/02/20","periodInterval":1,"description":"وام بانکی",
               "reminder":true,"reminderDaysBefore":3,"status":"active","createdAt":"1404/01/20"}""",
        )
        val loanModel = LoanJsonMapper.fromJson(loan, 0)
        assertEquals(36L, loanModel.installmentsCount)
        assertNull(loanModel.extraJson)
        assertEquals(loan, LoanJsonMapper.toJson(loanModel))

        val installment = obj(
            """{"id":173300000000001,"loanId":1733000000000,"loanName":"وام مسکن","loanType":"bank_loan",
               "installmentNumber":1,"totalInstallments":36,"amount":17222222,"dueDate":"1404/02/20",
               "status":"paid","paidDate":"1404/02/19","paidFromAccount":"بانک ملت","transactionId":1733000999999}""",
        )
        val installmentModel = InstallmentJsonMapper.fromJson(installment, 0)
        assertEquals(LegacyId("1733000000000", true), installmentModel.loanId)
        assertEquals(loanModel.id, installmentModel.loanId)
        assertEquals(installment, InstallmentJsonMapper.toJson(installmentModel))
    }

    @Test
    fun budgetFiscalYearShortcutAndRecurringRuleRoundTrip() {
        val budget = obj(
            """{"id":9,"title":"سقف خوراک","category":"اغذیه","period":"monthly","periodYear":1404,
               "periodMonth":2,"periodLabel":"اردیبهشت ۱۴۰۴","limitAmount":40000000,"alertThresholdPercent":80,
               "rollover":false,"status":"active","createdAt":"1404/02/01"}""",
        )
        assertEquals(budget, BudgetJsonMapper.toJson(BudgetJsonMapper.fromJson(budget, 0)))

        val year = obj(
            """{"id":"fy-1405","title":"سال مالی 1405","startDate":"1405/01/01","endDate":"1405/12/29",
               "isClosed":true,"status":"closed","previousFiscalYearId":"fy-1404","closedBy":"auto",
               "closingDocNumber":142,"summary":{"totalIncome":185000000,"totalExpense":112000000,"netProfitLoss":73000000},
               "archivedTransactions":[{"id":991,"amount":1000}]}""",
        )
        val yearModel = FiscalYearJsonMapper.fromJson(year, 0)
        assertEquals(LegacyId("142", true), yearModel.closingDocNumber)
        assertEquals(year, FiscalYearJsonMapper.toJson(yearModel))

        val shortcut = obj(
            """{"id":1733000000001,"name":"نان","type":"expense","amount":"250000","description":"",
               "to":"نان و شیرینی","from":"کارت شتاب","enabled":true}""",
        )
        val shortcutModel = ShortcutJsonMapper.fromJson(shortcut, 0)
        assertEquals("250000", shortcutModel.amount)
        assertEquals(shortcut, ShortcutJsonMapper.toJson(shortcutModel))

        val rule = obj(
            """{"id":4,"title":"اجاره","type":"expense","amount":150000000,"category":"اجاره‌بها",
               "fromAccount":"بانک ملت","frequency":"monthly","intervalValue":1,"dayOfMonth":1,
               "startDate":"1404/01/01","nextDueDate":"1404/03/01","lastExecutionDate":"1404/02/01",
               "totalExecutions":2,"autoCreate":false,"remindDaysBefore":2,"status":"active","createdAt":"1404/01/01"}""",
        )
        assertEquals(rule, RecurringRuleJsonMapper.toJson(RecurringRuleJsonMapper.fromJson(rule, 0)))
    }

    @Test
    fun chequeBankSmsAndProfileRoundTrip() {
        val cheque = obj(
            """{"id":"chk-1","type":"received","sayadNumber":"1234567890123456","person":"علی","bank":"بانک ملی",
               "amount":5000000,"dueDate":"1404/04/10","status":"pending"}""",
        )
        assertEquals(cheque, ChequeJsonMapper.toJson(ChequeJsonMapper.fromJson(cheque, 0)))

        val sms = obj(
            """{"id":"sms-1","rawText":"بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال","type":"expense",
               "amount":1450000,"bankName":"بانک ملت","balance":25800000,"accountNumber":"۴۹۲۱",
               "description":"خرید هایپرمارکت","receivedAt":"امروز ۱۰:۲۵","isRegistered":true,"registeredDocNumber":104}""",
        )
        val smsModel = BankSmsJsonMapper.fromJson(sms, 0)
        assertEquals(1_450_000L, smsModel.amount)
        assertEquals(sms, BankSmsJsonMapper.toJson(smsModel))

        val profile = obj(
            """{"fullName":"شهاب","firstName":"شهاب","lastName":"","mobile":"","email":"","accountType":"personal",
               "avatarColor":"emerald","avatarEmoji":"👤","userCode":"HN-84920","plan":"free",
               "subscriptionStartDate":"۱۴۰۳/۰۱/۱۵","subscriptionDaysLeft":215,"syncStatus":"local"}""",
        )
        val profileModel = UserProfileJsonMapper.fromJson(profile)
        assertEquals("""{"subscriptionStartDate":"۱۴۰۳/۰۱/۱۵","subscriptionDaysLeft":215}""", profileModel.extraJson)
        assertEquals(profile, UserProfileJsonMapper.toJson(profileModel))
    }

    @Test
    fun projectAndFamilyCatalogsKeepOrderNamesAndMeta() {
        val items = """["خانه","سفر شمال",{"legacy":true}]"""
        val entities = CatalogJsonMapper.itemsFromJson(items, "hesabno:projects")
        assertEquals(listOf("خانه", "سفر شمال", null), entities.map { it.name })
        assertEquals(LegacyJson.parseToJsonElement(items), LegacyJson.parseToJsonElement(CatalogJsonMapper.itemsToJson(entities.reversed())))

        val meta = """{"خانه":{"icon":"🏠","description":"هزینه‌های خانه","color":"teal"},"سفر شمال":"🚗"}"""
        val metaEntities = CatalogJsonMapper.metaFromJson(meta, "hesabno:projectMeta")
        assertEquals("🏠", metaEntities[0].icon)
        assertEquals("\"🚗\"", metaEntities[1].valueJson)
        assertEquals(LegacyJson.parseToJsonElement(meta), LegacyJson.parseToJsonElement(CatalogJsonMapper.metaToJson(metaEntities)))
    }

    @Test
    fun nonObjectArrayElementsAreReportedNotDropped() {
        val mapped = mapLegacyArray("""[{"id":1,"amount":10},null,7]""") { o, i -> TransactionJsonMapper.fromJson(o, i) }
        assertEquals(1, mapped.items.size)
        assertEquals(JsonArray(mapped.skipped), LegacyJson.parseToJsonElement("[null,7]"))
    }
}
