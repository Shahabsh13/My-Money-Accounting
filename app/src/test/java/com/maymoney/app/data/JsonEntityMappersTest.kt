package com.maymoney.app.data

import com.maymoney.app.data.json.DataJson
import com.maymoney.app.data.mapper.AccountMapper
import com.maymoney.app.data.mapper.BankSmsMapper
import com.maymoney.app.data.mapper.BudgetMapper
import com.maymoney.app.data.mapper.CatalogMapper
import com.maymoney.app.data.mapper.ChequeMapper
import com.maymoney.app.data.mapper.FiscalYearMapper
import com.maymoney.app.data.mapper.InstallmentMapper
import com.maymoney.app.data.mapper.LoanMapper
import com.maymoney.app.data.mapper.RecurringRuleMapper
import com.maymoney.app.data.mapper.ShortcutMapper
import com.maymoney.app.data.mapper.TransactionMapper
import com.maymoney.app.data.mapper.UserProfileMapper
import com.maymoney.app.data.mapper.mapArray
import com.maymoney.app.data.mapper.toArrayJson
import java.io.File
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * نمونه‌ها عیناً به شکل اشیایی‌اند که باندل WebView در localStorage می‌نویسد (067-inline.js و
 * اسکریپت‌های asset). هر آزمون رفت‌وبرگشت JSON → Entity → JSON را بدون اتلاف بررسی می‌کند.
 */
class JsonEntityMappersTest {

    private fun obj(json: String): JsonObject = DataJson.parseToJsonElement(json).jsonObject

    @Test
    fun accountRoundTripKeepsNumericIdsNullParentAndUnknownFields() {
        val source = obj(
            """{"id":2,"group":"expense","code":"50101","name":"خرید روزانه و سوپرمارکت","picture":"🛒",
               "parentId":1,"active":true,"pinned":false,"system":false,"locked":true,"initialBalance":0,
               "legacyColor":"teal"}""",
        )
        val entity = AccountMapper.fromJson(source, 0)
        assertEquals("2", entity.jsId)
        assertEquals(true, entity.jsIdIsNumber)
        assertEquals("1", entity.parentId)
        assertEquals("expense", entity.group)
        assertEquals(0L, entity.initialBalance)
        assertEquals("""{"legacyColor":"teal"}""", entity.extraJson)
        assertEquals(source, AccountMapper.toJson(entity))

        val root = obj("""{"id":"acc-gd","name":"بانک پاسارگاد","parentId":null}""")
        val rootEntity = AccountMapper.fromJson(root, 1, "hesabno:accounts")
        assertEquals(false, rootEntity.jsIdIsNumber)
        assertNull(rootEntity.parentId)
        assertEquals("hesabno:accounts", rootEntity.sourceKey)
        assertEquals(root, AccountMapper.toJson(rootEntity))
    }

    @Test
    fun allDefaultAccountsFromTheWebViewSeedRoundTripWithoutExtraFields() {
        val script = listOf(
            "src/main/assets/src/scripts/000-default-accounts.js",
            "app/src/main/assets/src/scripts/000-default-accounts.js",
        ).map(::File).first { it.exists() }.readText()
        val start = script.indexOf("var DEFAULTS = ") + "var DEFAULTS = ".length
        val end = script.indexOf("];", start) + 1
        val defaults = script.substring(start, end)

        val mapped = mapArray(defaults) { o, i -> AccountMapper.fromJson(o, i) }
        assertEquals(197, mapped.items.size)
        assertTrue(mapped.skipped.isEmpty())
        assertTrue(mapped.items.all { it.locked == true && it.jsIdIsNumber == true })
        // سرفصل‌های ریشه `parentId: null` صریح دارند؛ این null عمداً در extraJson می‌ماند تا
        // «کلید با مقدار null» از «کلید ناموجود» قابل‌تشخیص بماند. هیچ کلید دیگری نباید آن‌جا برود.
        assertTrue(mapped.items.all { it.extraJson == null || it.extraJson == """{"parentId":null}""" })
        assertTrue(mapped.items.any { it.extraJson == """{"parentId":null}""" && it.parentId == null })
        assertEquals(
            DataJson.parseToJsonElement(defaults),
            DataJson.parseToJsonElement(toArrayJson(mapped.items.map(AccountMapper::toJson))),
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
        val entity = TransactionMapper.fromJson(source, 3)
        assertEquals(3, entity.position)
        assertEquals(85_000_000L, entity.amount)
        assertEquals("1404/02/15", entity.date)
        assertEquals("105", entity.documentNumber)
        assertTrue(entity.hasCheck)
        assertEquals("pending", entity.checkStatus)
        assertEquals("""{"issuerNote":"x"}""", entity.checkExtraJson)
        assertNull(entity.extraJson)
        assertEquals(source, TransactionMapper.toJson(entity))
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
        val entity = TransactionMapper.fromJson(source, 0)
        assertEquals(false, entity.documentNumberIsNumber)
        assertEquals(true, entity.reversalOfDocNumberIsNumber)
        assertNull(entity.reversedByDocNumber)
        assertEquals("""{"reversedByDocNumber":null}""", entity.extraJson)
        assertTrue(entity.compoundSourcesJson!!.contains("src-2-0.7"))
        assertFalse(entity.hasCheck)
        assertEquals(source, TransactionMapper.toJson(entity))
    }

    @Test
    fun valuesWithUnexpectedTypesStayInExtraJsonInsteadOfBeingCoerced() {
        val source = obj(
            """{"id":5,"amount":1250000.5,"date":14040101,"isCompound":"true","feeAmount":"12000",
               "check":null,"title":null}""",
        )
        val entity = TransactionMapper.fromJson(source, 0)
        assertNull(entity.amount)
        assertNull(entity.date)
        assertNull(entity.isCompound)
        assertNull(entity.feeAmount)
        assertFalse(entity.hasCheck)
        assertEquals(source, TransactionMapper.toJson(entity))
        assertEquals(source, obj(entity.extraJson!!).let { extra -> JsonObject(extra + ("id" to source["id"]!!)) })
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
        val loanEntity = LoanMapper.fromJson(loan, 0)
        assertEquals(36L, loanEntity.installmentsCount)
        assertNull(loanEntity.extraJson)
        assertEquals(loan, LoanMapper.toJson(loanEntity))

        val installment = obj(
            """{"id":173300000000001,"loanId":1733000000000,"loanName":"وام مسکن","loanType":"bank_loan",
               "installmentNumber":1,"totalInstallments":36,"amount":17222222,"dueDate":"1404/02/20",
               "status":"paid","paidDate":"1404/02/19","paidFromAccount":"بانک ملت","transactionId":1733000999999}""",
        )
        val installmentEntity = InstallmentMapper.fromJson(installment, 0)
        assertEquals("1733000000000", installmentEntity.loanId)
        assertEquals(loanEntity.jsId, installmentEntity.loanId)
        assertEquals(installment, InstallmentMapper.toJson(installmentEntity))
    }

    @Test
    fun budgetFiscalYearShortcutAndRecurringRuleRoundTrip() {
        val budget = obj(
            """{"id":9,"title":"سقف خوراک","category":"اغذیه","period":"monthly","periodYear":1404,
               "periodMonth":2,"periodLabel":"اردیبهشت ۱۴۰۴","limitAmount":40000000,"alertThresholdPercent":80,
               "rollover":false,"status":"active","createdAt":"1404/02/01"}""",
        )
        assertEquals(budget, BudgetMapper.toJson(BudgetMapper.fromJson(budget, 0)))

        val year = obj(
            """{"id":"fy-1405","title":"سال مالی 1405","startDate":"1405/01/01","endDate":"1405/12/29",
               "isClosed":true,"status":"closed","previousFiscalYearId":"fy-1404","closedBy":"auto",
               "closingDocNumber":142,"summary":{"totalIncome":185000000,"totalExpense":112000000,"netProfitLoss":73000000},
               "archivedTransactions":[{"id":991,"amount":1000}]}""",
        )
        val yearEntity = FiscalYearMapper.fromJson(year, 0)
        assertEquals(true, yearEntity.closingDocNumberIsNumber)
        assertEquals(year, FiscalYearMapper.toJson(yearEntity))

        val shortcut = obj(
            """{"id":1733000000001,"name":"نان","type":"expense","amount":"250000","description":"",
               "to":"نان و شیرینی","from":"کارت شتاب","enabled":true}""",
        )
        val shortcutEntity = ShortcutMapper.fromJson(shortcut, 0)
        assertEquals("250000", shortcutEntity.amount)
        assertEquals(shortcut, ShortcutMapper.toJson(shortcutEntity))

        val rule = obj(
            """{"id":4,"title":"اجاره","type":"expense","amount":150000000,"category":"اجاره‌بها",
               "fromAccount":"بانک ملت","frequency":"monthly","intervalValue":1,"dayOfMonth":1,
               "startDate":"1404/01/01","nextDueDate":"1404/03/01","lastExecutionDate":"1404/02/01",
               "totalExecutions":2,"autoCreate":false,"remindDaysBefore":2,"status":"active","createdAt":"1404/01/01"}""",
        )
        assertEquals(rule, RecurringRuleMapper.toJson(RecurringRuleMapper.fromJson(rule, 0)))
    }

    @Test
    fun chequeBankSmsAndProfileRoundTrip() {
        val cheque = obj(
            """{"id":"chk-1","type":"received","sayadNumber":"1234567890123456","person":"علی","bank":"بانک ملی",
               "amount":5000000,"dueDate":"1404/04/10","status":"pending"}""",
        )
        assertEquals(cheque, ChequeMapper.toJson(ChequeMapper.fromJson(cheque, 0)))

        val sms = obj(
            """{"id":"sms-1","rawText":"بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال","type":"expense",
               "amount":1450000,"bankName":"بانک ملت","balance":25800000,"accountNumber":"۴۹۲۱",
               "description":"خرید هایپرمارکت","receivedAt":"امروز ۱۰:۲۵","isRegistered":true,"registeredDocNumber":104}""",
        )
        val smsEntity = BankSmsMapper.fromJson(sms, 0)
        assertEquals(1_450_000L, smsEntity.amount)
        assertEquals(sms, BankSmsMapper.toJson(smsEntity))

        val profile = obj(
            """{"fullName":"شهاب","firstName":"شهاب","lastName":"","mobile":"","email":"","accountType":"personal",
               "avatarColor":"emerald","avatarEmoji":"👤","userCode":"HN-84920","plan":"free",
               "subscriptionStartDate":"۱۴۰۳/۰۱/۱۵","subscriptionDaysLeft":215,"syncStatus":"local"}""",
        )
        val profileEntity = UserProfileMapper.fromJson(profile)
        assertEquals("""{"subscriptionStartDate":"۱۴۰۳/۰۱/۱۵","subscriptionDaysLeft":215}""", profileEntity.extraJson)
        assertEquals(profile, UserProfileMapper.toJson(profileEntity))
    }

    @Test
    fun projectAndFamilyCatalogsKeepOrderNamesAndMeta() {
        val items = """["خانه","سفر شمال",{"legacy":true}]"""
        val entities = CatalogMapper.itemsFromJson(items, "hesabno:projects")
        assertEquals(listOf("خانه", "سفر شمال", null), entities.map { it.name })
        assertEquals(DataJson.parseToJsonElement(items), DataJson.parseToJsonElement(CatalogMapper.itemsToJson(entities.reversed())))

        val meta = """{"خانه":{"icon":"🏠","description":"هزینه‌های خانه","color":"teal"},"سفر شمال":"🚗"}"""
        val metaEntities = CatalogMapper.metaFromJson(meta, "hesabno:projectMeta")
        assertEquals("🏠", metaEntities[0].icon)
        assertEquals("\"🚗\"", metaEntities[1].valueJson)
        assertEquals(DataJson.parseToJsonElement(meta), DataJson.parseToJsonElement(CatalogMapper.metaToJson(metaEntities)))
    }

    @Test
    fun nonObjectArrayElementsAreReportedNotDropped() {
        val mapped = mapArray("""[{"id":1,"amount":10},null,7]""") { o, i -> TransactionMapper.fromJson(o, i) }
        assertEquals(1, mapped.items.size)
        assertEquals(JsonArray(mapped.skipped), DataJson.parseToJsonElement("[null,7]"))
    }

    @Test
    fun nativeDatabaseUsesItsOwnFileAndNeverTheWebViewStore() {
        assertEquals("maymoney_native.db", AppDatabase.DATABASE_NAME)
        assertFalse(AppDatabase.DATABASE_NAME == AppDatabase.LEGACY_WEBVIEW_DATABASE_NAME)
    }
}
