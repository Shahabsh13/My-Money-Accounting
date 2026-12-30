package com.maymoney.app.fiscal

import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.FiscalCloseDecision
import com.maymoney.app.domain.model.FiscalCloseRequest
import com.maymoney.app.domain.model.FiscalCloseSnapshot
import com.maymoney.app.domain.model.FiscalWriteResult
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.fiscal.FiscalCloseRules
import com.maymoney.app.domain.usecase.fiscal.FiscalReopenRules
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «بستن سال مالی» اتوماتیک/دستی و «بازگشایی» (فاز C، C-9 بخش ۲) با مخزن و use case واقعی روی جدول‌های درون‌حافظه ([FiscalCloseTestStore])
 * در برابر **کد واقعی** `G4`/`Bq` کامپوننت `Lq` (`app/src/test/resources/fiscal/js-fiscal-close-fixtures.json`، مولد
 * `tools/js/native-fiscal-write-fixtures.cjs`، تازگی `tests/native-fiscal-write-fixtures.test.cjs`). هرجا Native عمداً فرق دارد (B128–B136؛
 * ممیزی «فاز C — C-9») رفتار WebView به‌عنوان واگرایی ثبت‌شده و نتیجهٔ اصلاح‌شدهٔ Native صریح سنجیده می‌شود.
 */
class FiscalCloseRulesTest {
    private val fixture = FiscalCloseTestStore.closeFixture

    private fun scenario(name: String): JsonObject = fixture["scenarios"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == name }

    private fun lastStep(name: String): JsonObject = scenario(name)["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject

    private fun webBalances(after: JsonObject): Map<String, Long> =
        after["balances"]!!.jsonArray.associate { it.jsonArray[0].jsonPrimitive.content to it.jsonArray[1].jsonPrimitive.longOrNull!! }

    private fun store(scenario: String = "main", years: String? = FiscalCloseTestStore.seedYears(scenario), active: String? = FiscalCloseTestStore.seedActive(scenario)) =
        FiscalCloseTestStore(years, active, scenario)

    private fun JsonObject.s(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

    private fun year(years: JsonArray, id: String): JsonObject = years.map { it.jsonObject }.first { it.s("id") == id }

    private val shared = listOf(
        "id", "title", "startDate", "endDate", "isClosed", "status", "previousFiscalYearId", "closedAt", "closedBy", "closingDocNumber",
        "openingDocNumber", "closingNotes", "nextFiscalYearId",
    )

    private fun auto(st: FiscalCloseTestStore): FiscalWriteResult = runBlocking { st.useCase.close(FiscalCloseRequest(FiscalCloseRequest.AUTO), st.today) }

    @Test
    fun autoCloseMatchesTheRealG4AndCarriesBalancesOnlyThroughInitialBalance() {
        val web = lastStep("auto-close")
        val st = store()
        val before = st.balancesByName()
        val original = st.transactionsJson()
        val originalAccounts = st.accountsJson()
        val result = auto(st)
        assertEquals(FiscalWriteResult.Saved(web["toasts"]!!.jsonArray[0].jsonPrimitive.content), result)
        assertEquals(web.s("activeId"), st.values["hesabno:active_fiscal_year_id"])
        val webYears = web["fiscalYears"]!!.jsonArray
        val years = st.yearsJson()
        assertEquals(webYears.map { it.jsonObject.s("id") }, years.map { it.jsonObject.s("id") })
        for (id in listOf("fy-1406", "fy-1405")) {
            for (key in shared) assertEquals("$id.$key", year(webYears, id)[key], year(years, id)[key])
        }
        // سال‌های دیگر دست نخورده.
        for (id in listOf("fy-1404", "fy-1403", "fy-summer", "fy-x")) assertEquals(id, year(webYears, id), year(years, id))

        val webClosed = year(webYears, "fy-1405")
        val closed = year(years, "fy-1405")
        val webSummary = webClosed["summary"]!!.jsonObject
        val summary = closed["summary"]!!.jsonObject
        for (key in listOf("profitDestinationAccount", "totalPermanentTransferred", "permanentAccounts", "closingDate", "totalIncome")) {
            assertEquals(key, webSummary[key], summary[key])
        }
        // B131/B133/B134: WebView هزینه ۵۶٬۴۴۷٬۰۰۰ (والد و فرزند دوبار، غیرفعال بیرون) و سود ۱۵۵٬۰۲۳٬۰۰۰؛ Native ۵۵٬۸۲۷٬۰۰۰ و ۱۵۵٬۶۴۳٬۰۰۰.
        assertEquals(56_447_000L, webSummary["totalExpense"]!!.jsonPrimitive.longOrNull)
        assertEquals(155_023_000L, webSummary["netProfitLoss"]!!.jsonPrimitive.longOrNull)
        assertEquals(55_827_000L, summary["totalExpense"]!!.jsonPrimitive.longOrNull)
        assertEquals(155_643_000L, summary["netProfitLoss"]!!.jsonPrimitive.longOrNull)
        assertEquals(12, webSummary["temporaryAccounts"]!!.jsonArray.size)
        assertEquals(13, summary["temporaryAccounts"]!!.jsonArray.size)

        // بایگانی: همهٔ اسناد اصلی بی‌اتلاف + سند اختتامیه (مبلغ Native = سود Native).
        val webArchive = webClosed["archivedTransactions"]!!.jsonArray
        val archive = closed["archivedTransactions"]!!.jsonArray
        assertEquals(webArchive.size, archive.size)
        assertEquals(JsonArray(webArchive.dropLast(1)), JsonArray(archive.dropLast(1)))
        assertEquals(original, JsonArray(archive.dropLast(1)))
        val webDoc = webArchive.last().jsonObject
        val doc = archive.last().jsonObject
        for (key in listOf("id", "documentNumber", "title", "category", "account", "type", "date", "time", "notes")) assertEquals(key, webDoc[key], doc[key])
        assertEquals(155_023_000L, webDoc["amount"]!!.jsonPrimitive.longOrNull)
        assertEquals(155_643_000L, doc["amount"]!!.jsonPrimitive.longOrNull)
        assertEquals(webClosed["archivedAccounts"], closed["archivedAccounts"])
        assertEquals(originalAccounts, closed["archivedAccounts"])

        // B128: WebView سند افتتاحیهٔ زنده دارد و «ملت» −۱۳٬۹۵۰٬۰۰۰ می‌شود؛ Native بی سند زنده، سند افتتاحیه رکورد سال تازه است.
        val webLive = web["transactions"]!!.jsonArray
        assertEquals(1, webLive.size)
        assertEquals(-13_950_000L, webBalances(web)["ملت"])
        assertEquals(0, st.transactions.size)
        val opening = year(years, "fy-1406")["openingDocument"]!!.jsonObject
        for ((key, value) in webLive[0].jsonObject) assertEquals("opening.$key", value, opening[key])
        assertEquals(summary["permanentAccounts"], opening["lines"])
        val after = st.balancesByName()
        val accounts = st.accountList()
        for (a in accounts) {
            val name = a.name ?: continue
            val expected = when {
                FiscalCloseRules.isTemporary(a.group) -> 0L
                name == "سود (زیان) انباشته" -> before[name]!! + 155_643_000L
                else -> before[name]!!
            }
            assertEquals(name, expected, after[name])
        }
        assertEquals(164_719_000L, after["ملت"])
        assertEquals(155_023_000L, webBalances(web)["سود (زیان) انباشته"])
        assertEquals(155_643_000L, after["سود (زیان) انباشته"])
    }

    @Test
    fun reopenRestoresTheYearExactlyAndDropsItsClosingDocument() {
        val web = lastStep("auto-close-reopen")
        val st = store()
        val years = st.yearsJson()
        val transactions = st.transactionsJson()
        val accounts = st.accountsJson()
        val before = st.balancesByName()
        auto(st)
        val checks = runBlocking { st.useCase.reopenChecks(st.today) }
        val position = st.years.first { it.jsId == "fy-1405" }.position
        assertNull(checks[position]!!.message)
        val result = runBlocking { st.useCase.reopen(position, st.today) }
        assertEquals(FiscalWriteResult.Saved(web["toasts"]!!.jsonArray[0].jsonPrimitive.content), result)
        // B130: WebView ۴۰ سند (سند اختتامیه زنده ⇒ حساب سرمایه ۱۵۵٬۰۲۳٬۰۰۰) و سال ۱۴۰۶ «بسته» بی بایگانی می‌ماند.
        assertEquals(40, web["transactions"]!!.jsonArray.size)
        assertEquals(155_023_000L, webBalances(web)["سود (زیان) انباشته"])
        assertEquals(true, (year(web["fiscalYears"]!!.jsonArray, "fy-1406")["isClosed"] as JsonPrimitive).content.toBoolean())
        // Native: دقیقاً همان دادهٔ پیش از بستن.
        assertEquals(transactions, st.transactionsJson())
        assertEquals(accounts, st.accountsJson())
        assertEquals(years.map { it.jsonObject }.toSet(), st.yearsJson().map { it.jsonObject }.toSet())
        assertEquals(years.map { it.jsonObject.s("id") }, st.yearsJson().map { it.jsonObject.s("id") })
        assertEquals("fy-1405", st.values["hesabno:active_fiscal_year_id"])
        assertEquals(before, st.balancesByName())
        assertEquals(0L, st.balancesByName()["سود (زیان) انباشته"])
    }

    @Test
    fun reopenIsBlockedWhileTheNextYearHasDocumentsAndNothingIsLost() {
        val web = lastStep("reopen-after-new-document")
        // WebView: سند ۶۰۰۱ (ثبت‌شده پس از بستن) با بازگشایی از بین می‌رود.
        assertFalse(web["transactions"]!!.jsonArray.any { it.jsonObject.s("id") == "6001" })
        val st = store()
        auto(st)
        val later = TransactionJsonMapper.fromJson(
            scenario("reopen-after-new-document")["steps"]!!.jsonArray[4].jsonObject["arg"]!!.jsonObject, 0,
        )
        st.insert(later)
        val position = st.years.first { it.jsId == "fy-1405" }.position
        val message = FiscalReopenRules.successorHasDocuments("سال مالی 1406", 1)
        assertEquals(message, runBlocking { st.useCase.reopenChecks(st.today) }[position]!!.message)
        val writes = st.writes
        val result = runBlocking { st.useCase.reopen(position, st.today) }
        assertEquals(FiscalWriteResult.Refused("خطا در بازگشایی: $message"), result)
        assertEquals(writes, st.writes)
        assertEquals(listOf("6001"), st.transactions.map { it.jsId })
        // فقط آخرین سال بسته: ۱۴۰۴ (بسته پیش‌تر) قابل بازگشایی نیست.
        val older = st.years.first { it.jsId == "fy-1404" }.position
        assertEquals(FiscalReopenRules.notLatest("سال مالی 1405"), runBlocking { st.useCase.reopenChecks(st.today) }[older]!!.message)
    }

    @Test
    fun reopenIsBlockedWhenAccountsChangedAfterTheClose() {
        val st = store()
        auto(st)
        val i = st.accounts.indexOfFirst { it.name == "ملت" }
        st.accounts[i] = st.accounts[i].copy(initialBalance = 1L)
        val position = st.years.first { it.jsId == "fy-1405" }.position
        assertEquals(FiscalReopenRules.ACCOUNTS_CHANGED, runBlocking { st.useCase.reopenChecks(st.today) }[position]!!.message)
        // B159 (تصمیم مالک ۲۰۲۶-۱۲-۳۰ ساعت ۰۷:۱۸، تفاوت عمدی با B129 پیشین): تغییر نام تنها دیگر بازگشایی را مسدود نمی‌کند؛ اسناد
        // بایگانی سال بسته از B156 با شناسهٔ سرفصل پیوند دارند. تغییر ماندهٔ اولیه (بالا) همچنان مسدود می‌کند.
        st.accounts[i] = st.accounts[i].copy(initialBalance = 164_719_000L, name = "ملت تازه")
        assertNull(runBlocking { st.useCase.reopenChecks(st.today) }[position]!!.message)
        val result = runBlocking { st.useCase.reopen(position, st.today) }
        assertTrue(result.toString(), result is FiscalWriteResult.Saved)
        // نام تازه می‌ماند (بازگشایی فقط ماندهٔ اولیهٔ بایگانی را برمی‌گرداند، نه نام کهنه).
        assertTrue(st.accounts.any { it.name == "ملت تازه" })
        assertFalse(st.accounts.any { it.name == "ملت" })
    }

    @Test
    fun reopenIsStillBlockedWhenAnAccountWasRegroupedOrDeleted() {
        val st = store()
        auto(st)
        val i = st.accounts.indexOfFirst { it.name == "ملت" }
        val position = st.years.first { it.jsId == "fy-1405" }.position
        st.accounts[i] = st.accounts[i].copy(group = "cash")
        assertEquals(FiscalReopenRules.ACCOUNTS_CHANGED, runBlocking { st.useCase.reopenChecks(st.today) }[position]!!.message)
    }

    @Test
    fun manualCloseMatchesTheRealWizardSubmit() {
        val web = lastStep("manual-close")
        val st = store()
        val before = st.balancesByName()
        val request = FiscalCloseRequest(
            mode = FiscalCloseRequest.MANUAL, closingDate = "1405/12/28", closingNotes = "بستن آزمایشی", profitDestinationAccount = "سرمایه اولیه",
            newYearTitle = "سال مالی ۱۴۰۶ آزمایشی", newYearStartDate = "1406/01/01", newYearEndDate = "1406/06/31",
        )
        val result = runBlocking { st.useCase.close(request, st.today) }
        assertEquals(FiscalWriteResult.Saved(web["toasts"]!!.jsonArray[0].jsonPrimitive.content), result)
        val webYears = web["fiscalYears"]!!.jsonArray
        val years = st.yearsJson()
        for (id in listOf("fy-1406", "fy-1405")) for (key in shared) assertEquals("$id.$key", year(webYears, id)[key], year(years, id)[key])
        assertEquals("1405/12/28 23:59", year(years, "fy-1405").s("closedAt"))
        assertEquals(year(webYears, "fy-1405")["summary"]!!.jsonObject["profitDestinationAccount"], year(years, "fy-1405")["summary"]!!.jsonObject["profitDestinationAccount"])
        assertEquals(135_023_000L, webBalances(web)["سرمایه اولیه"])
        assertEquals(before["سرمایه اولیه"]!! + 155_643_000L, st.balancesByName()["سرمایه اولیه"])
        assertEquals(before["ملت"], st.balancesByName()["ملت"])
        assertEquals(0L, st.balancesByName()["سود (زیان) انباشته"])
    }

    @Test
    fun missingProfitDestinationIsRefusedWithoutWriting() {
        val web = lastStep("manual-missing-destination")
        // WebView: سود روی «آورده نقدی» ناموجود می‌رود و از دفتر گم می‌شود.
        assertEquals(-20_000_000L, webBalances(web)["سرمایه اولیه"])
        assertEquals(0L, webBalances(web)["سود (زیان) انباشته"])
        val st = store()
        val years = st.yearsJson()
        val result = runBlocking { st.useCase.close(FiscalCloseRequest(FiscalCloseRequest.MANUAL, profitDestinationAccount = "آورده نقدی"), st.today) }
        assertEquals(FiscalWriteResult.Refused(FiscalCloseRules.MANUAL_ERROR_PREFIX + FiscalCloseRules.missingDestination("آورده نقدی")), result)
        assertEquals(0, st.writes)
        assertEquals(years, st.yearsJson())
        assertEquals(39, st.transactions.size)
    }

    @Test
    fun lossClosesWithAnExpenseClosingDocumentAndSignedNet() {
        val web = lastStep("auto-close-loss")
        val st = store("loss")
        val before = st.balancesByName()
        auto(st)
        val webClosed = year(web["fiscalYears"]!!.jsonArray, "fy-1405")
        val closed = year(st.yearsJson(), "fy-1405")
        val doc = closed["archivedTransactions"]!!.jsonArray.last().jsonObject
        assertEquals(webClosed["archivedTransactions"]!!.jsonArray.last().jsonObject["type"], doc["type"])
        assertEquals("expense", doc.s("type"))
        assertEquals(-244_977_000L, webClosed["summary"]!!.jsonObject["netProfitLoss"]!!.jsonPrimitive.longOrNull)
        assertEquals(-244_357_000L, closed["summary"]!!.jsonObject["netProfitLoss"]!!.jsonPrimitive.longOrNull)
        assertEquals(244_357_000L, doc["amount"]!!.jsonPrimitive.longOrNull)
        assertEquals(-244_977_000L, webBalances(web)["سود (زیان) انباشته"])
        assertEquals(-244_357_000L, st.balancesByName()["سود (زیان) انباشته"])
        assertEquals(before["ملت"], st.balancesByName()["ملت"])
    }

    @Test
    fun anAlreadyClosedActiveYearIsNeverClosedAgain() {
        assertEquals(true, (lastStep("all-closed-bar")["autoCloseOpen"] as JsonPrimitive).content.toBoolean())
        val seed = scenario("all-closed-bar")["seed"]!!.jsonObject
        val st = FiscalCloseTestStore(seed.s("hesabno:fiscal_years"), seed.s("hesabno:active_fiscal_year_id"))
        assertEquals(FiscalWriteResult.Refused(FiscalCloseRules.AUTO_ERROR_PREFIX + FiscalCloseRules.ALL_CLOSED), auto(st))
        assertEquals(0, st.writes)
    }

    @Test
    fun anExistingPeriodWithTheNewYearIdIsKept() {
        val extra = """{"id":"fy-1406","title":"پیش‌ساخته","startDate":"1406/01/01","endDate":"1406/12/29","isClosed":false,"status":"closed"}"""
        val seed = FiscalCloseTestStore.seedYears().trimEnd().removeSuffix("]") + ",$extra]"
        val st = FiscalCloseTestStore(seed, "fy-1405")
        auto(st)
        val ids = st.yearsJson().map { it.jsonObject.s("id") }
        assertEquals("fy-1406-5000", ids[0])
        assertTrue("fy-1406" in ids)
        assertEquals("fy-1406-5000", st.values["hesabno:active_fiscal_year_id"])
    }

    @Test
    fun aBranchMixingTemporaryAndPermanentAccountsIsRefused() {
        fun account(id: Int, name: String, group: String, parent: Int?, initial: Long?) = Account(
            sourceKey = FiscalCloseTestStore.KEY, position = id, id = LegacyId(id.toString(), true), group = group, code = null, name = name,
            picture = null, parentId = parent?.let { LegacyId(it.toString(), true) }, active = true, pinned = null, system = null, locked = null,
            initialBalance = initial, nature = null, extraJson = null,
        )
        val accounts = listOf(
            account(0, "هزینهٔ والد", "expense", null, null),
            account(1, "بانک فرزند", "bank", 0, 1_000L),
            account(2, "سود (زیان) انباشته", "equity", null, 0L),
        )
        val balances: List<AccountBalance> = LedgerBalanceCalculator.balancesForAll(accounts, emptyList())
        val snapshot = FiscalCloseSnapshot(emptyList(), null, accounts, emptyList(), emptyMap(), balances, emptySet())
        val decision = FiscalCloseRules.plan(snapshot, FiscalCloseRequest(FiscalCloseRequest.AUTO), "1405/09/22", 1L)
        assertEquals(FiscalCloseDecision.Refuse(FiscalCloseRules.STRUCTURE_MISMATCH), decision)
    }

    @Test
    fun ownBalancesSumToTheTreeBalanceOfEachBranch() {
        val st = store()
        val accounts = st.accountList()
        val balances = st.balances()
        val own = FiscalCloseRules.ownBalances(accounts, balances)
        val food = accounts.indexOfFirst { it.name == "خوراک" }
        val bread = accounts.indexOfFirst { it.name == "نان و لبنیات" }
        assertEquals(5_890_000L, balances[food].balance)
        assertEquals(4_570_000L, own[food])
        assertEquals(1_320_000L, own[bread])
        assertEquals(40L, FiscalCloseRules.nextDocumentNumber(st.transactionList()))
        @Suppress("UNUSED_VARIABLE") val unused: JsonElement = LegacyJson.parseToJsonElement("1")
    }
}
