package com.maymoney.app.domain.usecase.fiscal

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.FiscalAccountLine
import com.maymoney.app.domain.model.FiscalArchivedDocument
import com.maymoney.app.domain.model.FiscalCardTone
import com.maymoney.app.domain.model.FiscalPeriodCard
import com.maymoney.app.domain.model.FiscalPeriodDetail
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalSummaryAccount
import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.FiscalYearPageSource
import com.maymoney.app.domain.model.FiscalYearPageView
import com.maymoney.app.domain.model.FiscalYearPreview
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.loans.LoanPageRules
import kotlin.math.abs

/**
 * قواعد صفحهٔ «سال مالی و دوره‌ها» (بند ۶): کامپوننت `Lq` در `067-inline.js` با `vS`/`H4` (فهرست و پیش‌فرض)، `Iq` (سال
 * فعال)، `yS` (پیش‌نمایش بستن سال با `Nr` = `ledger.balanceOf`) و لایه‌های DOM 105 (برچسب تاریخ کارت‌ها)، 212 (پنهان کردن
 * متن راهنما)، 059 (حذف سال نمونه)، 099/182 (کد سرفصل هرگز نمایش داده نمی‌شود).
 *
 * همه فقط-خواندنی است: هیچ سندی صادر نمی‌شود و فهرست پیش‌فرض ذخیره نمی‌شود. اشکال‌های WebView فقط در Native اصلاح
 * شده‌اند و رفتار WebView با توابع `webView*` برای آزمون مرجع مستند است (ممیزی «بند ۶»):
 * - مبلغ منفی: `Ot` برای عدد منفی رشتهٔ خالی می‌دهد؛ Native مبلغ علامت‌دار نشان می‌دهد ([amount]، [prefixed]).
 * - دورهٔ پیش‌فرض فقط در حافظه است ([displayPeriods])؛ `vS` آن را در `hesabno:fiscal_years` می‌نوشت.
 * - جست‌وجوی تراز با حساب بی‌کد یا بی‌نام در WebView صفحه را از کار می‌اندازد ([webViewTrialSearchThrows])؛ Native بی‌خطا.
 * - مبلغ غیرعددی صفر شمرده و پرچم‌دار است (تصمیم ۴ صاحب پروژه)؛ WebView حساب را حذف یا «NaN» می‌کرد.
 * - عنوان بی‌رقم: «تعریف دوره مالی جدید» در WebView «سال مالی 1» پیشنهاد می‌کرد؛ Native همان پیش‌فرض ۱۴۰۶ ([newPeriodYear]).
 * - انتخاب موقت (پرسش باز صاحب پروژه): جزئیات دورهٔ غیرفعال‌شدهٔ بسته‌نشده از وضعیت کارت فهرست پیروی می‌کند ([detail]).
 */
object FiscalYearPageRules {
    const val OPEN_STATUS = "باز- فعال جاری"
    const val CLOSED_STATUS = "بسته - غیرفعال"
    const val DEFAULT_PROFIT_DESTINATION = "سود (زیان) انباشته"
    const val EMPTY_TRIAL_TEXT = "حسابی یافت نشد"
    const val EMPTY_ARCHIVE_TEXT = "تراکنشی ثبت نشده است"
    private const val YEAR_PREFIX = "سال مالی"
    private const val DEFAULT_NEXT_YEAR = 1406
    private const val FALLBACK_YEAR = 1405
    private val TITLE_PREFIX = Regex("^سال مالی[\\s\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]*")
    private val LEADING_INT = Regex("^\\s*([+-]?\\d+)")
    private val PERMANENT_GROUPS = setOf("bank", "cash", "asset", "person", "liability", "equity")

    /**
     * نما با دادهٔ خام؛ [source] را هیچ‌وقت تغییر نمی‌دهد. پیش‌نمایش بستن Native است ([preview]: B131/B133/B134)؛ [webViewClosing] = true
     * همان `yS` WebView را می‌دهد ([webViewPreview]) تا آزمون مرجع بند ۶ با کد واقعی برابر بماند.
     */
    fun view(source: FiscalYearPageSource, webViewClosing: Boolean = false): FiscalYearPageView {
        val periods = displayPeriods(source.periods, source.today)
        val active = active(periods, source.activeIdRaw)
        val preview = if (webViewClosing) webViewPreview(active, source) else preview(active, source)
        val sorted = sorted(periods)
        val next = newPeriodYear(active.year.title)
        return FiscalYearPageView(
            countText = te(sorted.size.toString()) + " دوره ثبت‌شده",
            cards = sorted.map { card(it, preview, source.today) },
            periods = sorted,
            active = active,
            preview = preview,
            documentCount = source.documentCount,
            separator = separator(source.numberFormat),
            newPeriodTitle = "$YEAR_PREFIX $next",
            newPeriodStartDate = "$next/01/01",
            newPeriodEndDate = "$next/12/" + pad2(lastDay(next)),
        )
    }

    // ---- فهرست و سال فعال --------------------------------------------------------------------------------------------

    /** `vS` پس از 059: سال نمونه دیده نمی‌شود؛ فهرست خالی ⇒ سال پیش‌فرض `H4` (فقط در حافظه، هرگز ذخیره نمی‌شود). */
    fun displayPeriods(stored: List<FiscalPeriodRecord>, today: String): List<FiscalPeriodRecord> {
        val kept = stored.filter { !it.isSample }
        return if (kept.isEmpty()) listOf(defaultPeriod(today)) else kept
    }

    /** `H4`: «سال مالی {سال جاری}» از ۱ فروردین تا آخرین روز اسفند، باز. */
    fun defaultPeriod(today: String): FiscalPeriodRecord {
        val y = yearOf(today, today)
        val year = FiscalYear(
            position = 0,
            id = LegacyId("fy-$y", false),
            title = "$YEAR_PREFIX $y",
            startDate = "$y/01/01",
            endDate = "$y/12/" + pad2(lastDay(y)),
            isClosed = false,
            status = "active",
            previousFiscalYearId = null,
            closedBy = null,
            closingDocNumber = null,
            summaryJson = null,
            archivedTransactionsJson = null,
            extraJson = null,
        )
        return FiscalPeriodRecord(year, isClosed = false, closedAt = null, openingDocNumber = null, summary = null, archivedDocuments = null, isSample = false)
    }

    /**
     * `Iq`: سال با شناسهٔ ذخیره‌شده (مقایسهٔ `===` با رشته، پس فقط شناسهٔ رشته‌ای) و باز؛ وگرنه اولین سال باز با
     * `status == "active"`؛ وگرنه اولین سال. همان قاعدهٔ `TransactionDateLimitRules.activeFiscalYear` با truthy بودن `isClosed`.
     */
    fun active(periods: List<FiscalPeriodRecord>, activeIdRaw: String?): FiscalPeriodRecord {
        if (!activeIdRaw.isNullOrEmpty()) {
            periods.firstOrNull { p -> p.year.id?.let { !it.isNumber && it.text == activeIdRaw } == true && !p.isClosed }?.let { return it }
        }
        return periods.firstOrNull { !it.isClosed && it.year.status == "active" } ?: periods.first()
    }

    /** ترتیب کارت‌ها (`Fe`): باز پیش از بسته (`isClosed`)، سپس تاریخ شروع نزولی؛ مرتب‌سازی پایدار. */
    fun sorted(periods: List<FiscalPeriodRecord>): List<FiscalPeriodRecord> = periods.sortedWith { a, b ->
        when {
            !a.isClosed && b.isClosed -> -1
            a.isClosed && !b.isClosed -> 1
            else -> (b.year.startDate ?: "").compareTo(a.year.startDate ?: "")
        }
    }

    /** وضعیت کارت: `!isClosed && status !== "closed"`. */
    fun isOpen(period: FiscalPeriodRecord): Boolean = !period.isClosed && period.year.status != "closed"

    /** `ze`: «سال مالی» و فاصله‌های بعدش حذف، با ارقام فارسی؛ اگر چیزی نماند همان عنوان. */
    fun titleText(title: String?): String {
        val text = title ?: ""
        val rest = TITLE_PREFIX.replaceFirst(text, "").trim()
        return te(rest.ifEmpty { text })
    }

    /** تاریخ کارت: «—» برای تاریخ خالی، وگرنه برچسب اسکریپت 105 روی `te(date)`. */
    fun dateText(raw: String?, today: String): String = if (raw.isNullOrEmpty()) "—" else LoanPageRules.dateLabel(raw, today)

    /** کارت یک دوره؛ پایین کارت باز همیشه سود/زیان پیش‌نمایش سال فعال است (مثل WebView). */
    fun card(period: FiscalPeriodRecord, preview: FiscalYearPreview, today: String): FiscalPeriodCard {
        val open = isOpen(period)
        val net = preview.netProfitLoss
        val tone = when {
            !open -> FiscalCardTone.CLOSED
            net >= 0 -> FiscalCardTone.PROFIT
            else -> FiscalCardTone.LOSS
        }
        return FiscalPeriodCard(
            period = period,
            titleText = titleText(period.year.title),
            showsYearBadge = (period.year.title ?: "").startsWith(YEAR_PREFIX),
            open = open,
            statusText = if (open) OPEN_STATUS else CLOSED_STATUS,
            startText = dateText(period.year.startDate, today),
            endText = dateText(period.year.endDate, today),
            footerLabel = when (tone) {
                FiscalCardTone.PROFIT -> "سود جاری:"
                FiscalCardTone.LOSS -> "زیان جاری:"
                FiscalCardTone.CLOSED -> "سود قطعی:"
            },
            footerAmount = if (open) abs(net) else period.summary?.netProfitLoss ?: 0L,
            footerTone = tone,
            invalidAmount = if (open) preview.invalidAmount else period.summary?.invalidAmount == true,
        )
    }

    // ---- پیش‌نمایش بستن سال (yS) ------------------------------------------------------------------------------------

    /**
     * پیش‌نمایش بستن Native (فاز C، C-9 بخش ۲؛ همان ارقامی که `FiscalCloseRules.plan` می‌بندد): ردیف‌ها و جمع‌ها از
     * [FiscalCloseRules.lines]/[FiscalCloseRules.totals] — موقت علامت‌دار (B131)، جمع از ماندهٔ خودِ هر سرفصل (B133)، سرفصل‌های غیرفعال هم
     * (B134). عنوان/تاریخ‌ها/مقصد مثل `yS` ([webViewPreview]).
     */
    fun preview(
        active: FiscalPeriodRecord,
        source: FiscalYearPageSource,
        profitDestinationAccount: String? = DEFAULT_PROFIT_DESTINATION,
        closingDate: String? = null,
    ): FiscalYearPreview {
        val web = webViewPreview(active, source, profitDestinationAccount, closingDate)
        val (income, expense) = FiscalCloseRules.totals(source.accounts, source.balances)
        val (temporary, permanent) = FiscalCloseRules.lines(source.accounts, source.balances, source.explicitRootPositions)
        return web.copy(
            totalIncome = income,
            totalExpense = expense,
            netProfitLoss = income - expense,
            temporaryAccounts = temporary,
            permanentAccounts = permanent,
            invalidAmount = (temporary + permanent).any { it.invalidAmount },
        )
    }

    /**
     * رفتار WebView (`yS(active, accounts, transactions, { profitDestinationAccount })`؛ سند برای آزمون مرجع بند ۶): فقط سرفصل‌های فعال؛ درآمد/هزینه با مانده‌ی مطلق
     * ناصفر حساب موقت‌اند؛ بانک/صندوق/دارایی/شخص/بدهی/سرمایه با مانده‌ی ناصفر یا (`parentId !== null` و گردش) حساب دائم.
     * ماهیت دائم: بدهی/سرمایه «بستانکار»، بقیه با مانده‌ی ≥ ۰ «بدهکار». مانده‌ها از [FiscalYearPageSource.balances] (`Nr`).
     */
    fun webViewPreview(
        active: FiscalPeriodRecord,
        source: FiscalYearPageSource,
        profitDestinationAccount: String? = DEFAULT_PROFIT_DESTINATION,
        closingDate: String? = null,
    ): FiscalYearPreview {
        val startYear = yearOf(active.year.startDate, source.today)
        val nextYear = startYear + 1
        val closing = closingDate?.takeIf { it.isNotEmpty() }
            ?: active.year.endDate?.takeIf { it.isNotEmpty() }
            ?: "$startYear/12/" + pad2(lastDay(startYear))
        val destination = profitDestinationAccount?.takeIf { it.isNotEmpty() }
            ?: source.accounts.firstOrNull { it.group == "equity" && (it.name ?: "").contains("انباشته") }?.name?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_PROFIT_DESTINATION
        var income = 0L
        var expense = 0L
        var invalid = false
        val temporary = ArrayList<FiscalAccountLine>()
        val permanent = ArrayList<FiscalAccountLine>()
        source.accounts.forEachIndexed { index, account ->
            if (account.active != true) return@forEachIndexed
            val balance = source.balances.getOrNull(index) ?: return@forEachIndexed
            val group = account.group
            if (group == "income" || group == "expense") {
                val amount = abs(balance.balance)
                if (amount > 0L) {
                    if (group == "income") income += amount else expense += amount
                    if (balance.invalidAmount) invalid = true
                    temporary.add(line(account, amount, debit = true, invalid = balance.invalidAmount))
                }
            } else if (group in PERMANENT_GROUPS) {
                val amount = balance.balance
                if (amount != 0L || (index !in source.explicitRootPositions && balance.entriesCount > 0L)) {
                    val debit = if (group == "liability" || group == "equity") false else amount >= 0L
                    if (balance.invalidAmount) invalid = true
                    permanent.add(line(account, amount, debit, balance.invalidAmount))
                }
            }
        }
        return FiscalYearPreview(
            totalIncome = income,
            totalExpense = expense,
            netProfitLoss = income - expense,
            temporaryAccounts = temporary,
            permanentAccounts = permanent,
            profitDestinationAccount = destination,
            closingDate = closing,
            newFiscalYearTitle = "$YEAR_PREFIX $nextYear",
            newFiscalYearStartDate = "$nextYear/01/01",
            newFiscalYearEndDate = "$nextYear/12/" + pad2(lastDay(nextYear)),
            invalidAmount = invalid,
        )
    }

    private fun line(account: Account, amount: Long, debit: Boolean, invalid: Boolean) = FiscalAccountLine(
        accountId = account.id,
        name = account.name,
        code = account.code,
        group = account.group,
        isSubsidiary = account.parentId != null,
        endingBalance = amount,
        debitNature = debit,
        invalidAmount = invalid,
    )

    // ---- جزئیات دوره -------------------------------------------------------------------------------------------------

    /**
     * پنجرهٔ جزئیات. [followListStatus] = true (Native، انتخاب موقت): نمای باز/بسته همان وضعیت کارت است؛ false (WebView):
     * `m.isClosed`، پس دورهٔ «غیرفعال» بسته‌نشده (status = closed) با پیش‌نمایش سال فعال و دکمه‌های بستن باز می‌شد.
     * دورهٔ بسته: مبالغ `summary` (`|| 0`)؛ سود قطعی علامت‌دار با همان برچسب (انتخاب موقت). دورهٔ باز: پیش‌نمایش سال فعال.
     */
    fun detail(period: FiscalPeriodRecord, preview: FiscalYearPreview, documentCount: Int, followListStatus: Boolean = true): FiscalPeriodDetail {
        val open = if (followListStatus) isOpen(period) else !period.isClosed
        val range = te(period.year.startDate) + " تا " + te(period.year.endDate)
        if (!open) {
            val summary = period.summary
            return FiscalPeriodDetail(
                title = period.year.title ?: "",
                rangeText = range,
                open = false,
                statusText = CLOSED_STATUS,
                income = summary?.totalIncome ?: 0L,
                expense = summary?.totalExpense ?: 0L,
                net = summary?.netProfitLoss ?: 0L,
                netLabel = "سود قطعی انتقال‌یافته",
                closedAtText = te(period.closedAt?.takeIf { it.isNotEmpty() } ?: "—"),
                documentCount = null,
                invalidAmount = summary?.invalidAmount == true,
            )
        }
        val net = preview.netProfitLoss
        return FiscalPeriodDetail(
            title = period.year.title ?: "",
            rangeText = range,
            open = true,
            statusText = OPEN_STATUS,
            income = preview.totalIncome,
            expense = preview.totalExpense,
            net = net,
            netLabel = if (net >= 0) "سود خالص دوره" else "زیان خالص دوره",
            closedAtText = null,
            documentCount = documentCount,
            invalidAmount = preview.invalidAmount,
        )
    }

    // ---- تراز آزمایشی -----------------------------------------------------------------------------------------------

    /** برچسب گروه ردیف تراز: موقت «درآمد»/«هزینه»؛ دائم «بانک»/«صندوق»/«شخص» یا «دارایی / بدهی». */
    fun groupLabel(line: FiscalAccountLine, tab: FiscalTrialTab): String = when (tab) {
        FiscalTrialTab.TEMPORARY -> if (line.group == "income") "درآمد" else "هزینه"
        FiscalTrialTab.PERMANENT -> when (line.group) {
            "bank" -> "بانک"
            "cash" -> "صندوق"
            "person" -> "شخص"
            else -> "دارایی / بدهی"
        }
    }

    /** متن انتقال حساب دائم: «انتقال به سال جدید (بدهکار|بستانکار)». */
    fun transferText(line: FiscalAccountLine): String = "انتقال به سال جدید (" + (if (line.debitNature) "بدهکار" else "بستانکار") + ")"

    /**
     * ردیف‌های زبانه با جست‌وجو (`se`/`Le`): موقت با نام، کد یا برچسب گروه؛ دائم با نام یا کد (کد پنهان هم جست‌وجو می‌شود،
     * مثل WebView). نام یا کد ناموجود در Native رشتهٔ خالی است (WebView خطا می‌داد، [webViewTrialSearchThrows]).
     */
    fun trialRows(preview: FiscalYearPreview, tab: FiscalTrialTab, query: String): List<FiscalAccountLine> {
        val lines = if (tab == FiscalTrialTab.TEMPORARY) preview.temporaryAccounts else preview.permanentAccounts
        return lines.filter { line ->
            (line.name ?: "").contains(query) || (line.code ?: "").contains(query) ||
                (tab == FiscalTrialTab.TEMPORARY && groupLabel(line, tab).contains(query))
        }
    }

    /** آیا فیلتر WebView (`fe.accountName.includes(j) || fe.accountCode.includes(j) || …`) روی این ردیف‌ها خطا می‌دهد؟ */
    fun webViewTrialSearchThrows(preview: FiscalYearPreview, tab: FiscalTrialTab, query: String): Boolean {
        val lines = if (tab == FiscalTrialTab.TEMPORARY) preview.temporaryAccounts else preview.permanentAccounts
        return lines.any { it.name == null || (!it.name.contains(query) && it.code == null) }
    }

    // ---- سال بسته: تراز اختتامیه و آرشیو اسناد -------------------------------------------------------------------------

    /** «سند اختتامیه: شماره …» (`closingDocNumber || 142`، همان پیش‌فرض WebView). */
    fun closingDocText(period: FiscalPeriodRecord): String = "شماره " + te(truthy(period.year.closingDocNumber) ?: "142")

    /** «سند افتتاحیه دوره بعد: شماره …» (`openingDocNumber || 1`). */
    fun openingDocText(period: FiscalPeriodRecord): String = "شماره " + te(truthy(period.openingDocNumber) ?: "1")

    /** ردیف‌های «حساب‌های دائم منتقل‌شده» (فقط با `summary`). */
    fun closingAccounts(period: FiscalPeriodRecord): List<FiscalSummaryAccount> = period.summary?.permanentAccounts.orEmpty()

    /** «سند #…»: `documentNumber || id`. */
    fun documentNumberText(document: FiscalArchivedDocument): String = te(documentKey(document))

    /** اسناد بایگانی‌شده با جست‌وجو (`Se`): عنوان، دسته، حساب یا `String(documentNumber || id)`. */
    fun archive(period: FiscalPeriodRecord, query: String): List<FiscalArchivedDocument> {
        val documents = period.archivedDocuments.orEmpty()
        if (query.isEmpty()) return documents
        return documents.filter { d ->
            (d.title?.contains(query) == true) || (d.category?.contains(query) == true) || (d.account?.contains(query) == true) ||
                documentKey(d).contains(query)
        }
    }

    private fun documentKey(d: FiscalArchivedDocument): String = truthy(d.documentNumber) ?: d.id?.text ?: "undefined"

    private fun truthy(id: LegacyId?): String? {
        if (id == null) return null
        if (id.text.isEmpty()) return null
        if (id.isNumber && id.text.toDoubleOrNull() == 0.0) return null
        return id.text
    }

    // ---- پیش‌فرض‌های پنجره‌ها -------------------------------------------------------------------------------------

    /** یادداشت پیش‌فرض گام ۱ «بستن دستی سال مالی». */
    fun manualClosingNote(active: FiscalPeriodRecord): String =
        "بستن دستی سال مالی ${active.year.title ?: ""} و صدور اسناد اختتامیه و افتتاحیه"

    /**
     * سال پیشنهادی «تعریف دوره مالی جدید»: ارقام عنوان سال فعال + ۱. WebView (`Number("") + 1 || 1406`) برای عنوان بی‌رقم
     * «سال مالی 1» می‌داد؛ Native در این حالت همان پیش‌فرض ۱۴۰۶ را می‌دهد ([webViewNewPeriodYear] سند است).
     */
    fun newPeriodYear(title: String?): Int {
        val digits = JalaliCalendar.normalizeDigits(title ?: "").filter { it in '0'..'9' }
        if (digits.isEmpty()) return DEFAULT_NEXT_YEAR
        val value = digits.toIntOrNull() ?: return DEFAULT_NEXT_YEAR
        return value + 1
    }

    /** رفتار WebView: `Number(digits) + 1 || 1406`. */
    fun webViewNewPeriodYear(title: String?): Int {
        val digits = JalaliCalendar.normalizeDigits(title ?: "").filter { it in '0'..'9' }
        if (digits.isEmpty()) return 1
        return (digits.toIntOrNull() ?: return DEFAULT_NEXT_YEAR) + 1
    }

    // ---- قالب مبلغ و ارقام --------------------------------------------------------------------------------------------

    /** `uk`: جداکنندهٔ هزارگان از `hesabno:numFormat || hesabno:number_format`. */
    fun separator(numberFormat: String?): String = when (numberFormat) {
        "slash" -> "/"
        "space" -> " "
        "standard" -> ","
        else -> "،"
    }

    /** `te`: ارقام لاتین به فارسی؛ null ⇒ "". */
    fun te(value: String?): String = LoanPageRules.te(value)

    /** `Ot(String(value))` WebView: عدد منفی (هر «-») ⇒ رشتهٔ خالی. */
    fun webViewAmount(value: Long, separator: String): String = if (value < 0) "" else te(group(value.toString(), separator))

    /** مبلغ Native: مثل `Ot` برای ≥ ۰ و علامت‌دار برای منفی («-۲،۵۰۰،۰۰۰»). */
    fun amount(value: Long, separator: String): String =
        if (value < 0) "-" + te(group(abs(value).toString(), separator)) else te(group(value.toString(), separator))

    /** WebView: پیشوند ثابت + `Ot` («+» + "" برای زیان). */
    fun webViewPrefixed(sign: Char, value: Long, separator: String): String = sign.toString() + webViewAmount(value, separator)

    /**
     * Native: پیشوند [sign] روی مقدار ذخیره‌شده اعمال می‌شود؛ مقدار منفی علامت را برمی‌گرداند («+» با −۲٬۵۰۰٬۰۰۰ ⇒
     * «-۲،۵۰۰،۰۰۰»)، صفر و مثبت مثل WebView («-۰»، «+۳۰،۰۰۰،۰۰۰»).
     */
    fun prefixed(sign: Char, value: Long, separator: String): String {
        if (value >= 0) return sign.toString() + te(group(value.toString(), separator))
        val flipped = if (sign == '-') '+' else '-'
        return flipped.toString() + te(group(abs(value).toString(), separator))
    }

    /** `I2`: سال (عدد صحیح ابتدای بخش اول) از تاریخ یا امروز؛ نامعتبر ⇒ ۱۴۰۵. */
    fun yearOf(raw: String?, today: String): Int {
        val text = JalaliCalendar.normalizeDigits(if (raw.isNullOrEmpty()) today else raw).replace("٬", "").replace(",", "")
        val first = text.replace('-', '/').split('/')[0]
        val match = LEADING_INT.find(first) ?: return FALLBACK_YEAR
        return match.groupValues[1].toIntOrNull() ?: FALLBACK_YEAR
    }

    private fun lastDay(year: Int): Int = JalaliCalendar.daysInMonth(year, 12)

    private fun pad2(value: Int): String = value.toString().padStart(2, '0')

    /** هم‌رفتار `replace(/\B(?=(\d{3})+(?!\d))/g, separator)`. */
    private fun group(digits: String, separator: String): String {
        if (digits.length <= 3) return digits
        val first = digits.length % 3
        val out = StringBuilder()
        var index = 0
        if (first > 0) {
            out.append(digits, 0, first)
            index = first
        }
        while (index < digits.length) {
            if (out.isNotEmpty()) out.append(separator)
            out.append(digits, index, index + 3)
            index += 3
        }
        return out.toString()
    }
}
