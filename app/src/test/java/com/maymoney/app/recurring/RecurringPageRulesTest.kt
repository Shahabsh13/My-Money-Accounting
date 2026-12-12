package com.maymoney.app.recurring

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.RecurringPageMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringKind
import com.maymoney.app.domain.model.RecurringRuleRecord
import com.maymoney.app.domain.model.ShortcutRecord
import com.maymoney.app.domain.model.ShortcutRowKind
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.RecurringPageRepository
import com.maymoney.app.domain.usecase.recurring.GetRecurringPageUseCase
import com.maymoney.app.domain.usecase.recurring.RecurringPageRules
import com.maymoney.app.domain.usecase.recurring.ShortcutPageRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «دوره‌ای و میانبرهای سریع» (بند ۳-۱) در برابر مرجع WebView (`recurring/recurring-reference.json`: `Aq` + `P9` +
 * زبانه‌های `__HesabnoRecurringShortcutTabs` و لایه‌های 069/238 در Chromium ۳۹۳×۸۷۳، امروز ۱۴۰۵/۰۹/۲۰): ۱۲ قاعده (هر هفت
 * تناوب و تناوب ناشناخته، سررسید گذشته/امروز/آینده، تاریخ با ارقام فارسی، متوقف، `completed`، بی‌وضعیت و بی‌تاریخ، انتقال) در
 * پنج فیلتر؛ ۶ میانبر (فعال/غیرفعال، درآمد/هزینه/انتقال/بی‌نوع، بی‌مبلغ، مبلغ منفی و با ارقام فارسی)؛ خالی با تومان؛ و
 * رفتارهای خراب WebView (`quirks`). هر جا Native عمداً از WebView جدا می‌شود (اصلاح‌های ۱ تا ۹ ممیزی بند ۳) در خود آزمون
 * علامت «اصلاح N» خورده است؛ بقیه باید دقیقاً برابر مرجع باشند.
 */
class RecurringPageRulesTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/recurring/recurring-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val today = fixture["today"]!!.jsonPrimitive.content

    private fun rules(array: JsonArray): List<RecurringRuleRecord> =
        array.mapIndexed { i, o -> RecurringPageMapper.rule(RecurringRuleJsonMapper.fromJson(o.jsonObject, i)) }
    private fun shortcuts(array: JsonArray): List<ShortcutRecord> =
        array.mapIndexed { i, o -> RecurringPageMapper.shortcut(ShortcutJsonMapper.fromJson(o.jsonObject, i)) }
    private val seedRules by lazy { rules(fixture["rules"]!!.jsonArray) }
    private val seedShortcuts by lazy { shortcuts(fixture["shortcuts"]!!.jsonArray) }

    private fun JsonObject.s(key: String) = this[key]!!.jsonPrimitive.content
    private fun JsonObject.b(key: String) = this[key]!!.jsonPrimitive.boolean
    private fun JsonObject.objs(key: String) = this[key]!!.jsonArray.map { it.jsonObject }
    private fun fa(n: Int) = Numbers.toPersianDigits(n.toString())
    private fun money(v: Double?, currency: String) = Numbers.webViewFormatMoney(v, currency, null)
    private fun lucide(kind: RecurringKind) = when (kind) {
        RecurringKind.EXPENSE -> "lucide-arrow-up-left"
        RecurringKind.INCOME -> "lucide-arrow-down-right"
        RecurringKind.TRANSFER -> "lucide-arrow-left-right"
        RecurringKind.UNKNOWN -> "-"
    }

    /** نمای [ref] (یک فیلتر) را با نمای Native مقایسه می‌کند؛ کارت‌های [fixedKeys] اصلاح ۷ (`completed`) و ۶ (بی‌تاریخ) دارند. */
    private fun checkRecurring(ref: JsonObject, list: List<RecurringRuleRecord>, filter: RecurringFilter, currency: String) {
        val v = RecurringPageRules.view(list, filter, today)
        assertEquals("تراکنش‌های دوره‌ای", ref.s("title"))
        assertEquals("تعریف جدید", ref.s("add"))
        val summary = ref.objs("summary")
        assertEquals(money(v.monthlyExpense, currency), summary[0].s("value"))
        assertEquals(money(v.monthlyIncome, currency), summary[1].s("value"))
        val banner = ref["banner"]?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.jsonPrimitive?.content
        if (v.dueCount > 0) assertEquals(fa(v.dueCount) + " تراکنش دوره‌ای آماده ثبت یا سررسید شده‌اند.", banner) else assertNull(banner)
        val filters = ref.objs("filters")
        val labels = listOf("همه" to v.allCount, "هزینه‌ها" to v.expenseCount, "درآمدها" to v.incomeCount, "انتقال‌ها" to v.transferCount, "متوقف‌شده" to v.pausedCount)
        labels.forEachIndexed { i, (label, count) ->
            // اصلاح ۴: شمارندهٔ «هزینه‌ها» در WebView قاعدهٔ متوقف را هم می‌شمارد (۷)؛ Native = اندازهٔ فهرست (۶).
            val webCount = if (list === seedRules && i == 1) count + 1 else count
            assertEquals("$label (${fa(webCount)})", filters[i].s("t"))
            assertEquals(i == filter.ordinal, filters[i].b("active"))
        }
        val cards = ref.objs("cards")
        assertEquals(cards.map { it.s("title") }, v.cards.map { it.title })
        for ((c, r) in v.cards.zip(cards)) {
            val completed = list.first { it.key == c.key }.status == "completed"
            val noDate = list.first { it.key == c.key }.nextDueDate.isNullOrEmpty()
            assertEquals(lucide(c.kind), r.s("icon"))
            assertEquals(listOf(c.badge) + if (c.paused) listOf("متوقف شده") else emptyList(), r["chips"]!!.jsonArray.map { it.jsonPrimitive.content })
            assertEquals(c.categoryText, r.s("category"))
            assertEquals(c.accountText, r.s("account"))
            assertEquals(c.bankLogoKey, r["bankMark"]!!.jsonPrimitive.let { if (it is kotlinx.serialization.json.JsonNull) null else it.content })
            assertEquals(c.sign + " " + money(c.amount, currency), r.s("amount"))
            assertEquals(c.frequencyText, r.s("frequency"))
            assertEquals(c.nextDueText, r.s("nextDue"))
            assertEquals(c.executionsText, r.s("executions"))
            assertEquals(if (c.paused) "lucide-play" else "lucide-pause", r.s("toggleIcon"))
            if (noDate) {
                // اصلاح ۶: WebView قاعدهٔ بی‌تاریخ را سررسیدشده می‌داند (حاشیه و تاریخ کهربایی، «سررسید شده»)؛ Native نه.
                assertEquals("due", r.s("state")); assertTrue(r.b("dueChip")); assertFalse(c.due)
            } else {
                assertEquals(if (c.paused) "paused" else if (c.due) "due" else "normal", r.s("state"))
                assertEquals(c.due && !c.paused, r.b("dueChip"))
                assertEquals(c.due, r.s("nextDueCls").contains("text-amber-400"))
            }
            if (completed) {
                // اصلاح ۷: WebView برای قاعدهٔ `completed` (سقف اجرا پر) «ثبت نوبت جاری» و توقف را نشان می‌دهد؛ Native نه.
                assertTrue(r.b("register")); assertFalse(c.canRegister); assertFalse(c.canToggle)
            } else {
                assertEquals(c.canRegister, r.b("register"))
                assertTrue(c.canToggle)
            }
        }
        val empty = ref["empty"]
        if (v.cards.isEmpty()) {
            assertEquals(
                listOf("هیچ تراکنش دوره‌ای در این فیلتر یافت نشد", "می‌توانید برای اجاره، حقوق، شارژ و اشتراک‌ها تراکنش زمان‌بندی‌شده بسازید.", "تعریف اولین تراکنش دوره‌ای"),
                empty!!.jsonArray.map { it.jsonPrimitive.content },
            )
        }
    }

    @Test fun everyRecurringFilterMatchesWebViewReference() {
        val rec = fixture["recurring"]!!.jsonObject
        mapOf("all" to RecurringFilter.ALL, "expense" to RecurringFilter.EXPENSE, "income" to RecurringFilter.INCOME,
            "transfer" to RecurringFilter.TRANSFER, "paused" to RecurringFilter.PAUSED)
            .forEach { (k, f) -> checkRecurring(rec[k]!!.jsonObject, seedRules, f, "rial") }
    }

    @Test fun emptyAndTomanMatchWebViewReference() {
        checkRecurring(fixture["recurringEmpty"]!!.jsonObject, emptyList(), RecurringFilter.ALL, "toman")
        checkRecurring(fixture["recurringToman"]!!.jsonObject, seedRules.take(2), RecurringFilter.ALL, "toman")
    }

    @Test fun monthlySumsUseTheFrequencyFactors() {
        val v = RecurringPageRules.view(seedRules, RecurringFilter.ALL, today)
        // ۱۵م + ۱٫۲م÷۳ + ۸۰۰ه×۴ + ۱۲م÷۱۲ + ۲۵۰ه×۳۰ و ۴۵م + ۷م÷۶ + ۱٬۰۰۰٬۰۰۱×۲
        assertEquals(27_100_000.0, v.monthlyExpense, 1e-6)
        assertEquals(48_166_668.666, v.monthlyIncome, 1e-2)
        assertEquals(3, v.dueCount)
        assertEquals(listOf(12, 6, 3, 2, 1), listOf(v.allCount, v.expenseCount, v.incomeCount, v.transferCount, v.pausedCount))
        assertEquals(v.expenseCount, RecurringPageRules.view(seedRules, RecurringFilter.EXPENSE, today).cards.size)
    }

    private fun checkShortcuts(ref: JsonObject, list: List<ShortcutRecord>, currency: String) {
        val label = Numbers.webViewCurrencyLabel(currency)
        val v = ShortcutPageRules.view(list, label)
        assertEquals("مدیریت میانبرها", ref.s("title"))
        assertEquals("شخصی‌سازی دکمه‌های سریع داشبورد", ref.s("subtitle"))
        assertEquals("میانبر جدید", ref.s("add"))
        assertEquals(
            "با کلیک روی هر میانبر در صفحه اصلی، فرم ثبت تراکنش با اطلاعات از پیش تعیین‌شده باز می‌شود و ثبت نهایی فقط پس از بازبینی شما صورت می‌گیرد.",
            ref.s("info"),
        )
        val rows = ref.objs("rows")
        assertEquals(rows.size, v.rows.size)
        for ((row, r) in v.rows.zip(rows)) {
            assertEquals(r.s("name"), row.name)
            assertEquals(r.b("enabled"), row.enabled)
            assertEquals(r.s("toggleTitle"), row.toggleTitle)
            assertEquals(r.b("upDisabled"), !row.canMoveUp)
            assertEquals(r.b("downDisabled"), !row.canMoveDown)
            val raw = list.first { it.key == row.key }
            if (raw.type == "transfer") {
                // اصلاح ۸: WebView میانبر انتقال را «هزینه» با آیکون رز `TrendingDown` نشان می‌دهد؛ Native «انتقال».
                assertEquals("هزینه", r.s("badge")); assertEquals("lucide-trending-down", r.s("icon"))
                assertEquals(ShortcutRowKind.TRANSFER, row.kind); assertEquals("انتقال", row.badge)
            } else if (raw.type == null) {
                // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰): WebView `P9` میانبر بی‌نوع را «هزینه» با آیکون رز نشان می‌دهد (مستند)؛ Native
                // مثل ویجت خانه «میانبر» کهربایی.
                assertEquals("هزینه", r.s("badge")); assertEquals("lucide-trending-down", r.s("icon"))
                assertTrue(r.s("iconCls").contains("rose"))
                assertEquals(ShortcutRowKind.OTHER, row.kind); assertEquals("میانبر", row.badge)
            } else {
                assertEquals(r.s("badge"), row.badge)
                assertEquals(if (row.kind == ShortcutRowKind.INCOME) "lucide-trending-up" else "lucide-trending-down", r.s("icon"))
            }
            if (raw.amountText != null && raw.amountText!!.contains('-')) {
                // اصلاح ۹: مبلغی که `Ot` خالی می‌کند در WebView فقط « ریال» است؛ Native «مبلغ متغیر».
                assertEquals(" $label · سرفصل: متفرقه", r.s("sub"))
                assertEquals("مبلغ متغیر · سرفصل: متفرقه", row.subtitle)
            } else {
                assertEquals(r.s("sub"), row.subtitle)
            }
        }
        if (v.rows.isEmpty()) {
            assertEquals(listOf("میانبری تعریف نشده است", "برای ایجاد دسترسی سریع به تراکنش‌های تکراری، میانبر جدید بسازید."),
                ref["empty"]!!.jsonArray.map { it.jsonPrimitive.content })
        }
    }

    @Test fun shortcutsMatchWebViewReference() {
        checkShortcuts(fixture["shortcutsView"]!!.jsonObject, seedShortcuts, "rial")
        checkShortcuts(fixture["shortcutsEmpty"]!!.jsonObject, emptyList(), "toman")
        checkShortcuts(fixture["shortcutsToman"]!!.jsonObject, seedShortcuts.take(2), "toman")
    }

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰): میانبر بی‌نوع یا با نوع ناشناخته در صفحهٔ میانبرها همان «میانبر» کهربایی ویجت خانه است
     * (`HomeFormatter.shortcuts`: `else -> Other`)، نه «هزینه» WebView `P9`؛ `expense` صریح همچنان «هزینه».
     */
    @Test fun untypedShortcutIsAmberShortcutLikeHome() {
        fun rec(type: String?) = ShortcutRecord(0, "k", "میانبر", type, "1000", null, null, true)
        val rows = ShortcutPageRules.view(listOf(rec(null), rec(""), rec("legacy"), rec("expense")), "ریال").rows
        assertEquals(
            listOf(ShortcutRowKind.OTHER, ShortcutRowKind.OTHER, ShortcutRowKind.OTHER, ShortcutRowKind.EXPENSE),
            rows.map { it.kind },
        )
        assertEquals(listOf("میانبر", "میانبر", "میانبر", "هزینه"), rows.map { it.badge })
        val untyped = ShortcutPageRules.view(seedShortcuts, "ریال").rows.single { seedShortcuts.first { s -> s.key == it.key }.type == null }
        assertEquals(ShortcutRowKind.OTHER, untyped.kind)
        assertEquals("۲۰۰،۰۰۰ ریال", untyped.subtitle)
    }

    @Test fun tabsMatchWebViewReference() {
        val rec = fixture["recurring"]!!.jsonObject["all"]!!.jsonObject.objs("tabs")
        assertEquals(listOf("دوره‌ای", "میانبرهای سریع"), rec.map { it.s("t") })
        assertEquals(listOf(true, false), rec.map { it.b("active") })
    }

    /** اصلاح ۲ و ۳: مبلغ گم‌شده جمع ماهانهٔ WebView را «۰» می‌کند و انتقال بی‌طرف «undefined ← undefined» است. */
    @Test fun fix2And3MissingAmountAndTransferSides() {
        val q = fixture["quirks"]!!.jsonObject["noAmount"]!!.jsonObject
        val list = rules(q["rules"]!!.jsonArray)
        assertEquals(listOf("۰ ریال", "۰ ریال"), q["summary"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertEquals("undefined ← undefined", q["accounts"]!!.jsonArray[2].jsonPrimitive.content)
        val v = RecurringPageRules.view(list, RecurringFilter.ALL, today)
        assertEquals("۱،۰۰۰،۰۰۰ ریال", money(v.monthlyExpense, "rial"))
        assertEquals("۰ ریال", money(v.monthlyIncome, "rial"))
        assertEquals("− ۰ ریال", v.cards[0].sign + " " + money(v.cards[0].amount, "rial"))
        assertEquals(" ← ", v.cards[2].accountText)
        assertNull(v.cards[2].bankLogoKey)
    }

    /** اصلاح ۱: نوع ناشناخته در WebView کل برنامه را خالی می‌کند (`badgeColor` of undefined)؛ Native کارت خنثی «نامشخص». */
    @Test fun fix1UnknownTypeRendersANeutralCard() {
        val q = fixture["quirks"]!!.jsonObject["unknownType"]!!.jsonObject
        assertTrue(q["errors"]!!.jsonArray[0].jsonPrimitive.content.contains("badgeColor"))
        val v = RecurringPageRules.view(rules(q["rules"]!!.jsonArray), RecurringFilter.ALL, today)
        assertEquals(1, v.cards.size)
        assertEquals(RecurringKind.UNKNOWN, v.cards[0].kind)
        assertEquals("نامشخص", v.cards[0].badge)
        assertEquals("", v.cards[0].sign)
        assertEquals(0.0, v.monthlyExpense, 0.0)
        assertEquals(0.0, v.monthlyIncome, 0.0)
        assertEquals(listOf(1, 0, 0, 0, 0), listOf(v.allCount, v.expenseCount, v.incomeCount, v.transferCount, v.pausedCount))
    }

    /** اصلاح ۵: وضعیت تهی (مثل ویجت خانه) فعال است و در جمع ماهانه و بنر سررسید می‌آید؛ WebView آن را نادیده می‌گرفت. */
    @Test fun fix5EmptyStatusIsActive() {
        val r = RecurringRuleRecord(0, "1", "شارژ", "expense", 2_000_000.0, "شارژ", "صندوق", null, "monthly", null, "1405/09/01", "0", null, null)
        val v = RecurringPageRules.view(listOf(r), RecurringFilter.ALL, today)
        assertEquals(2_000_000.0, v.monthlyExpense, 0.0)
        assertEquals(1, v.dueCount)
        assertTrue(v.cards[0].due)
        assertTrue(v.cards[0].canRegister)
    }

    /** اصلاح ۶ و ۷ روی دادهٔ مرجع: بی‌تاریخ و `completed` سررسید نیستند؛ `completed` دکمهٔ ثبت و توقف ندارد. */
    @Test fun fix6And7DueAndCompleted() {
        val v = RecurringPageRules.view(seedRules, RecurringFilter.ALL, today)
        val noDate = v.cards.first { it.title == "انتقال بی‌تاریخ" }
        assertFalse(noDate.due); assertEquals("", noDate.nextDueText); assertTrue(noDate.canRegister)
        val done = v.cards.first { it.title == "قسط قدیمی" }
        assertFalse(done.due); assertFalse(done.canRegister); assertFalse(done.canToggle)
        val pastCompleted = seedRules.first { it.title == "قسط قدیمی" }.copy(nextDueDate = "1405/01/01")
        assertFalse(RecurringPageRules.isDue(pastCompleted, today))
        assertTrue(RecurringPageRules.isDueDate("1405/01/01", today))
        // تاریخ با ارقام فارسی فقط با `Ma` گذشته است (مقایسهٔ خام نه).
        assertTrue(RecurringPageRules.isDueDate("۱۴۰۵/۰۹/۱۰", today))
        assertFalse(RecurringPageRules.isDueDate("۱۴۰۵/۰۹/۲۲", today))
        assertTrue(RecurringPageRules.isDueDate("1405-09-19", today))
    }

    @Test fun frequencyLabelsAndMapperQuirks() {
        assertEquals("ماهانه", RecurringPageRules.frequencyLabel("custom"))
        assertEquals("ماهانه", RecurringPageRules.frequencyLabel(null))
        assertEquals("دو هفته یک‌بار", RecurringPageRules.frequencyLabel("biweekly"))
        val odd = LegacyJson.parseToJsonElement(
            """{"id":"a","title":"x","type":"expense","amount":"1500.5","dayOfMonth":"0","totalExecutions":"3","maxExecutions":0,"status":"active"}""",
        ).jsonObject
        val r = RecurringPageMapper.rule(RecurringRuleJsonMapper.fromJson(odd, 0))
        assertEquals(1500.5, r.amount!!, 0.0)
        assertEquals("0", r.dayOfMonthText) // رشتهٔ «0» در JS truthy است
        assertEquals("3", r.totalExecutionsText)
        assertNull(r.maxExecutionsText)
        val sc = LegacyJson.parseToJsonElement("""{"id":7,"name":"n","amount":250000,"enabled":1,"to":"","from":"صندوق"}""").jsonObject
        val s = RecurringPageMapper.shortcut(ShortcutJsonMapper.fromJson(sc, 0))
        assertEquals("250000", s.amountText)
        assertTrue(s.enabled)
        assertNull(s.toAccount)
        assertEquals("۲۵۰،۰۰۰ ریال · حساب: صندوق", ShortcutPageRules.subtitle(s, "ریال"))
    }

    @Test fun useCaseOnlyReadsAndResolvesLogos() = runBlocking {
        var ruleReads = 0
        var shortcutReads = 0
        val repo = object : RecurringPageRepository {
            override suspend fun getRules(): List<RecurringRuleRecord> { ruleReads++; return seedRules }
            override suspend fun getShortcuts(): List<ShortcutRecord> { shortcutReads++; return seedShortcuts }
        }
        val asked = mutableListOf<String>()
        val logos = object : BankLogoRepository {
            override suspend fun logo(shortName: String): ByteArray? { asked += shortName; return if (shortName == "ملت") byteArrayOf(1) else null }
        }
        val src = GetRecurringPageUseCase(repo, logos)(today)
        assertEquals(1, ruleReads); assertEquals(1, shortcutReads)
        assertEquals(setOf("ملت", "سامان", "ملی"), asked.toSet())
        assertEquals(setOf("ملت"), src.bankLogos.keys)
        assertEquals(12, src.rules.size); assertEquals(6, src.shortcuts.size); assertEquals(today, src.today)
    }
}
