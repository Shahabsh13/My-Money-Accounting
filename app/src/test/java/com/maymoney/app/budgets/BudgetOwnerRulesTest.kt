package com.maymoney.app.budgets

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.BudgetPageMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BudgetPageSource
import com.maymoney.app.domain.model.BudgetStatusLevel
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.usecase.budgets.BudgetPageRules
import com.maymoney.app.domain.usecase.budgets.BudgetWriteRules
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * دو تصمیم مالک 2026-12-22 برای «بودجه‌بندی هوشمند» (فاز C، C-6) — **تفاوت‌های عمدی با WebView**؛ آزمون‌های تفاضلی در برابر JS
 * (`BudgetWriteRulesTest`، `BudgetPageRulesTest.checkView`) برای همهٔ رفتارهای دیگر بی‌تغییر می‌مانند:
 * - B58: پایهٔ مدل ۵۰-۳۰-۲۰ درآمد **ماه جاری** با تفکیک‌گر صفحه است ([BudgetPageRules.monthIncome])، نه جمع `amount` همهٔ اسناد درآمد؛
 * - B59: «آستانه هشدار مصرف» ذخیره‌شده رنگ کارت را تعیین می‌کند ([BudgetPageRules.level] با آستانه).
 * دادهٔ `budgets/budgets-reference.json` (امروز ۱۴۰۵/۰۹/۲۰).
 */
class BudgetOwnerRulesTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/budgets/budgets-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val today = fixture["today"]!!.jsonPrimitive.content
    private val documents: List<LedgerDocument> = fixture["transactions"]!!.jsonArray
        .mapIndexed { i, o -> LedgerDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
    private val accounts: List<Account> = fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    private val budgets = fixture["budget"]!!.jsonObject["budgets"]!!.jsonArray
        .mapIndexed { i, o -> BudgetPageMapper.record(BudgetJsonMapper.fromJson(o.jsonObject, i)) }

    private fun source(docs: List<LedgerDocument> = documents) = BudgetPageSource(emptyList(), docs, accounts, today)

    @Test
    fun b58ModelIncomeIsThisMonthsIncomeFromThePageSplitter() {
        // آذر ۱۴۰۵: حقوق ۴۵٬۰۰۰٬۰۰۰ + سند مرکب (فروش ۴٬۰۰۰٬۰۰۰ + سود سپرده ۱٬۰۰۰٬۰۰۰) + فروش ۹۵۰٬۰۰۰ + سود سپرده ۱۵۰٬۰۰۰.
        // نیستند: برگشت «حمل و نقل» (هزینه)، رسید برگشت وجه، درآمد از شخص «علی»، و درآمد ماه‌های دیگر.
        assertEquals(51_100_000L, BudgetPageRules.monthIncome(source()))
        // WebView (`a.filter(type === "income")` همهٔ زمان‌ها) ۲۱۳٬۹۰۰٬۰۰۰ می‌گرفت.
        val webView = fixture["transactions"]!!.jsonArray.map { it.jsonObject }
            .filter { it["type"]?.jsonPrimitive?.content == "income" }
            .sumOf { it["amount"]!!.jsonPrimitive.content.toLong() }
        assertEquals(213_900_000L, webView)

        // چک برگشتی (خنثی‌شده) درآمد نمی‌آورد.
        val salary = documents.single { it.date == "1405/09/01" }
        val bounced = salary.copy(position = 99, date = "1405/09/19", hasCheck = true, checkStatus = "bounced", method = "check")
        assertEquals(51_100_000L, BudgetPageRules.monthIncome(source(documents + bounced)))
        // همان سند بی چک شمرده می‌شود.
        assertEquals(96_100_000L, BudgetPageRules.monthIncome(source(documents + salary.copy(position = 99, date = "1405/09/19"))))

        // مدل با درآمد ماه: کل = round(F×.5) + round(F×.3).
        val ids = listOf(1L, 2L, 3L, 4L)
        val model = BudgetWriteRules.model(BudgetPageRules.monthIncome(source()), "1405", "09", today, ids)
        assertEquals(25_550_000L + 15_330_000L, model[0].limitAmount)
        // بی درآمد در ماه ⇒ پیش‌فرض WebView ۳۵۰٬۰۰۰٬۰۰۰.
        val noIncome = documents.filter { !(it.date ?: "").startsWith("1405/09") || it.type != "income" }
        assertEquals(0L, BudgetPageRules.monthIncome(source(noIncome)))
        assertEquals(175_000_000L + 105_000_000L, BudgetWriteRules.model(0L, "1405", "09", today, ids)[0].limitAmount)
    }

    @Test
    fun b59SavedThresholdDrivesTheCardColour() {
        fun l(percent: Long, threshold: Long?) = BudgetPageRules.level(percent, threshold)
        // آستانهٔ ۸۰ (پیش‌فرض فرم): هشدار از ۸۰٪؛ مرز ۹۰ می‌ماند؛ بالای ۱۰۰ قرمز.
        assertEquals(BudgetStatusLevel.SAFE, l(79, 80))
        assertEquals(BudgetStatusLevel.MANAGE, l(80, 80))
        assertEquals(BudgetStatusLevel.MANAGE, l(90, 80))
        assertEquals(BudgetStatusLevel.NEAR_LIMIT, l(91, 80))
        assertEquals(BudgetStatusLevel.NEAR_LIMIT, l(100, 80))
        assertEquals(BudgetStatusLevel.OVER, l(101, 80))
        // آستانهٔ ۵۰: هشدار زودتر از ۷۰ ثابت WebView.
        assertEquals(BudgetStatusLevel.SAFE, l(49, 50))
        assertEquals(BudgetStatusLevel.MANAGE, l(60, 50))
        // آستانهٔ ۹۰ و ۹۵: مرز ۹۰ حذف ⇒ از آستانه تا ۱۰۰ رنگ هشدار اول.
        assertEquals(BudgetStatusLevel.SAFE, l(89, 90))
        assertEquals(BudgetStatusLevel.MANAGE, l(95, 90))
        assertEquals(BudgetStatusLevel.SAFE, l(94, 95))
        assertEquals(BudgetStatusLevel.MANAGE, l(100, 95))
        assertEquals(BudgetStatusLevel.OVER, l(125, 95))
        // بی آستانه یا آستانهٔ بیرون ۱…۱۰۰ ⇒ همان `ae` WebView (۷۰/۹۰/۱۰۰).
        for (t in listOf<Long?>(null, 0L, 150L)) {
            assertEquals(BudgetStatusLevel.SAFE, l(70, t))
            assertEquals(BudgetStatusLevel.MANAGE, l(71, t))
            assertEquals(BudgetStatusLevel.NEAR_LIMIT, l(91, t))
            assertEquals(BudgetStatusLevel.OVER, l(101, t))
        }

        // صفحه: همهٔ بودجه‌های fixture آستانهٔ ۸۰ دارند؛ فقط کارت ۷۲٪ رنگ عوض می‌کند (WebView کهربایی ⇒ Native سبز).
        val pageSource = BudgetPageSource(budgets, documents, accounts, today)
        val webView = BudgetPageRules.view(pageSource, ownerDecisions = false).cards.associate { it.title to it.level }
        val native = BudgetPageRules.view(pageSource).cards.associate { it.title to it.level }
        assertEquals(BudgetStatusLevel.MANAGE, webView["سقف کل هزینه‌های ماهانه"])
        assertEquals(BudgetStatusLevel.SAFE, native["سقف کل هزینه‌های ماهانه"])
        assertEquals(webView - "سقف کل هزینه‌های ماهانه", native - "سقف کل هزینه‌های ماهانه")
        // کارت «وضعیت کل» (hero) آستانهٔ خود را ندارد و همان `ae` می‌ماند.
        assertEquals(BudgetPageRules.view(pageSource, ownerDecisions = false).overview.level, BudgetPageRules.view(pageSource).overview.level)
    }
}
