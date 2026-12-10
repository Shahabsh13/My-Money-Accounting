package com.maymoney.app.domain.usecase.loans

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.InstallmentRow
import com.maymoney.app.domain.model.InstallmentStatusFilter
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.LoanCard
import com.maymoney.app.domain.model.LoanIconKind
import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageSource
import com.maymoney.app.domain.model.LoanPageSummary
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.model.LoanScheduleSelection
import com.maymoney.app.domain.model.LoanScheduleView
import com.maymoney.app.domain.model.LoanTypeBadge
import com.maymoney.app.domain.model.LoansPageView

/**
 * قواعد خالص صفحهٔ «وام‌ها و تسهیلات» / «خرید و اقساط» (کامپوننت `Sq` در `067-inline.js`) با لایه‌های DOM:
 * 195 (زبانه‌های وضعیت «در حال پرداخت/تسویه شده»، پنهان کردن «لیست/زمان‌بندی» و «همه وام‌ها»، سادهٔ «تاریخ دریافت»)،
 * 197 (سادهٔ «تاریخ ثبت»)، 105 (برچسب تاریخ «روز هفته، روز ماه سال») و 069 (`decorateLoanRecords`: لوگوی وام/شکلک).
 * هیچ قاعدهٔ مالی تغییر نکرده است: جمع‌ها همان `me`/`fe` و `||` جاوااسکریپت (صفر = نبود مقدار) است.
 */
object LoanPageRules {
    private const val LOANS_EMPTY_TITLE = "وامی ثبت نشده است"
    private const val LOANS_EMPTY_BODY = "برای ثبت وام بانکی، قرض‌الحسنه سازمانی یا قرض شخصی روی دکمه «ثبت وام جدید» کلیک کنید."
    private const val PURCHASES_EMPTY_TITLE = "خرید اقساطی یا صندوقی ثبت نشده است"
    private const val PURCHASES_EMPTY_BODY =
        "برای ثبت قسط بیمه خودرو، دیجی‌کالا، اسنپ‌پی، قرعه‌کشی فامیلی یا سایر اقساط روی دکمه «ثبت خرید / قسط جدید» کلیک کنید."
    private const val ACTIVE_PURCHASES_EMPTY = "موردی با اقساط در حال پرداخت یافت نشد."
    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    private val weekdays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

    /** نوع وام (`$e`). */
    fun isLoan(loan: Loan): Boolean = loan.type == "bank_loan" || loan.type == "org_loan" || loan.type == "personal"

    /** نوع خرید (`pe`). */
    fun isPurchase(loan: Loan): Boolean = loan.type == "purchase" || loan.type == "lottery" || loan.type == "other_installment"

    /** `Ma(dueDate, today)`: مقایسهٔ رشته‌ای پس از تبدیل ارقام فارسی و «-» به «/». */
    fun isBefore(date: String?, today: String): Boolean = normalize(date) < normalize(today)

    /** سررسید گذشته: قسط `pending` که `Ma(dueDate, today)`. */
    fun isOverdue(item: Installment, today: String): Boolean = item.status == "pending" && isBefore(item.dueDate, today)

    /** نمای کامل یک زبانه. [schedule] null یعنی فهرست. */
    fun view(source: LoanPageSource, tab: LoanPageTab, filter: LoanListFilter, schedule: LoanScheduleSelection?): LoansPageView {
        val purchases = tab == LoanPageTab.PURCHASES
        val items = source.loans.filter { if (purchases) isPurchase(it) else isLoan(it) }
        val ids = items.map { it.id }.toSet()
        val inst = source.installments.filter { it.loanId in ids }
        val summary = if (purchases) purchaseSummary(items, inst) else loanSummary(items, inst)
        val activeCount = if (purchases) items.size - summary.completedCount else summary.activeCount
        val listed = when {
            filter == LoanListFilter.COMPLETED -> items.filter { it.status == "completed" }
            purchases -> items.filter { it.status != "completed" }
            else -> items.filter { it.status == "active" }
        }
        val cards = listed.map { card(it, inst, source) }
        val compact = purchases && filter == LoanListFilter.ACTIVE && items.isNotEmpty() && listed.isEmpty()
        val originalEmpty = listed.isEmpty() && !compact
        return LoansPageView(
            tab = tab,
            summary = summary,
            activeCountText = "در حال پرداخت (" + te(activeCount.toString()) + ")",
            completedCountText = "تسویه شده (" + te(summary.completedCount.toString()) + ")",
            filter = filter,
            cards = cards,
            emptyTitle = when {
                compact -> ACTIVE_PURCHASES_EMPTY
                originalEmpty -> if (purchases) PURCHASES_EMPTY_TITLE else LOANS_EMPTY_TITLE
                else -> null
            },
            emptyBody = if (originalEmpty) (if (purchases) PURCHASES_EMPTY_BODY else LOANS_EMPTY_BODY) else null,
            emptyButton = if (originalEmpty) (if (purchases) "ثبت اولین خرید یا قسط" else "ثبت اولین وام") else null,
            emptyIsCompact = compact,
            schedule = schedule?.let { scheduleView(it, items, inst, source, purchases) },
        )
    }

    /** خلاصهٔ وام‌ها (`me`). */
    fun loanSummary(loans: List<Loan>, inst: List<Installment>): LoanPageSummary {
        val principal = loans.sumOf { or0(it.amount) }
        val repay = loans.sumOf { or0(it.totalRepaymentAmount).takeIf { v -> v != 0L } ?: or0(it.amount) }
        val paid = inst.filter { it.status == "paid" }.sumOf { or0(it.amount) }
        return LoanPageSummary(
            totalValue = principal,
            downPayments = 0,
            totalRepay = repay,
            paidAmount = paid,
            remaining = maxOf(0, repay - paid),
            activeCount = loans.count { it.status == "active" },
            completedCount = loans.count { it.status == "completed" },
            progressPercent = percent(paid, repay),
        )
    }

    /** خلاصهٔ خریدها (`fe`): مبلغ تقسیط‌شده = `totalRepaymentAmount || amount − downPaymentAmount`. */
    fun purchaseSummary(items: List<Loan>, inst: List<Installment>): LoanPageSummary {
        val value = items.sumOf { or0(it.amount) }
        val down = items.sumOf { or0(it.downPaymentAmount) }
        val financed = items.sumOf { financed(it) }
        val paid = inst.filter { it.status == "paid" }.sumOf { or0(it.amount) }
        return LoanPageSummary(
            totalValue = value,
            downPayments = down,
            totalRepay = financed,
            paidAmount = paid,
            remaining = maxOf(0, financed - paid),
            activeCount = items.count { it.status == "active" },
            completedCount = items.count { it.status == "completed" },
            progressPercent = percent(paid, financed),
        )
    }

    private fun financed(loan: Loan): Long =
        or0(loan.totalRepaymentAmount).takeIf { it != 0L } ?: (or0(loan.amount) - or0(loan.downPaymentAmount))

    private fun card(loan: Loan, inst: List<Installment>, source: LoanPageSource): LoanCard {
        val purchase = isPurchase(loan)
        val badge = LoanTypeBadge.of(loan.type)!!
        val own = inst.filter { it.loanId == loan.id }
        val paidItems = own.filter { it.status == "paid" }
        val paidSum = paidItems.sumOf { or0(it.amount) }
        val total = if (purchase) financed(loan) else (or0(loan.totalRepaymentAmount).takeIf { it != 0L } ?: or0(loan.amount))
        val lottery = loan.type == "lottery"
        val hasDown = loan.hasDownPayment == true && or0(loan.downPaymentAmount) != 0L
        val (kind, glyph) = visual(loan.name, source.loans)
        val count = loan.installmentsCount
        return LoanCard(
            id = loan.id,
            name = loan.name.orEmpty(),
            badge = badge,
            iconKind = if (kind == LoanIconKind.NUMBER) LoanIconKind.GLYPH else kind,
            glyph = if (kind == LoanIconKind.NUMBER) (loan.icon ?: if (purchase) "🛍️" else "🏦") else glyph,
            seller = if (purchase) loan.sellerOrProvider?.takeIf { it.isNotEmpty() } else null,
            completed = loan.status == "completed",
            hasOverdue = own.any { isOverdue(it, source.today) },
            detailPrefix = if (purchase) "تاریخ ثبت:" else "تاریخ دریافت:",
            dateLabel = dateLabel(loan.receiveDate, source.today),
            countText = te(count?.toString()),
            countUnit = if (lottery) "سهم" else "قسط",
            detailFallbackAmount = if (count == null) or0(loan.installmentAmount) else null,
            amountLabel = if (!purchase) "اصل وام:" else if (lottery) "مبلغ کل قرعه:" else "مبلغ کل فاکتور:",
            amount = or0(loan.amount),
            secondLabel = if (!purchase) "کل بازپرداخت:" else if (hasDown) "پیش‌پرداخت نقدی:" else "مانده تقسیط‌شده:",
            secondAmount = if (purchase && hasDown) or0(loan.downPaymentAmount) else total,
            secondIsDownPayment = purchase && hasDown,
            paidLabel = if (purchase) "اقساط پرداخت‌شده:" else "پرداخت‌شده:",
            paidSum = paidSum,
            paidCountText = " (" + te(paidItems.size.toString()) + " قسط)",
            remainingLabel = if (purchase) "مانده اقساط:" else "مانده بدهی:",
            remaining = maxOf(0, total - paidSum),
            upfrontFee = if (!purchase && loan.hasUpfrontFee == true && or0(loan.upfrontFeeAmount) != 0L) loan.upfrontFeeAmount else null,
            lotteryReceived = if (lottery) loan.isLotteryReceived == true else null,
            lotteryNote = if (lottery) loan.lotteryRoundNote?.takeIf { it.isNotEmpty() } else null,
            progressText = (if (purchase) "وضعیت تسویه اقساط: " else "وضعیت بازپرداخت: ") +
                te(paidItems.size.toString()) + " از " + te(count?.toString()) + " قسط",
            progressPercent = percent(paidSum, total),
            linkText = if (purchase) "مشاهده و تسویه اقساط این مورد" else "مشاهده و تسویه اقساط این وام",
            note = loan.description?.takeIf { it.isNotEmpty() } ?: "بدون یادداشت",
        )
    }

    private fun scheduleView(
        selection: LoanScheduleSelection,
        items: List<Loan>,
        inst: List<Installment>,
        source: LoanPageSource,
        purchases: Boolean,
    ): LoanScheduleView {
        val today = source.today
        val overdue = inst.count { isOverdue(it, today) }
        val rows = inst.filter { item ->
            if (selection.loanId != null && item.loanId != selection.loanId) return@filter false
            when (selection.status) {
                InstallmentStatusFilter.PENDING -> item.status == "pending" && !isBefore(item.dueDate, today)
                InstallmentStatusFilter.OVERDUE -> isOverdue(item, today)
                InstallmentStatusFilter.PAID -> item.status == "paid"
                InstallmentStatusFilter.ALL -> true
            }
        }.sortedBy { it.dueDate.orEmpty() }
            .map { row(it, source) }
        val allText = if (purchases) "فیلتر بر اساس خرید/صندوق: همه موارد" else "فیلتر بر اساس وام: همه وام‌ها"
        val options = listOf<Pair<LegacyId?, String>>(null to allText) + items.map { it.id to it.name.orEmpty() }
        return LoanScheduleView(
            selection = selection,
            overdueCount = overdue,
            totalCount = inst.size,
            bannerText = if (overdue > 0) "شما " + te(overdue.toString()) + (if (purchases) " قسط خرید" else " قسط وام") + " سررسید گذشته دارید!" else null,
            selectedText = options.firstOrNull { it.first == selection.loanId }?.second ?: allText,
            options = options,
            rows = rows,
            emptyText = if (purchases) "هیچ قسط خریدی با فیلترهای انتخابی یافت نشد." else "هیچ قسط وامی با فیلترهای انتخابی یافت نشد.",
        )
    }

    private fun row(item: Installment, source: LoanPageSource): InstallmentRow {
        val paid = item.status == "paid"
        val (kind, glyph) = visual(item.loanName, source.loans)
        return InstallmentRow(
            id = item.id,
            loanId = item.loanId,
            loanName = item.loanName.orEmpty(),
            numberText = te(item.installmentNumber?.toString()),
            label = "قسط " + te(item.installmentNumber?.toString()) + " از " + te(item.totalInstallments?.toString()),
            dueText = "سررسید: " + dateLabel(item.dueDate, source.today),
            overdue = isOverdue(item, source.today),
            paid = paid,
            paidText = if (paid && !item.paidDate.isNullOrEmpty()) "● پرداخت در " + dateLabel(item.paidDate, source.today) else null,
            amount = or0(item.amount),
            iconKind = kind,
            glyph = glyph,
        )
    }

    /**
     * 069 `decorateLoanRecords`: اولین وامی که نام trim‌شده‌اش با عنوان یکی است؛ خرید ⇒ شکلک `icon || 🛍️`، وام ⇒ لوگوی
     * 068، بدون وام ⇒ [LoanIconKind.NUMBER] (کارت: همان شکلک اصلی `Sq`).
     */
    fun visual(name: String?, loans: List<Loan>): Pair<LoanIconKind, String?> {
        val key = clean(name)
        val loan = loans.firstOrNull { clean(it.name) == key && key.isNotEmpty() } ?: return LoanIconKind.NUMBER to null
        val purchase = clean(loan.type).lowercase().let { it == "purchase" || it == "lottery" || it == "other_installment" }
        return if (purchase) LoanIconKind.GLYPH to (clean(loan.icon).ifEmpty { "🛍️" }) else LoanIconKind.LOAN_LOGO to null
    }

    /**
     * برچسب تاریخ اسکریپت 105: «امروز، …» / «دیروز، …» یا «روز هفته، روز ماه سال» با ارقام فارسی؛ تاریخ نامعتبر همان
     * متن با ارقام فارسی (`te`).
     */
    fun dateLabel(raw: String?, today: String): String {
        val text = raw.orEmpty().replace(Regex("\\s+"), " ").trim()
        val m = Regex("^(\\d{4})/(\\d{1,2})/(\\d{1,2})$").find(normalize(text)) ?: return te(text)
        val (y, mo, d) = m.destructured.toList().map { it.toInt() }
        if (y == 0 || mo !in 1..12 || d !in 1..31) return te(text)
        val key = "$y/" + pad(mo) + "/" + pad(d)
        val full = te(d.toString()) + " " + months[mo - 1] + " " + te(y.toString())
        if (key == normalize(today)) return "امروز، $full"
        if (key == yesterday(normalize(today))) return "دیروز، $full"
        return weekdays[weekdayIndex(y, mo, d)] + "، " + full
    }

    /** ارقام فارسی (`te`). */
    fun te(value: String?): String {
        if (value == null) return ""
        val digits = "۰۱۲۳۴۵۶۷۸۹"
        return buildString { value.forEach { append(if (it in '0'..'9') digits[it - '0'] else it) } }
    }

    private fun percent(paid: Long, total: Long): Int =
        if (total > 0) minOf(100L, Math.floor(paid.toDouble() / total * 100 + 0.5).toLong()).toInt() else 0

    private fun or0(v: Long?): Long = v ?: 0L

    private fun clean(v: String?): String = v.orEmpty().replace(Regex("\\s+"), " ").trim()

    private fun pad(v: Int): String = if (v < 10) "0$v" else v.toString()

    private fun normalize(v: String?): String {
        val digits = "۰۱۲۳۴۵۶۷۸۹"
        return buildString {
            v.orEmpty().forEach { c ->
                val i = digits.indexOf(c)
                append(if (i >= 0) ('0' + i) else if (c == '-') '/' else c)
            }
        }
    }

    private fun yesterday(today: String): String {
        val p = today.split("/").mapNotNull { it.toIntOrNull() }
        if (p.size != 3) return ""
        var (y, m, d) = p
        if (d > 1) d -= 1 else {
            m -= 1
            if (m < 1) { m = 12; y -= 1 }
            d = monthLength(y, m)
        }
        return "$y/" + pad(m) + "/" + pad(d)
    }

    private fun monthLength(y: Int, m: Int): Int = when {
        m <= 6 -> 31
        m <= 11 -> 30
        else -> if (JalaliCalendar.isLeapYear(y)) 30 else 29
    }

    /** روز هفته با شنبه = ۰ (همان `jalaliToGregorian` اسکریپت 105 و `Intl` با `weekday: long`). */
    private fun weekdayIndex(jy0: Int, jm: Int, jd: Int): Int {
        val jy = jy0 + 1595
        val days = -355668L + 365L * jy + Math.floorDiv(jy, 33) * 8L + Math.floorDiv(Math.floorMod(jy, 33) + 3, 4) + jd +
            (if (jm < 7) (jm - 1) * 31 else (jm - 1) * 30 + 6)
        // شمارهٔ روز این الگوریتم به پیمانهٔ ۷ همان اندیس روز هفته از شنبه است (۱۴۰۵/۰۹/۱۹ = پنجشنبه).
        return Math.floorMod(days, 7L).toInt()
    }
}
