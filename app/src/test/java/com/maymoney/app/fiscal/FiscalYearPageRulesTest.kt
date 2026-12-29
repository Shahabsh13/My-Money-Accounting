package com.maymoney.app.fiscal

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.FiscalAccountLine
import com.maymoney.app.domain.model.FiscalCardTone
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.domain.model.FiscalYearPageSource
import com.maymoney.app.domain.model.FiscalYearPageView
import com.maymoney.app.domain.usecase.fiscal.FiscalYearPageRules
import com.maymoney.app.domain.usecase.fiscal.FiscalYearPageRules.te
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.transactions.TransactionDateLimitRules
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «سال مالی و دوره‌ها» (بند ۶-۱) در برابر مرجع WebView (`fiscal/fiscal-reference.json`: `Lq` + 105/212/059/099/182
 * در Chromium موبایل ۳۹۳×۸۷۳ با `isMobile` و `--font-render-hinting=none`، امروز ۱۴۰۵/۰۹/۲۲). شش سناریو: `main` (سال فعال،
 * دو سال بسته با سود و زیان، دورهٔ «غیرفعال» بسته‌نشده، دورهٔ بی‌تاریخ شروع؛ آرشیو با مبلغ منفی/متنی و سند بی‌شماره)،
 * `empty` (بی‌کلید ⇒ پیش‌فرض `H4` که WebView ذخیره می‌کند)، `loss` (زیان جاری، جداکنندهٔ اسلش)، `fallback` (شناسهٔ فعال بسته،
 * سال نمونهٔ 059، عنوان بی‌رقم و ارقام فارسی)، `invalidAmount` (مبلغ «abc»)، `codes` (همهٔ سرفصل‌ها کددار؛ جست‌وجو).
 *
 * رفتار WebView با `webView*` و `followListStatus = false` به‌عنوان سند assert می‌شود؛ اصلاح‌های Native در آزمون‌های `fix*`
 * و انتخاب‌های موقت در `provisional*` قفل‌اند.
 */
class FiscalYearPageRulesTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/fiscal/fiscal-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val scenarios = fixture["scenarios"]!!.jsonObject

    private fun scenario(name: String) = scenarios[name]!!.jsonObject
    private fun JsonObject.s(key: String) = this[key]!!.jsonPrimitive.content
    private fun JsonObject.sOrNull(key: String) = (this[key] as? JsonElement)?.takeIf { it !is JsonNull }?.jsonPrimitive?.content
    private fun JsonElement.strings() = jsonArray.map { it.jsonPrimitive.content }
    private fun JsonElement.rows() = jsonArray.map { it.strings() }
    private fun norm(text: String) = text.replace(Regex("\\s+"), " ").trim()
    private fun lines(vararg parts: String) = parts.map { norm(it) }.filter { it.isNotEmpty() }

    private fun source(name: String): FiscalYearPageSource {
        val s = scenario(name)
        val accounts = s["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
        val transactions = s["transactions"]!!.jsonArray
        val documents = transactions.mapIndexed { i, o -> LedgerDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
        val years = (s["fiscalYears"] as? JsonArray).orEmpty()
            .mapIndexed { i, o -> FiscalYearPageMapper.record(FiscalYearJsonMapper.fromJson(o.jsonObject, i)) }
        return FiscalYearPageSource(
            periods = years,
            activeIdRaw = s.sOrNull("activeId"),
            accounts = accounts,
            balances = LedgerBalanceCalculator.balancesForAll(accounts, documents),
            explicitRootPositions = accounts.indices.filter { AccountExtraFields.isExplicitRoot(accounts[it]) }.toSet(),
            documentCount = transactions.size,
            today = s.s("today"),
            numberFormat = s.sOrNull("numFormat"),
        )
    }

    private fun sep(view: FiscalYearPageView) = view.separator
    private fun ot(v: Long, view: FiscalYearPageView) = FiscalYearPageRules.webViewAmount(v, sep(view))
    private fun rial(text: String) = norm("$text ریال")

    /** متن ردیف WebView: لایه‌های 099/182 کد را پنهان می‌کنند؛ بی‌کد «کد:» خالی می‌ماند و فرزند کددار کل سطر متا را از دست می‌دهد. */
    private fun webViewMeta(line: FiscalAccountLine, tab: FiscalTrialTab): List<String> = when {
        line.code == null -> listOf("کد:", "·", FiscalYearPageRules.groupLabel(line, tab))
        line.isSubsidiary -> emptyList()
        else -> listOf("·", FiscalYearPageRules.groupLabel(line, tab))
    }

    private fun webViewTrialRow(line: FiscalAccountLine, tab: FiscalTrialTab, view: FiscalYearPageView): List<String> =
        listOf(line.name ?: "") + webViewMeta(line, tab) + when (tab) {
            FiscalTrialTab.TEMPORARY -> listOf(rial(ot(line.endingBalance, view)), "مانده پس از بستن: ۰")
            FiscalTrialTab.PERMANENT -> listOf(rial(ot(kotlin.math.abs(line.endingBalance), view)), FiscalYearPageRules.transferText(line))
        }

    private fun webViewFooter(view: FiscalYearPageView, index: Int): String {
        val card = view.cards[index]
        if (!card.open && card.period.summary == null) return "سود قطعی: ۰ ریال"
        return norm(card.footerLabel + " " + ot(card.footerAmount, view) + " ریال")
    }

    private val openActions = listOf("چک و بازبینی حساب‌ها (تراز آزمایشی)", "بستن اتوماتیک سال مالی", "بستن دستی سال مالی (گام‌به‌گام)")
    private val closedActions = listOf("مشاهده تراز و سند اختتامیه", "مشاهده اسناد و تراکنش‌های این سال", "بازگشایی مجدد سال مالی")

    private fun checkScenario(name: String, checkTrial: Boolean = true) {
        val s = scenario(name)
        // پیش‌نمایش بستن WebView (`yS`) تا برابری با کد واقعی بماند؛ ارقام Native (B131/B133/B134) در آزمون C-9 پایین.
        val view = FiscalYearPageRules.view(source(name), webViewClosing = true)
        val list = s["list"]!!.jsonObject
        assertEquals("$name count", list.s("count"), view.countText)
        val refCards = list["cards"]!!.jsonArray.map { it.jsonObject }
        assertEquals("$name cards", refCards.size, view.cards.size)
        refCards.forEachIndexed { i, r ->
            val c = view.cards[i]
            assertEquals("$name card $i title", r.s("title"), c.titleText)
            assertEquals("$name card $i badge", r.sOrNull("badge"), if (c.showsYearBadge) "سال مالی" else null)
            assertEquals("$name card $i status", r.s("status"), c.statusText)
            assertEquals("$name card $i open", r["open"]!!.jsonPrimitive.content.toBoolean(), c.open)
            assertEquals("$name card $i start", r.s("start"), c.startText)
            assertEquals("$name card $i end", r.s("end"), c.endText)
            assertEquals("$name card $i footer", r.s("footer"), webViewFooter(view, i))
            val cls = r.s("footerCls")
            assertTrue("$name card $i tone", when (c.footerTone) {
                FiscalCardTone.PROFIT -> cls.contains("text-emerald-400")
                FiscalCardTone.LOSS -> cls.contains("text-rose-400")
                FiscalCardTone.CLOSED -> cls.startsWith("text-stone-400")
            })
            assertEquals("انتخاب و عملیات", r.s("action"))
        }
        assertTrue(list["infoHidden"]!!.jsonPrimitive.content.toBoolean())
        assertEquals("باز کردن/بستن اتوماتیک سال های مالی", list.s("bottom"))

        val preview = view.preview
        s["details"]!!.jsonArray.map { it.jsonObject }.forEachIndexed { i, d ->
            val period = view.periods[i]
            val web = FiscalYearPageRules.detail(period, preview, view.documentCount, followListStatus = false)
            assertEquals("$name detail $i sub", norm(d.s("sub")), norm(web.rangeText + " · " + web.statusText))
            val boxes = d["boxes"]!!.rows()
            val expected = if (web.open) listOf(
                lines("مجموع درآمدها", "+" + ot(web.income, view) + " ریال"),
                lines("مجموع هزینه‌ها", "-" + ot(web.expense, view) + " ریال"),
                lines(web.netLabel, FiscalYearPageRules.webViewPrefixed('+', web.net, sep(view)).let { if (web.net >= 0) it else it.drop(1) } + " ریال",
                    te(web.documentCount.toString()) + " سند مالی"),
            ) else listOf(
                lines("درآمد قطعی سال", FiscalYearPageRules.webViewPrefixed('+', web.income, sep(view)) + " ریال"),
                lines("هزینه قطعی سال", FiscalYearPageRules.webViewPrefixed('-', web.expense, sep(view)) + " ریال"),
                lines(web.netLabel, FiscalYearPageRules.webViewPrefixed('+', web.net, sep(view)) + " ریال", "تاریخ بسته شدن:", web.closedAtText!!),
            )
            assertEquals("$name detail $i boxes", expected, boxes)
            assertEquals("$name detail $i actions", if (web.open) openActions else closedActions, d["actions"]!!.strings())

            d["trial"]?.jsonObject?.let { trial ->
                if (checkTrial) {
                    for ((tabKey, tab) in listOf("temporary" to FiscalTrialTab.TEMPORARY, "permanent" to FiscalTrialTab.PERMANENT)) {
                        trial[tabKey]!!.jsonObject.forEach { (q, rows) ->
                            assertFalse("$name $tabKey «$q» WebView search would throw", FiscalYearPageRules.webViewTrialSearchThrows(preview, tab, q))
                            val mine = FiscalYearPageRules.trialRows(preview, tab, q).map { webViewTrialRow(it, tab, view) }
                            assertEquals("$name trial $tabKey «$q»", rows.rows(), mine)
                        }
                    }
                }
                val auto = d["auto"]!!.strings()
                assertEquals("$name auto", lines(
                    "سود (زیان) خالص دوره:", (if (preview.netProfitLoss >= 0) "+" else "") + ot(preview.netProfitLoss, view) + " ریال",
                    "تعداد حساب‌های موقت صفر شونده:", te(preview.temporaryAccounts.size.toString()) + " حساب",
                    "تعداد حساب‌های دائم انتقالی:", te(preview.permanentAccounts.size.toString()) + " حساب",
                    "عنوان دوره مالی جدید:", preview.newFiscalYearTitle,
                ), auto)
                assertTrue(d.s("autoIntro").contains(view.active.year.title!!))
                d["wizard"]?.jsonObject?.let { w ->
                    assertEquals(listOf(preview.closingDate, FiscalYearPageRules.manualClosingNote(view.active)), w["step1"]!!.strings())
                    assertEquals(lines(
                        "درآمد کل:", "+" + ot(preview.totalIncome, view) + " ریال", "هزینه کل:", "-" + ot(preview.totalExpense, view) + " ریال",
                        "سود (زیان) خالص:", ot(preview.netProfitLoss, view) + " ریال",
                    ), w["step2"]!!.strings())
                    assertEquals(preview.profitDestinationAccount, w.s("destination"))
                    assertEquals(preview.permanentAccounts.map { listOf(it.name!!, rial(ot(kotlin.math.abs(it.endingBalance), view))) }, w["step3"]!!.rows())
                    assertEquals(listOf(preview.newFiscalYearTitle), w["step4"]!!.strings())
                }
            }
            d["closing"]?.jsonObject?.let { closing ->
                assertEquals("تراز اختتامیه و اسناد انتقال دوره " + period.year.title, closing.s("head"))
                assertEquals(listOf("سند اختتامیه:", FiscalYearPageRules.closingDocText(period), "سود منتقل شده به:",
                    period.summary!!.profitDestinationAccount!!, "سند افتتاحیه دوره بعد:", FiscalYearPageRules.openingDocText(period)), closing["box"]!!.strings())
                assertEquals(FiscalYearPageRules.closingAccounts(period).map { listOf(it.accountName!!, rial(ot(it.endingBalance ?: 0L, view))) },
                    closing["rows"]!!.rows())
            }
            d["archive"]?.jsonObject?.forEach { (q, rows) ->
                val mine = FiscalYearPageRules.archive(period, q)
                val ref = rows.rows()
                assertEquals("$name archive «$q» size", ref.size, mine.size)
                mine.forEachIndexed { k, doc ->
                    val row = ref[k]
                    assertEquals(listOf(doc.title!!, "سند #" + FiscalYearPageRules.documentNumberText(doc), "·", doc.account!!, "·", te(doc.date ?: "")), row.dropLast(1))
                    val sign = if (doc.type == "income") '+' else '-'
                    if (doc.amount != null) assertEquals(norm(FiscalYearPageRules.webViewPrefixed(sign, doc.amount!!, sep(view)) + " ریال"), row.last())
                    else assertTrue(doc.invalidAmount)
                }
            }
        }
        val np = s["newPeriod"]!!.jsonObject
        val webYear = FiscalYearPageRules.webViewNewPeriodYear(view.active.year.title)
        assertEquals("$name new title", "سال مالی $webYear", np.s("title"))
        assertEquals("$name new start", "$webYear/01/01", np.s("start"))
    }

    @Test
    fun mainMatchesWebView() = checkScenario("main")

    @Test
    fun emptyMatchesWebViewWithTheDefaultYearInMemory() {
        checkScenario("empty")
        val view = FiscalYearPageRules.view(source("empty"))
        assertEquals(1, view.periods.size)
        val written = LegacyJson.parseToJsonElement(scenario("empty")["storedAfterOpen"]!!.jsonObject.s("fiscal")).jsonArray[0].jsonObject
        // WebView (`vS`) این پیش‌فرض را در hesabno:fiscal_years می‌نوشت؛ Native فقط همان را در حافظه می‌سازد.
        val y = view.active.year
        assertEquals(written.s("id"), y.id!!.text)
        assertEquals(written.s("title"), y.title)
        assertEquals(written.s("startDate"), y.startDate)
        assertEquals(written.s("endDate"), y.endDate)
        assertEquals(written.s("status"), y.status)
    }

    @Test
    fun lossMatchesWebViewWithSlashSeparator() {
        checkScenario("loss")
        val view = FiscalYearPageRules.view(source("loss"))
        assertEquals("/", view.separator)
        assertTrue(view.preview.netProfitLoss < 0)
        assertEquals(FiscalCardTone.LOSS, view.cards[0].footerTone)
    }

    @Test
    fun fallbackMatchesWebView() {
        checkScenario("fallback")
        val src = source("fallback")
        val view = FiscalYearPageRules.view(src)
        // 059: سال نمونه دیده نمی‌شود؛ `Iq`: شناسهٔ فعال بسته ⇒ اولین سال باز «active».
        assertTrue(src.periods.first().isSample)
        assertEquals("دوره اصلی", view.active.year.title)
        val visible = FiscalYearPageRules.displayPeriods(src.periods, src.today)
        assertSame(
            TransactionDateLimitRules.activeFiscalYear(visible.map { it.year }, src.activeIdRaw),
            FiscalYearPageRules.active(visible, src.activeIdRaw).year,
        )
    }

    @Test
    fun codesSearchMatchesWebView() = checkScenario("codes")

    @Test
    fun activeYearFollowsTransactionDateLimitRules() {
        for (name in listOf("main", "empty", "loss", "fallback", "invalidAmount", "codes")) {
            val src = source(name)
            val visible = FiscalYearPageRules.displayPeriods(src.periods, src.today)
            assertSame(name, TransactionDateLimitRules.activeFiscalYear(visible.map { it.year }, src.activeIdRaw), FiscalYearPageRules.active(visible, src.activeIdRaw).year)
        }
    }

    // ---- اصلاح‌های Native (رفتار WebView بالا سند است) ----

    @Test
    fun fix1NegativeAmountsAreShownSigned() {
        val view = FiscalYearPageRules.view(source("main"))
        val loss = view.cards.first { it.period.year.id?.text == "fy-1403" }
        assertEquals(-2_500_000L, loss.footerAmount)
        assertEquals("", FiscalYearPageRules.webViewAmount(loss.footerAmount, "،"))
        assertEquals("-۲،۵۰۰،۰۰۰", FiscalYearPageRules.amount(loss.footerAmount, "،"))
        val detail = FiscalYearPageRules.detail(loss.period, view.preview, view.documentCount)
        assertEquals("سود قطعی انتقال‌یافته", detail.netLabel)
        assertEquals("+ ریال", FiscalYearPageRules.webViewPrefixed('+', detail.net, "،") + " ریال")
        assertEquals("-۲،۵۰۰،۰۰۰", FiscalYearPageRules.prefixed('+', detail.net, "،"))
        assertEquals("-۰", FiscalYearPageRules.prefixed('-', 0L, "،"))
        assertEquals("+۳۰،۰۰۰،۰۰۰", FiscalYearPageRules.prefixed('+', 30_000_000L, "،"))
        val closed = view.periods.first { it.year.id?.text == "fy-1404" }
        val negativeExpense = FiscalYearPageRules.archive(closed, "").first { it.amount == -250_000L }
        assertEquals("+۲۵۰،۰۰۰", FiscalYearPageRules.prefixed('-', negativeExpense.amount!!, "،"))
        val loan = FiscalYearPageRules.closingAccounts(closed).first { it.accountName == "وام مسکن" }
        assertEquals("-۵۰،۰۰۰،۰۰۰", FiscalYearPageRules.amount(loan.endingBalance!!, "،"))
        val lossPreview = FiscalYearPageRules.view(source("loss"), webViewClosing = true).preview
        assertEquals("-۲۴۴/۹۷۷/۰۰۰", FiscalYearPageRules.prefixed('+', lossPreview.netProfitLoss, "/"))
    }

    @Test
    fun fix2DefaultYearIsNeverWritten() {
        // مرجع: WebView با باز کردن صفحه پیش‌فرض را ذخیره کرد؛ Native: مخزن متد نوشتن ندارد و نما همان را در حافظه دارد.
        assertNotNull(scenario("empty")["storedAfterOpen"]!!.jsonObject.sOrNull("fiscal"))
        assertNull(scenario("empty")["storedAfterOpen"]!!.jsonObject.sOrNull("active"))
        val methods = Class.forName("com.maymoney.app.domain.repository.FiscalYearPageRepository").methods.map { it.name }.toSet()
        assertEquals(setOf("getPeriods", "getActiveFiscalYearId", "getNumberFormat", "getDocumentCount"), methods)
    }

    @Test
    fun fix3SearchNeverCrashesOnAccountWithoutCode() {
        val crash = scenario("main")["searchCrash"]!!.jsonObject
        assertTrue(crash["pageGone"]!!.jsonPrimitive.content.toBoolean())
        assertTrue(crash.s("error").contains("includes"))
        val preview = FiscalYearPageRules.view(source("main")).preview
        assertTrue(FiscalYearPageRules.webViewTrialSearchThrows(preview, FiscalTrialTab.TEMPORARY, crash.s("q")))
        assertEquals(listOf("حقوق"), FiscalYearPageRules.trialRows(preview, FiscalTrialTab.TEMPORARY, "حقوق").map { it.name })
        assertEquals(listOf("حقوق", "فروش", "سود سپرده"), FiscalYearPageRules.trialRows(preview, FiscalTrialTab.TEMPORARY, "درآمد").map { it.name })
        assertEquals(listOf("ملت", "جاری ملت"), FiscalYearPageRules.trialRows(preview, FiscalTrialTab.PERMANENT, "ملت").map { it.name })
        assertEquals(emptyList<String>(), FiscalYearPageRules.trialRows(preview, FiscalTrialTab.PERMANENT, "xyz").map { it.name })
    }

    @Test
    fun fix4InvalidAmountsCountAsZeroAndAreFlagged() {
        val s = scenario("invalidAmount")
        val view = FiscalYearPageRules.view(source("invalidAmount"))
        val main = FiscalYearPageRules.view(source("main")).preview
        val p = view.preview
        // WebView: «خوراک» (NaN) از فهرست موقت و جمع هزینه حذف و «صندوق» با مبلغ خالی بود.
        val trial = s["details"]!!.jsonArray[0].jsonObject["trial"]!!.jsonObject
        val webTemp = trial["temporary"]!!.jsonObject[""]!!.rows().map { it[0] }
        assertFalse(webTemp.contains("خوراک"))
        val webCash = trial["permanent"]!!.jsonObject[""]!!.rows().first { it[0] == "صندوق" }
        assertEquals("ریال", webCash[4])
        assertEquals("-۵۰،۵۵۷،۰۰۰ ریال", s["details"]!!.jsonArray[0].jsonObject["boxes"]!!.rows()[1][1])
        // Native: مبلغ غیرعددی صفر، بقیهٔ گردش همان حساب‌ها می‌ماند و پرچم می‌خورد.
        assertEquals(main.totalExpense, p.totalExpense)
        assertEquals(main.totalIncome, p.totalIncome)
        val food = p.temporaryAccounts.first { it.name == "خوراک" }
        assertTrue(food.invalidAmount)
        assertEquals(main.temporaryAccounts.first { it.name == "خوراک" }.endingBalance, food.endingBalance)
        val cash = p.permanentAccounts.first { it.name == "صندوق" }
        assertTrue(cash.invalidAmount)
        assertEquals(main.permanentAccounts.first { it.name == "صندوق" }.endingBalance, cash.endingBalance)
        assertTrue(p.invalidAmount)
        assertTrue(view.cards[0].invalidAmount)
        assertFalse(main.invalidAmount)
        // آرشیو: «12a5» در WebView با حذف نویسه‌های غیررقمی «+۱۲۵» بود؛ Native صفر و پرچم‌دار.
        val closed = FiscalYearPageRules.view(source("main")).periods.first { it.year.id?.text == "fy-1404" }
        val text = FiscalYearPageRules.archive(closed, "").first { it.title == "مبلغ متنی" }
        assertNull(text.amount)
        assertTrue(text.invalidAmount)
        assertEquals("+۰", FiscalYearPageRules.prefixed('+', text.amount ?: 0L, "،"))
        val ref = scenario("main")["details"]!!.jsonArray[2].jsonObject["archive"]!!.jsonObject[""]!!.rows().first { it[0] == "مبلغ متنی" }
        assertEquals("+۱۲۵ ریال", ref.last())
    }

    @Test
    fun fix5NewPeriodTitleWithoutDigitsDefaultsTo1406() {
        assertEquals("سال مالی 1", scenario("fallback")["newPeriod"]!!.jsonObject.s("title"))
        assertEquals(1, FiscalYearPageRules.webViewNewPeriodYear("دوره اصلی"))
        assertEquals(1406, FiscalYearPageRules.newPeriodYear("دوره اصلی"))
        assertEquals(1406, FiscalYearPageRules.newPeriodYear("سال مالی 1405"))
        assertEquals(1407, FiscalYearPageRules.newPeriodYear("سال مالی ۱۴۰۶"))
        val view = FiscalYearPageRules.view(source("fallback"))
        assertEquals("سال مالی 1406", view.newPeriodTitle)
        assertEquals("1406/01/01", view.newPeriodStartDate)
        assertEquals("1406/12/29", view.newPeriodEndDate)
        assertEquals(scenario("main")["newPeriod"]!!.jsonObject.s("end"), FiscalYearPageRules.view(source("main")).newPeriodEndDate)
    }

    @Test
    fun fix6AccountCodeIsNeverPartOfTheRow() {
        // WebView: کد با لایه‌های 099/182 پنهان می‌شود ولی بی‌کد «کد: ·» و برای زیرحساب کددار هیچ برچسب گروهی نمی‌ماند.
        // Native فقط برچسب گروه را نشان می‌دهد؛ کد فقط در جست‌وجو به کار می‌رود (مثل WebView).
        val preview = FiscalYearPageRules.view(source("codes")).preview
        assertEquals(listOf("ملت", "بانک ملی", "جاری ملت"), FiscalYearPageRules.trialRows(preview, FiscalTrialTab.PERMANENT, "10").map { it.name })
        val child = preview.permanentAccounts.first { it.name == "جاری ملت" }
        assertTrue(child.isSubsidiary)
        assertEquals("بانک", FiscalYearPageRules.groupLabel(child, FiscalTrialTab.PERMANENT))
    }

    // ---- انتخاب‌های موقت (پرسش باز صاحب پروژه) ----

    @Test
    fun provisionalDeactivatedPeriodDetailFollowsTheListStatus() {
        val view = FiscalYearPageRules.view(source("main"))
        val summer = view.periods.first { it.year.id?.text == "fy-summer" }
        assertFalse(summer.isClosed)
        assertEquals("closed", summer.year.status)
        val web = FiscalYearPageRules.detail(summer, view.preview, view.documentCount, followListStatus = false)
        assertTrue(web.open)
        assertEquals(FiscalYearPageRules.OPEN_STATUS, web.statusText)
        val native = FiscalYearPageRules.detail(summer, view.preview, view.documentCount)
        assertFalse(native.open)
        assertEquals(FiscalYearPageRules.CLOSED_STATUS, native.statusText)
        assertEquals(view.cards.first { it.period === summer }.statusText, native.statusText)
        assertEquals(0L, native.income)
        assertEquals(0L, native.net)
        assertEquals("—", native.closedAtText)
    }

    @Test
    fun mapperReadsTruthyFlagsAndSampleWithoutWriting() {
        val years = scenario("main")["fiscalYears"]!!.jsonArray.mapIndexed { i, o -> FiscalYearPageMapper.record(FiscalYearJsonMapper.fromJson(o.jsonObject, i)) }
        val closed = years.first { it.year.id?.text == "fy-1404" }
        assertEquals("1404/12/29 23:59", closed.closedAt)
        assertEquals("1", closed.openingDocNumber!!.text)
        assertEquals(7, closed.archivedDocuments!!.size)
        assertEquals(29_430_000L, closed.summary!!.netProfitLoss)
        assertFalse(closed.isSample)
        val periods: List<FiscalPeriodRecord> = years
        assertTrue(periods.none { it.isSample })
        val odd = FiscalYearPageMapper.record(FiscalYearJsonMapper.fromJson(LegacyJson.parseToJsonElement(
            """{"id":"x","title":"t","isClosed":"yes","summary":{"totalIncome":"5","netProfitLoss":-3},"archivedTransactions":[null,{"id":1}]}""",
        ).jsonObject, 0))
        assertTrue(odd.isClosed)
        assertNull(odd.summary!!.totalIncome)
        assertTrue(odd.summary!!.invalidAmount)
        assertEquals(-3L, odd.summary!!.netProfitLoss)
        assertEquals(1, odd.archivedDocuments!!.size)
        assertTrue(odd.archivedDocuments!![0].invalidAmount)
    }

    /**
     * C-9 بخش ۲ (B131/B133/B134، ممیزی «فاز C — C-9»): پیش‌نمایش بستن Native همان ارقامی است که بسته می‌شود. WebView (`yS`) درآمد/هزینه را
     * با `Math.abs` و ماندهٔ درختی والد و فرزند هر دو جمع می‌زد و سرفصل غیرفعال را کنار می‌گذاشت.
     */
    @Test
    fun c9NativeClosingPreviewUsesOwnSignedBalancesOfEveryTemporaryAccount() {
        val web = FiscalYearPageRules.view(source("main"), webViewClosing = true).preview
        val native = FiscalYearPageRules.view(source("main")).preview
        // WebView: «خوراک» ۵٬۸۹۰٬۰۰۰ (با «نان و لبنیات») + «نان و لبنیات» ۱٬۳۲۰٬۰۰۰ دوباره؛ «سرگرمی قدیمی» غیرفعال (۷۰۰٬۰۰۰) بیرون.
        assertEquals(211_470_000L, web.totalIncome)
        assertEquals(56_447_000L, web.totalExpense)
        assertEquals(155_023_000L, web.netProfitLoss)
        assertEquals(12, web.temporaryAccounts.size)
        // Native: هزینه = ۵۶٬۴۴۷٬۰۰۰ − ۱٬۳۲۰٬۰۰۰ (B133) + ۷۰۰٬۰۰۰ (B134).
        assertEquals(211_470_000L, native.totalIncome)
        assertEquals(55_827_000L, native.totalExpense)
        assertEquals(155_643_000L, native.netProfitLoss)
        assertEquals(13, native.temporaryAccounts.size)
        assertTrue(native.temporaryAccounts.any { it.name == "سرگرمی قدیمی" && it.endingBalance == 700_000L })
        assertEquals(web.permanentAccounts, native.permanentAccounts)
        assertEquals(web.newFiscalYearTitle, native.newFiscalYearTitle)
        val loss = FiscalYearPageRules.view(source("loss")).preview
        assertEquals(-244_357_000L, loss.netProfitLoss)
        assertEquals(-244_977_000L, FiscalYearPageRules.view(source("loss"), webViewClosing = true).preview.netProfitLoss)
    }
}
