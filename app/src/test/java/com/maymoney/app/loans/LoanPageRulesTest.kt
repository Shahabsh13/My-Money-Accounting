package com.maymoney.app.loans

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.InstallmentStatusFilter
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.LoanCard
import com.maymoney.app.domain.model.LoanIconKind
import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageSource
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.model.LoanScheduleSelection
import com.maymoney.app.domain.model.LoanTypeBadge
import com.maymoney.app.domain.repository.LoanPageRepository
import com.maymoney.app.domain.usecase.loans.GetLoanPageUseCase
import com.maymoney.app.domain.usecase.loans.LoanPageRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «وام‌ها و تسهیلات» (۵j-1) در برابر مرجع WebView (`loans/loans-reference.json`: `Sq` + اسکریپت‌های
 * 195/197/105/069 در Chromium، ۱۲ نما: فهرست وام/خرید در دو وضعیت و زمان‌بندی اقساط با فیلتر وام و وضعیت).
 */
class LoanPageRulesTest {
    private val fixture: JsonObject = Json.parseToJsonElement(
        javaClass.getResourceAsStream("/loans/loans-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private val loans: List<Loan> = fixture["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i) }
    private val installments: List<Installment> =
        fixture["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i) }
    private val today = fixture["today"]!!.jsonPrimitive.content
    private val source = LoanPageSource(loans, installments, today)

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it != JsonNull }?.contentOrNull
    private fun JsonObject.strings(key: String): List<String>? = (this[key] as? JsonArray)?.map { it.jsonPrimitive.content }
    private fun money(v: Long): String = Numbers.formatMoney(v.toDouble(), null)

    private fun detail(card: LoanCard): String =
        card.detailPrefix + " " + card.dateLabel + " • " + card.countText + " " + card.countUnit

    @Test
    fun everyViewMatchesWebViewReference() {
        val views = fixture["views"]!!.jsonObject
        assertEquals(12, views.size)
        for ((name, v) in views) {
            val ref = v.jsonObject
            val tab = if (ref.str("tab") == "purchases") LoanPageTab.PURCHASES else LoanPageTab.LOANS
            val filter = if (ref.str("filter") == "completed") LoanListFilter.COMPLETED else LoanListFilter.ACTIVE
            val selection = ref.str("scheduleStatus")?.let { status ->
                LoanScheduleSelection(
                    loanId = ref.str("scheduleLoan")?.let { LegacyId(it, true) },
                    status = InstallmentStatusFilter.valueOf(status.uppercase()),
                )
            }
            val view = LoanPageRules.view(source, tab, filter, selection)
            if (selection == null) assertEquals(name, ref.strings("statusTabs"), listOf(view.activeCountText, view.completedCountText))
            ref.strings("summary")?.let { s ->
                val sum = view.summary
                val purchase = tab == LoanPageTab.PURCHASES
                assertEquals(name, money(sum.totalValue), s[2])
                assertEquals(name, money(if (purchase) sum.downPayments else sum.totalRepay), s[4])
                assertEquals(name, money(sum.paidAmount), s[6])
                assertEquals(name, money(sum.remaining), s[8])
                assertEquals(name, "%" + LoanPageRules.te(sum.progressPercent.toString()), s[10])
            }
            if (selection == null) {
                val cards = ref["cards"]!!.jsonArray.map { it.jsonObject }
                assertEquals(name, cards.map { it.str("name") }, view.cards.map { it.name })
                for ((c, card) in cards.zip(view.cards)) {
                    val at = "$name/${card.name}"
                    val chips = listOfNotNull(card.badge.label, card.seller, "تسویه شده".takeIf { card.completed }, "قسط معوقه دارد".takeIf { card.hasOverdue })
                    assertEquals(at, c.strings("chips"), chips)
                    assertEquals(at, c.str("detail"), detail(card))
                    val grid = c["grid"]!!.jsonArray.map { row -> row.jsonArray.map { it.jsonPrimitive.content } }
                    // انحراف عمدی (پرسش ۱۴، تصمیم مالک، A-3؛ پیش‌تر اصلاح ۳ که مقدار را «مانده اقساط» می‌کرد): WebView خانهٔ
                    // دوم قرعه‌کشی را «مانده تقسیط‌شده:» با مبلغ ثابت کل می‌نامد؛ Native همان مبلغ مرجع را با عنوان
                    // «مبلغ کل سهم:» نشان می‌دهد. مقدار با مرجع برابر است و فقط عنوان عوض شده؛ مرجع دست نخورده است.
                    val expectedGrid = if (card.badge == LoanTypeBadge.LOTTERY && !card.secondIsDownPayment) {
                        assertEquals(at, money(card.amount), grid[1][1])
                        assertEquals(at, "مانده تقسیط‌شده:", grid[1][0])
                        listOf(grid[0], listOf("مبلغ کل سهم:", grid[1][1]), grid[2], grid[3])
                    } else {
                        grid
                    }
                    assertEquals(
                        at,
                        expectedGrid,
                        listOf(
                            listOf(card.amountLabel, money(card.amount)),
                            listOf(card.secondLabel, money(card.secondAmount)),
                            listOf(card.paidLabel, money(card.paidSum) + card.paidCountText),
                            listOf(card.remainingLabel, money(card.remaining)),
                        ),
                    )
                    assertEquals(at, c.str("fee"), card.upfrontFee?.let { "کارمزد اولیه کسر شده توسط بانک:" + money(it) })
                    val lottery = card.lotteryReceived?.let { received ->
                        if (received) listOf("وجه قرعه‌کشی دریافت شده است")
                        else listOfNotNull("وجه قرعه‌کشی هنوز دریافت نشده است", card.lotteryNote?.let { "نوبت: $it" }, "ثبت دریافت وجه قرعه")
                    }
                    assertEquals(at, c.strings("lottery"), lottery)
                    assertEquals(at, c.strings("progress"), listOf(card.progressText, "%" + LoanPageRules.te(card.progressPercent.toString())))
                    assertEquals(at, c.str("bar"), "${card.progressPercent}%")
                    assertEquals(at, c.strings("footer"), listOf(card.linkText, card.note))
                    assertEquals(at, if (tab == LoanPageTab.LOANS) LoanIconKind.LOAN_LOGO else LoanIconKind.GLYPH, card.iconKind)
                }
                val empty = ref.strings("empty")!!
                if (empty.isEmpty()) assertNull(name, view.emptyTitle)
                assertNull(name, view.schedule)
            } else {
                val sch = view.schedule!!
                assertEquals(name, ref.str("banner"), sch.bannerText?.let { it + "نمایش معوقه‌ها" })
                assertEquals(
                    name,
                    ref.strings("chips"),
                    listOf("همه اقساط (" + LoanPageRules.te(sch.totalCount.toString()) + ")", "در انتظار", "سررسید گذشته (" + LoanPageRules.te(sch.overdueCount.toString()) + ")", "پرداخت‌شده"),
                )
                val select = ref["select"]!!.jsonObject
                assertEquals(name, select.str("text"), sch.selectedText)
                assertEquals(name, select.strings("options"), sch.options.map { it.second })
                val rows = ref["rows"]!!.jsonArray.map { it.jsonObject }
                assertEquals(name, rows.size, sch.rows.size)
                for ((r, row) in rows.zip(sch.rows)) {
                    val at = "$name/${row.label}"
                    assertEquals(at, r.str("name"), row.loanName)
                    assertEquals(at, r.str("label"), row.label)
                    assertEquals(at, r.str("due"), row.dueText)
                    assertEquals(at, r.str("marker"), if (row.overdue) "● سررسید گذشته" else row.paidText)
                    assertEquals(at, r.str("amount"), money(row.amount))
                    assertEquals(at, (r["strike"] as JsonPrimitive).booleanOrNull, row.paid)
                    assertEquals(at, r.str("button"), if (row.paid) "icon" else "پرداخت")
                    assertEquals(at, if (tab == LoanPageTab.LOANS) LoanIconKind.LOAN_LOGO else LoanIconKind.GLYPH, row.iconKind)
                }
                if (rows.isEmpty()) assertEquals(name, ref.strings("empty"), listOf(sch.emptyText))
            }
        }
    }

    @Test
    fun emptyAndEdgeStates() {
        val empty = LoanPageRules.view(LoanPageSource(emptyList(), emptyList(), today), LoanPageTab.LOANS, LoanListFilter.ACTIVE, null)
        assertEquals("وامی ثبت نشده است", empty.emptyTitle)
        assertEquals("ثبت اولین وام", empty.emptyButton)
        assertEquals("در حال پرداخت (۰)", empty.activeCountText)
        assertEquals(0, empty.summary.progressPercent)
        // همهٔ خریدها تسویه‌شده ⇒ جعبهٔ فشردهٔ 195 در «در حال پرداخت».
        val settled = LoanPageSource(loans.filter { it.type == "other_installment" }, installments, today)
        val compact = LoanPageRules.view(settled, LoanPageTab.PURCHASES, LoanListFilter.ACTIVE, null)
        assertTrue(compact.emptyIsCompact)
        assertEquals("موردی با اقساط در حال پرداخت یافت نشد.", compact.emptyTitle)
        assertNull(compact.emptyBody)
        // قسطی که وامی با نامش نیست شمارهٔ خودش را نگه می‌دارد (069).
        assertEquals(LoanIconKind.NUMBER, LoanPageRules.visual("ناشناخته", loans).first)
        assertEquals(LoanIconKind.GLYPH to "📱", LoanPageRules.visual(" گوشی  موبایل ", loans))
        // برچسب تاریخ 105.
        assertEquals("امروز، ۱۹ آذر ۱۴۰۵", LoanPageRules.dateLabel("1405/09/19", today))
        assertEquals("دیروز، ۳۰ آبان ۱۴۰۵", LoanPageRules.dateLabel("۱۴۰۵/۰۸/۳۰", "1405/09/01"))
        assertEquals("پنجشنبه، ۱۰ اردیبهشت ۱۴۰۵", LoanPageRules.dateLabel("1405-2-10", today))
        assertEquals("۱۴۰۵/۱۳/۰۱", LoanPageRules.dateLabel("1405/13/01", today))
        assertTrue(LoanPageRules.isBefore("۱۴۰۵/۰۹/۱۸", today))
    }

    private fun loan(i: Int, id: Long, type: String, name: String, status: String?, icon: String? = null, received: Boolean? = null) =
        LoanJsonMapper.fromJson(
            buildJsonObject {
                put("id", id)
                put("type", type)
                put("name", name)
                put("amount", 12_000_000L)
                put("installmentsCount", 4)
                put("installmentAmount", 3_000_000L)
                put("receiveDate", "1405/01/01")
                if (icon != null) put("icon", icon)
                if (received != null) put("isLotteryReceived", received)
                if (status != null) put("status", status)
            },
            i,
        )

    private fun inst(i: Int, id: Long, loanId: Long, loanName: String, status: String, amount: Long?) =
        InstallmentJsonMapper.fromJson(
            buildJsonObject {
                put("id", id)
                put("loanId", loanId)
                put("loanName", loanName)
                put("installmentNumber", i + 1)
                put("totalInstallments", 4)
                if (amount != null) put("amount", amount)
                put("dueDate", "1405/02/0" + (i + 1))
                put("status", status)
            },
            i,
        )

    /** اصلاح ۱: هر وامی که تسویه نشده (هر وضعیتی بجز `completed`) در «در حال پرداخت» است؛ هر مورد دقیقاً در یک زبانه. */
    @Test
    fun fix1EveryUnsettledLoanIsInProgress() {
        val items = listOf(
            loan(0, 1, "bank_loan", "فعال", "active"),
            loan(1, 2, "org_loan", "بی‌وضعیت", null),
            loan(2, 3, "personal", "وضعیت ناشناخته", "paused"),
            loan(3, 4, "bank_loan", "تسویه", "completed"),
        )
        val src = LoanPageSource(items, emptyList(), today)
        val active = LoanPageRules.view(src, LoanPageTab.LOANS, LoanListFilter.ACTIVE, null)
        val done = LoanPageRules.view(src, LoanPageTab.LOANS, LoanListFilter.COMPLETED, null)
        // قبل: «در حال پرداخت (۱)» و دو وام آخر غیرتسویه در هیچ زبانه‌ای نبودند.
        assertEquals("در حال پرداخت (۳)", active.activeCountText)
        assertEquals("تسویه شده (۱)", active.completedCountText)
        assertEquals(listOf("فعال", "بی‌وضعیت", "وضعیت ناشناخته"), active.cards.map { it.name })
        assertEquals(listOf("تسویه"), done.cards.map { it.name })
        assertEquals(3, active.summary.activeCount)
        assertEquals(items.map { it.name }.toSet(), (active.cards + done.cards).map { it.name }.toSet())
        assertEquals(items.size, active.cards.size + done.cards.size)
        // خریدها همان قاعده را داشتند و دارند.
        val purchases = LoanPageSource(listOf(loan(0, 5, "purchase", "خرید", null), loan(1, 6, "lottery", "قرعه", "paused")), emptyList(), today)
        val pv = LoanPageRules.view(purchases, LoanPageTab.PURCHASES, LoanListFilter.ACTIVE, null)
        assertEquals("در حال پرداخت (۲)", pv.activeCountText)
        assertEquals(2, pv.cards.size)
        assertEquals(2, pv.summary.activeCount)
    }

    /** اصلاح ۲: قسط بی‌مبلغ در همهٔ جمع‌ها صریحاً صفر است (WebView: `NaN`). */
    @Test
    fun fix2InstallmentWithoutAmountIsZero() {
        val items = listOf(loan(0, 1, "bank_loan", "وام", "active"), loan(1, 2, "purchase", "خرید", "active"))
        val all = listOf(
            inst(0, 11, 1, "وام", "paid", 3_000_000L),
            inst(1, 12, 1, "وام", "paid", null),
            inst(2, 13, 1, "وام", "pending", null),
            inst(0, 21, 2, "خرید", "paid", null),
        )
        assertEquals(0L, LoanPageRules.amountOf(all[1]))
        val src = LoanPageSource(items, all, today)
        val v = LoanPageRules.view(src, LoanPageTab.LOANS, LoanListFilter.ACTIVE, null)
        assertEquals(3_000_000L, v.summary.paidAmount)
        assertEquals(9_000_000L, v.summary.remaining)
        assertEquals(25, v.summary.progressPercent)
        val card = v.cards.single()
        assertEquals(3_000_000L, card.paidSum)
        assertEquals(" (۲ قسط)", card.paidCountText)
        assertEquals(9_000_000L, card.remaining)
        assertEquals(25, card.progressPercent)
        val rows = LoanPageRules.view(src, LoanPageTab.LOANS, LoanListFilter.ACTIVE, LoanScheduleSelection(null, InstallmentStatusFilter.ALL))
            .schedule!!.rows
        assertEquals(listOf(3_000_000L, 0L, 0L), rows.map { it.amount })
        val p = LoanPageRules.view(src, LoanPageTab.PURCHASES, LoanListFilter.ACTIVE, null)
        assertEquals(0L, p.summary.paidAmount)
        assertEquals(12_000_000L, p.summary.remaining)
        assertEquals(0, p.cards.single().progressPercent)
    }

    /**
     * اصلاح ۳: مانده‌ای که صندوق قرعه‌کشی هنوز بدهکار است = کل − سهم‌های پرداخت‌شده («مانده اقساط»). دریافت وجه قرعه
     * (`zt`) فقط درآمد ثبت می‌کند و بدهی سهم‌ها را کم نمی‌کند، پس دریافت‌شده/نشده مانده را عوض نمی‌کند. از پرسش ۱۴
     * (تصمیم مالک، A-3) خانهٔ دوم دیگر این مانده را تکرار نمی‌کند و «مبلغ کل سهم:» است (آزمون
     * [q14LotteryCardSecondCellIsTotalShareAmount])؛ مانده همچنان در «مانده اقساط» assert می‌شود.
     */
    @Test
    fun fix3LotteryRemainingIsAmountStillOwed() {
        for (received in listOf(false, true)) {
            val items = listOf(loan(0, 1, "lottery", "قرعه", "active", received = received))
            val paid = (0 until 3).map { inst(it, 10L + it, 1, "قرعه", "paid", 3_000_000L) } + inst(3, 13, 1, "قرعه", "pending", 3_000_000L)
            val card = LoanPageRules.view(LoanPageSource(items, paid, today), LoanPageTab.PURCHASES, LoanListFilter.ACTIVE, null).cards.single()
            // پرسش ۱۴ (تصمیم مالک، A-3): عنوان و مقدار خانهٔ دوم عوض شد (پیش‌تر «مانده تقسیط‌شده:» ۳٬۰۰۰٬۰۰۰ = مانده).
            assertEquals("مبلغ کل سهم:", card.secondLabel)
            assertFalse(card.secondIsDownPayment)
            assertEquals(received, card.lotteryReceived)
            // مانده‌ای که هنوز بدهکار است (اصلاح ۳) حالا فقط در «مانده اقساط» است: ۱۲٬۰۰۰٬۰۰۰ − ۹٬۰۰۰٬۰۰۰.
            assertEquals(3_000_000L, card.remaining)
            assertEquals(12_000_000L, card.secondAmount)
        }
        val settledShares = (0 until 4).map { inst(it, 10L + it, 1, "قرعه", "paid", 3_000_000L) }
        val done = LoanPageRules.view(
            LoanPageSource(listOf(loan(0, 1, "lottery", "قرعه", "active", received = true)), settledShares, today),
            LoanPageTab.PURCHASES,
            LoanListFilter.ACTIVE,
            null,
        ).cards.single()
        // پرسش ۱۴: خانهٔ دوم مبلغ کل سهم است (پیش‌تر ۰ = مانده)؛ مانده‌ی بدهی صفر است.
        assertEquals(0L, done.remaining)
        assertEquals(12_000_000L, done.secondAmount)
        // خرید عادی بدون پیش‌پرداخت تغییری نکرده است (همان `totalFinanced` ثابت WebView).
        val purchase = LoanPageRules.view(
            LoanPageSource(listOf(loan(0, 2, "purchase", "خرید", "active")), listOf(inst(0, 20, 2, "خرید", "paid", 3_000_000L)), today),
            LoanPageTab.PURCHASES,
            LoanListFilter.ACTIVE,
            null,
        ).cards.single()
        assertEquals(12_000_000L, purchase.secondAmount)
        assertEquals(9_000_000L, purchase.remaining)
    }

    /**
     * پرسش ۱۴ (تصمیم مالک ۲۰۲۶-۱۲-۱۵، اجرا در A-3): خانهٔ دوم کارت قرعه‌کشی بی‌پیش‌پرداخت «مبلغ کل سهم:» است با مبلغ
     * ثابت تقسیط‌شدهٔ WebView (`ft` = `totalRepaymentAmount || amount − downPaymentAmount`)، فقط‌خواندنی؛ با پرداخت سهم یا
     * دریافت وجه عوض نمی‌شود و «مبلغ کل سهم − اقساط پرداخت‌شده = مانده اقساط». وام، خرید و قرعه‌کشی با پیش‌پرداخت
     * خانهٔ خود را نگه می‌دارند.
     */
    @Test
    fun q14LotteryCardSecondCellIsTotalShareAmount() {
        val shares = (0 until 4).map { inst(it, 10L + it, 1, "قرعه", if (it < 3) "paid" else "pending", 3_000_000L) }
        for (received in listOf(false, true)) {
            val card = LoanPageRules.view(
                LoanPageSource(listOf(loan(0, 1, "lottery", "قرعه", "active", received = received)), shares, today),
                LoanPageTab.PURCHASES,
                LoanListFilter.ACTIVE,
                null,
            ).cards.single()
            assertEquals(LoanPageRules.LOTTERY_TOTAL_SHARE_LABEL, card.secondLabel)
            assertEquals("مبلغ کل سهم:", card.secondLabel)
            assertEquals(12_000_000L, card.secondAmount)
            assertEquals(9_000_000L, card.paidSum)
            assertEquals(card.secondAmount - card.paidSum, card.remaining)
        }
        val purchase = LoanPageRules.view(
            LoanPageSource(listOf(loan(0, 2, "purchase", "خرید", "active")), emptyList(), today),
            LoanPageTab.PURCHASES,
            LoanListFilter.ACTIVE,
            null,
        ).cards.single()
        assertEquals("مانده تقسیط‌شده:", purchase.secondLabel)
        val bank = LoanPageRules.view(
            LoanPageSource(listOf(loan(0, 3, "bank_loan", "وام", "active")), emptyList(), today),
            LoanPageTab.LOANS,
            LoanListFilter.ACTIVE,
            null,
        ).cards.single()
        assertEquals("کل بازپرداخت:", bank.secondLabel)
    }

    /** اصلاح ۴: آیکون با شناسهٔ وام، پس دو مورد هم‌نام هر کدام آیکون خودشان را دارند؛ بدون شناسه، جست‌وجوی نام 069. */
    @Test
    fun fix4IconsMatchByLoanId() {
        val items = listOf(
            loan(0, 1, "purchase", "اقساط", "active", icon = "📱"),
            loan(1, 2, "purchase", "اقساط", "active", icon = "🚗"),
            loan(2, 3, "bank_loan", "مشترک", "active"),
            loan(3, 4, "lottery", "مشترک", "active", icon = "🎟️"),
        )
        val all = listOf(inst(0, 11, 1, "اقساط", "pending", 1L), inst(1, 21, 2, "اقساط", "pending", 1L))
        val src = LoanPageSource(items, all, today)
        val p = LoanPageRules.view(src, LoanPageTab.PURCHASES, LoanListFilter.ACTIVE, null)
        // قبل: هر دو کارت «اقساط» شکلک 📱 و کارت «مشترک» خرید لوگوی وام بانکی هم‌نام را می‌گرفت.
        assertEquals(listOf("📱", "🚗", "🎟️"), p.cards.map { it.glyph })
        assertEquals(listOf(LoanIconKind.GLYPH, LoanIconKind.GLYPH, LoanIconKind.GLYPH), p.cards.map { it.iconKind })
        assertEquals(LoanIconKind.LOAN_LOGO, LoanPageRules.view(src, LoanPageTab.LOANS, LoanListFilter.ACTIVE, null).cards.single().iconKind)
        val rows = LoanPageRules.view(src, LoanPageTab.PURCHASES, LoanListFilter.ACTIVE, LoanScheduleSelection(null, InstallmentStatusFilter.ALL))
            .schedule!!.rows
        assertEquals(listOf("📱", "🚗"), rows.map { it.glyph })
        // شناسهٔ وام عددی یا رشته‌ای (`String(loanId)`)، و بازگشت به نام وقتی شناسه نیست یا پیدا نمی‌شود.
        assertEquals(LoanIconKind.GLYPH to "🚗", LoanPageRules.visual(LegacyId("2", false), "اقساط", items))
        assertEquals(LoanIconKind.GLYPH to "📱", LoanPageRules.visual(null, "اقساط", items))
        assertEquals(LoanIconKind.GLYPH to "📱", LoanPageRules.visual(LegacyId("99", true), "اقساط", items))
        assertEquals(LoanIconKind.NUMBER to null, LoanPageRules.visual(LegacyId("99", true), "ناشناخته", items))
    }

    @Test
    fun useCaseOnlyReads() = runBlocking {
        var reads = 0
        val repo = object : LoanPageRepository {
            override suspend fun getLoans(): List<Loan> { reads++; return loans }
            override suspend fun getInstallments(): List<Installment> { reads++; return installments }
        }
        val src = GetLoanPageUseCase(repo)(today)
        assertEquals(2, reads)
        assertEquals(source, src)
    }
}
