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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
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
    private fun money(v: Long): String = Numbers.formatMoney(v.toDouble(), "rial", null)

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
                    assertEquals(
                        at,
                        grid,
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
