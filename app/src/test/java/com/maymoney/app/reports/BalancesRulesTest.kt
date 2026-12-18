package com.maymoney.app.reports

import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.AdvancedPeriodRules
import com.maymoney.app.domain.usecase.reports.advanced.BalancesRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.BalancesStatementTestData.TODAY
import com.maymoney.app.reports.BalancesStatementTestData.installments
import com.maymoney.app.reports.BalancesStatementTestData.ledgerDocs
import com.maymoney.app.reports.BalancesStatementTestData.loans
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «گزارش مانده ها» (`tU`) در برابر اجرای واقعی WebView (`balances-statement-reference.json`): کارت‌های نُه‌گانه در هر بازه، فهرست
 * حساب‌های هر سرفصل، ریز اسناد حساب، و اصلاح‌های Native B7 (هفته)، B32 (ریشه‌های بی فیلد `parentId`) و B33 (ماندهٔ پایان بازه).
 */
class BalancesRulesTest {
    private val web get() = BalancesStatementTestData.fixture["balances"]!!.jsonObject
    private fun s(o: JsonObject, k: String) = o[k]!!.jsonPrimitive.content
    private fun list(o: JsonObject, k: String) = o[k]!!.jsonArray.map { it.jsonObject }

    /** «۵۸،۸۶۸،۰۰۰ ریال» / «-۳،۰۸۰،۰۰۰ ریال» / «۰». */
    private fun money(text: String): Long {
        val digits = ReportCalendar.latin(text.replace(Regex("[^۰-۹0-9]"), "")).ifEmpty { "0" }.toLong()
        return if (text.trim().startsWith("-")) -digits else digits
    }

    private fun webCards(period: String) = list(web["periods"]!!.jsonObject[period]!!.jsonObject, "cards")

    private fun groups(range: AdvancedPeriodRange, webView: Boolean) =
        BalancesRules.groups(accounts, if (webView) BalancesRules.webViewBalances(accounts, ledgerDocs, range) else BalancesRules.balances(accounts, ledgerDocs, range), loans, installments)

    @Test
    fun cardsMatchWebViewForEveryPeriod() {
        for ((period, kind) in listOf("all" to "all", "today" to "today", "month" to "month", "year" to "year", "all2" to "all")) {
            val range = BalancesRules.period(kind, TODAY)
            val cards = webCards(period)
            assertEquals(period, cards.map { s(it, "title") }, BalancesRules.GROUPS.map { it.title })
            assertEquals(period, cards.map { money(s(it, "amount")) }, groups(range, webView = true).map { it.amount })
            assertEquals(period, web["periods"]!!.jsonObject[period]!!.jsonObject["period"]!!.jsonArray[1].jsonPrimitive.content, range.label)
        }
        // B7: WebView «این هفته» = ۱۳ تا ۱۹ آذر (`max(1, روز − ۶)`)؛ Native شنبهٔ همین هفته تا امروز.
        val webWeek = AdvancedPeriodRules.webViewWeek(TODAY)
        assertEquals(webCards("week").map { money(s(it, "amount")) }, groups(AdvancedPeriodRange(webWeek.start, webWeek.end, "این هفته"), webView = true).map { it.amount })
        assertEquals(AdvancedPeriodRules.thisWeek(TODAY).start, BalancesRules.period("week", TODAY).start)
        // «۰» و رنگ‌های کارت: صفر خاکستری، صندوق منفی قرمز.
        assertEquals("۰", s(webCards("all")[6], "amount"))
        assertEquals("text-rose-400", s(webCards("all")[3], "color"))
    }

    /** B33: سرفصل‌های مانده‌دار = ماندهٔ پایان بازه؛ WebView «اولیه + گردش بازه». */
    @Test
    fun b33StockGroupsShowTheBalanceAtThePeriodEnd() {
        val today = groups(BalancesRules.period("today", TODAY), webView = false)
        // WebView امروز: بانک‌ها ۵۵٬۰۰۰٬۰۰۰ (فقط اولیه)، صندوق‌ها ۰، بدهکاران ۰، بستانکاران ۲٬۰۰۰٬۰۰۰.
        assertEquals(listOf(0L, 0L, 55_000_000L, 0L, 0L, 2_000_000L), webCards("today").take(6).map { money(s(it, "amount")) })
        assertEquals(listOf(0L, 0L, 170_768_000L, -2_990_000L, 1_000_000L, 500_000L), today.take(6).map { it.amount })
        val month = groups(BalancesRules.period("month", TODAY), webView = false)
        assertEquals(88_325_000L, money(s(webCards("month")[2], "amount")))
        assertEquals(listOf(24_911_000L, 59_570_000L, 170_768_000L, -3_080_000L), month.take(4).map { it.amount })
        // درآمد/هزینه همان گردش بازه (مثل WebView)؛ «همه» بی‌تغییر.
        assertEquals(webCards("month").take(2).map { money(s(it, "amount")) }, month.take(2).map { it.amount })
        assertEquals(webCards("all").map { money(s(it, "amount")) }, groups(BalancesRules.period("all", TODAY), webView = false).map { it.amount })
        // سال ۱۴۰۵: WebView بانک‌ها ۱۸۶٬۲۶۸٬۰۰۰ (بی اسناد پس از سال) — Native ماندهٔ پایان اسفند ۱۴۰۵ = همهٔ اسناد ۱۴۰۵ و پیش از آن.
        assertEquals(186_268_000L, money(s(webCards("year")[2], "amount")))
        assertEquals(215_268_000L, groups(BalancesRules.period("year", TODAY), webView = false)[2].amount)
    }

    private fun webDrill(title: String) = web["drills"]!!.jsonObject[title]!!.jsonObject

    @Test
    fun drillsMatchWebViewAndB32ListsAccountsWithoutParentField() {
        val all = BalancesRules.balances(accounts, ledgerDocs, BalancesRules.period("all", TODAY))
        val cards = BalancesRules.groups(accounts, all, loans, installments)
        for ((title, key) in listOf("هزینه‌ها" to "expense", "درآمدها" to "income", "دارایی‌ها" to "asset", "بدهی‌ها و تعهدات" to "liability")) {
            val w = webDrill(title)
            val rows = BalancesRules.drill(key, accounts, all)
            assertEquals(title, list(w, "rows").map { s(it, "name") to money(s(it, "amount")) }, rows.map { it.account.name to it.amount })
            assertEquals(title, list(w, "rows").map { s(it, "code") }, rows.map { it.account.code ?: "" })
            assertEquals(title, "${ReportCalendar.fa(rows.size)} حساب کل", s(w, "count"))
            assertEquals(title, money(s(w, "total")), cards.first { it.key == key }.amount)
        }
        val food = list(webDrill("هزینه‌ها"), "rows").first()
        assertEquals("تفصیلی ۱", s(food, "sub"))
        assertEquals(listOf("نان و لبنیات ۱،۳۲۰،۰۰۰ ریال"), food["children"]!!.jsonArray.map { it.jsonObject["text"]!!.jsonPrimitive.content })
        assertEquals(listOf("نان و لبنیات" to 1_320_000L), BalancesRules.drill("expense", accounts, all).first().children.map { it.account.name to it.amount })
        // B32: WebView «۰ حساب کل» زیر کارت‌های بانک، صندوق، اشخاص و سرمایه.
        for (title in listOf("بانک‌ها", "صندوق‌ها", "بدهکاران", "بستانکاران", "سرمایه")) {
            assertEquals(title, "۰ حساب کل", s(webDrill(title), "count"))
            assertEquals(title, "هیچ حسابی در این سرفصل با شرایط انتخابی یافت نشد.", s(webDrill(title), "empty"))
        }
        assertTrue(BalancesRules.drill("bank", accounts, all, webViewHasParentField = { false }).isEmpty())
        assertEquals(listOf("ملت" to 196_318_000L, "بانک ملی" to 18_950_000L), BalancesRules.drill("bank", accounts, all).map { it.account.name to it.amount })
        assertEquals(215_268_000L, BalancesRules.drill("bank", accounts, all).sumOf { it.amount })
        assertEquals(listOf("صندوق" to -3_080_000L), BalancesRules.drill("cash", accounts, all).map { it.account.name to it.amount })
        assertEquals(listOf("رضا" to 1_000_000L), BalancesRules.drill("debtors", accounts, all).map { it.account.name to it.amount })
        // بستانکاران با قدر مطلق.
        assertEquals(listOf("علی" to 500_000L), BalancesRules.drill("creditors", accounts, all).map { it.account.name to it.amount })
        // جست‌وجو و «بدون صفر».
        assertEquals(listOf("خوراک"), BalancesRules.drill("expense", accounts, all, search = "لبنیات").map { it.account.name })
        assertEquals(listOf("نان و لبنیات"), BalancesRules.drill("expense", accounts, all, search = "لبنیات").single().children.map { it.account.name })
        assertTrue(BalancesRules.drill("asset", accounts, all, noZero = true).isEmpty())
        assertEquals(1, BalancesRules.drill("asset", accounts, all).size)
    }

    @Test
    fun overlayRowsMatchWebView() {
        val range = BalancesRules.period("all", TODAY)
        val docs = AdvancedReportsTestData.documents(AdvancedReportsTestData.transactions)
        for (name in listOf("اجاره خانه", "حقوق")) {
            val w = web["overlays"]!!.jsonObject[name]!!.jsonObject
            val account = accounts.first { it.name == name }
            val rows = BalancesRules.overlay(account, accounts, docs.filter { BalancesRules.inRange(it.document, range) }, ledgerDocs)
            assertEquals(name, list(w, "rows").map { s(it, "title") }, rows.map { it.title })
            assertEquals(name, list(w, "rows").map { money(s(it, "amount")) }, rows.map { it.amount })
            assertEquals(name, list(w, "rows").map { s(it, "party") }, rows.map { it.party })
            assertEquals(name, list(w, "rows").map { s(it, "color") }, rows.map { if (it.type == "income") "text-emerald-400" else if (it.type == "expense") "text-rose-400" else "text-stone-200" })
            assertEquals(name, "ریز اسناد و صورتحساب در بازه: تمام تراکنش‌ها", s(w, "sub"))
            assertNull(w["empty"]!!.jsonPrimitive.let { if (it.content == "null") null else it.content })
        }
    }
}
