package com.maymoney.app.ui.feature.fiscal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalWriteResult
import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.domain.model.FiscalYearPageSource
import com.maymoney.app.domain.model.FiscalYearPageView
import com.maymoney.app.domain.model.ReportRangePickerState
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.fiscal.EditFiscalYearsUseCase
import com.maymoney.app.domain.usecase.fiscal.FiscalPeriodWriteRules
import com.maymoney.app.domain.usecase.fiscal.FiscalYearPageRules
import com.maymoney.app.domain.usecase.reports.ReportRangePickerRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.reports.ReportsViewModel
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * صفحهٔ فقط-خواندنی «سال مالی و دوره‌ها» (بند ۶-۲، `Lq`). داده را با [getFiscalYearPage] (همان `GetFiscalYearPageUseCase.invoke`
 * با امروز تهران [today]) یک‌بار از پایگاه دادهٔ Native می‌خواند و نما، جزئیات، تراز آزمایشی، تراز اختتامیه و آرشیو را با
 * [FiscalYearPageRules] در حافظه می‌سازد. هیچ چیز نمی‌نویسد (نه دورهٔ پیش‌فرض، نه سندی) و `hesabno:currency` را نمی‌خواند؛
 * مبالغ همیشه «ریال». جست‌وجوها و زبانه فقط در حافظه‌اند.
 *
 * فاز C (C-9 بخش ۱): پنجرهٔ «تعریف دوره مالی جدید» با انتخابگر بازهٔ `ul` و «ثبت دوره مالی» از راه [edit] (فقط `fiscal_years` و
 * `hesabno:active_fiscal_year_id` پایگاه پیش‌نمایش)، و پنجره‌های تأیید «بستن اتوماتیک» و «بازگشایی» (دکمهٔ نهایی‌شان تا تصمیم مالک —
 * بخش ۲ — چیزی نمی‌نویسد). بی [edit] (آزمون‌های بند ۶) «ثبت» هیچ نمی‌نویسد. حالت فرم مثل `useState` های `Lq`: یادداشت (`ge`) و
 * «ارسال‌شده» (`_fs`) تا ثبت موفق می‌مانند؛ عنوان و بازه با هر «+» دوباره پیش‌پر می‌شوند.
 */
class FiscalYearsViewModel(
    private val getFiscalYearPage: suspend (today: String) -> FiscalYearPageSource,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
    private val edit: EditFiscalYearsUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(FiscalYearsUiState())
    val state: StateFlow<FiscalYearsUiState> = _state.asStateFlow()

    private var source: FiscalYearPageSource? = null
    private val writeMutex = Mutex()

    /** `ge`/`_fs` در `Lq`: میان باز و بسته شدن فرم می‌مانند و فقط ثبت موفق آن‌ها را پاک می‌کند. */
    private var notesDraft = ""
    private var submitted = false
    private var picker: ReportRangePickerState? = null

    init {
        refresh()
    }

    /** باز شدن از «بیشتر»: فهرست بدون پنجره (زبانهٔ تراز می‌ماند)، سپس خواندن دوباره. */
    fun open() {
        // `Lq` هر بار از نو سوار می‌شود: پنجره‌ها، یادداشت و «ارسال‌شده» فرم دوره تازه از نو.
        notesDraft = ""
        submitted = false
        picker = null
        _state.value = _state.value.copy(
            selected = null, overlay = FiscalOverlay.NONE, trialQuery = "", archiveQuery = "",
            newPeriod = null, picker = null, autoClose = null, reopen = null,
        )
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            source = getFiscalYearPage(today())
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    /** لمس کارت [index]: پنجرهٔ جزئیات همان دوره. */
    fun selectPeriod(index: Int) = render(_state.value.copy(selected = index, overlay = FiscalOverlay.NONE))

    /** بستن پنجرهٔ جزئیات (و هر لایهٔ روی آن). */
    fun closeDetail() = render(_state.value.copy(selected = null, overlay = FiscalOverlay.NONE))

    /** «چک و بازبینی حساب‌ها (تراز آزمایشی)»: جست‌وجو از نو، زبانه همان قبلی. */
    fun openTrial() = render(_state.value.copy(overlay = FiscalOverlay.TRIAL, trialQuery = ""))

    fun selectTrialTab(tab: FiscalTrialTab) = render(_state.value.copy(trialTab = tab))

    fun setTrialQuery(query: String) = render(_state.value.copy(trialQuery = query))

    /** «مشاهده تراز و سند اختتامیه»؛ مثل WebView (`J && m.summary`) فقط برای دورهٔ دارای `summary` چیزی باز می‌شود. */
    fun openClosing() {
        if (_state.value.closing == null) return
        render(_state.value.copy(overlay = FiscalOverlay.CLOSING))
    }

    /** «مشاهده اسناد و تراکنش‌های این سال». */
    fun openArchive() = render(_state.value.copy(overlay = FiscalOverlay.ARCHIVE, archiveQuery = ""))

    fun setArchiveQuery(query: String) = render(_state.value.copy(archiveQuery = query))

    /** بستن لایهٔ تراز/اختتامیه/آرشیو؛ پنجرهٔ جزئیات زیر آن می‌ماند. */
    fun closeOverlay() = render(_state.value.copy(overlay = FiscalOverlay.NONE))

    // ---- فاز C (C-9 بخش ۱): «تعریف دوره مالی جدید» ---------------------------------------------------------------

    /** «+»: عنوان و بازه از پیش‌فرض‌های نما (سال فعال + ۱)، یادداشت و «ارسال‌شده» همان قبلی. */
    fun openNewPeriod() {
        val view = _state.value.view ?: return
        picker = null
        render(
            _state.value.copy(
                newPeriod = FiscalNewPeriodUi(
                    title = view.newPeriodTitle,
                    startDate = view.newPeriodStartDate,
                    endDate = view.newPeriodEndDate,
                    notes = notesDraft,
                    invalid = submitted && FiscalPeriodWriteRules.isBlankTitle(view.newPeriodTitle),
                ),
            ),
        )
    }

    fun setNewPeriodTitle(title: String) = updateForm { it.copy(title = title, invalid = submitted && FiscalPeriodWriteRules.isBlankTitle(title)) }

    fun setNewPeriodNotes(notes: String) {
        notesDraft = notes
        updateForm { it.copy(notes = notes) }
    }

    /** «انصراف»، ✕ یا Back: بی نوشتن؛ عنوان/بازه دور ریخته می‌شوند، یادداشت می‌ماند. */
    fun closeNewPeriod() {
        picker = null
        render(_state.value.copy(newPeriod = null, picker = null))
    }

    /** «ثبت دوره مالی» (`L`): عنوان خالی ⇒ حلقهٔ صورتی و پیام؛ وگرنه نوشتن، خواندن دوباره و پیام موفقیت. */
    fun submitNewPeriod() {
        val form = _state.value.newPeriod ?: return
        submitted = true
        if (FiscalPeriodWriteRules.isBlankTitle(form.title)) {
            render(_state.value.copy(newPeriod = form.copy(invalid = true), toast = toast(FiscalPeriodWriteRules.EMPTY_TITLE)))
            return
        }
        submitted = false
        val use = edit ?: return
        viewModelScope.launch {
            writeMutex.withLock {
                val day = today()
                when (val result = use.addPeriod(form.title, form.startDate, form.endDate, form.notes, day)) {
                    is FiscalWriteResult.Saved -> {
                        notesDraft = ""
                        source = getFiscalYearPage(day)
                        render(_state.value.copy(newPeriod = null, picker = null, toast = toast(result.toast)))
                    }
                    is FiscalWriteResult.Refused -> render(_state.value.copy(toast = toast(result.toast)))
                }
            }
        }
    }

    /** پیام کوتاه نمایش داده شد. */
    fun consumeToast() {
        _state.value = _state.value.copy(toast = null)
    }

    private fun toast(label: String) = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(label))

    private fun updateForm(change: (FiscalNewPeriodUi) -> FiscalNewPeriodUi) {
        val form = _state.value.newPeriod ?: return
        render(_state.value.copy(newPeriod = change(form)))
    }

    // ---- انتخابگر بازهٔ `ul` (هر بار تازه، `key={fiscalPicker}`) ---------------------------------------------------

    fun openRange() {
        val form = _state.value.newPeriod ?: return
        picker = ReportRangePickerRules.open(form.startDate, form.endDate, today())
        renderPicker()
    }

    private fun updatePicker(change: (ReportRangePickerState) -> ReportRangePickerState) {
        val p = picker ?: return
        picker = change(p)
        renderPicker()
    }

    fun rangeStep(step: ReportRangeStep) = updatePicker { ReportRangePickerRules.selectStep(it, step) }

    fun rangePrevious() = updatePicker(ReportRangePickerRules::previousMonth)

    fun rangeNext() = updatePicker(ReportRangePickerRules::nextMonth)

    fun rangeToday() = updatePicker { ReportRangePickerRules.chipToday(it, today()) }

    fun rangeMonthStart() = updatePicker { ReportRangePickerRules.chipMonthStart(it, today()) }

    fun rangeYearStart() = updatePicker { ReportRangePickerRules.chipYearStart(it, today()) }

    fun rangeDay(day: Int) {
        val p = picker ?: return
        val (next, range) = ReportRangePickerRules.tapDay(p, day)
        if (range != null) applyRange(range.start, range.end) else updatePicker { next }
    }

    fun rangeConfirm() {
        val p = picker ?: return
        val range = ReportRangePickerRules.confirm(p)
        applyRange(range.start, range.end)
    }

    fun rangeCancel() {
        picker = null
        renderPicker()
    }

    /** `onConfirm(fe, qe)` ⇒ `Ee(fe), Ce(qe)`، بستن انتخابگر. */
    fun applyRange(start: String, end: String) {
        picker = null
        val form = _state.value.newPeriod
        render(_state.value.copy(newPeriod = form?.copy(startDate = start, endDate = end), picker = null))
    }

    private fun renderPicker() {
        val p = picker
        val day = today()
        val local = JalaliCalendar.parse(day)
        _state.value = _state.value.copy(picker = if (p != null && local != null) ReportsViewModel.pickerState(p, day, local) else null)
    }

    // ---- پنجره‌های تأیید «بستن اتوماتیک» و «بازگشایی» ---------------------------------------------------------------

    /** نوار پایین یا «بستن اتوماتیک سال مالی» جزئیات (`_(!0)`): همیشه سال فعال `f`، تیک خالی. */
    fun openAutoClose() {
        val view = _state.value.view ?: return
        render(_state.value.copy(autoClose = autoClose(view, confirmed = false)))
    }

    fun setAutoConfirmed(confirmed: Boolean) {
        val ui = _state.value.autoClose ?: return
        render(_state.value.copy(autoClose = ui.copy(confirmed = confirmed)))
    }

    /** ✕ یا «انصراف» (`_(!1), T(!1)`). */
    fun closeAutoClose() = render(_state.value.copy(autoClose = null))

    /** «بازگشایی مجدد سال مالی» دورهٔ بستهٔ انتخاب‌شده (`oe(m)`). */
    fun openReopen() {
        val selected = _state.value.selected ?: return
        val period = _state.value.view?.cards?.getOrNull(selected)?.period ?: return
        render(_state.value.copy(reopen = FiscalReopenUi(period.year.title.orEmpty())))
    }

    fun closeReopen() = render(_state.value.copy(reopen = null))

    private fun autoClose(view: FiscalYearPageView, confirmed: Boolean): FiscalAutoCloseUi {
        val preview = view.preview
        val net = preview.netProfitLoss
        val sep = view.separator
        return FiscalAutoCloseUi(
            yearTitle = view.active.year.title.orEmpty(),
            netText = rial((if (net >= 0) "+" else "") + FiscalYearPageRules.amount(net, sep)),
            netPositive = net >= 0,
            temporaryText = FiscalYearPageRules.te(preview.temporaryAccounts.size.toString()) + " حساب",
            permanentText = FiscalYearPageRules.te(preview.permanentAccounts.size.toString()) + " حساب",
            newYearTitle = preview.newFiscalYearTitle,
            confirmed = confirmed,
        )
    }

    private fun rial(text: String): String = text + " " + Numbers.CURRENCY_LABEL

    private fun render(base: FiscalYearsUiState) {
        val src = source
        if (src == null) {
            _state.value = base
            return
        }
        val view = FiscalYearPageRules.view(src)
        val sep = view.separator
        val cards = view.cards.map { card ->
            FiscalCardUi(card, rial(FiscalYearPageRules.amount(card.footerAmount, sep)))
        }
        val selectedIndex = base.selected?.takeIf { it in view.cards.indices }
        val period = selectedIndex?.let { view.cards[it].period }
        _state.value = base.copy(
            view = view,
            cards = cards,
            selected = selectedIndex,
            overlay = if (period == null) FiscalOverlay.NONE else base.overlay,
            detail = period?.let { detail(it, view) },
            trialRows = trialRows(view, base.trialTab, base.trialQuery, src),
            trialEmptyText = FiscalYearPageRules.EMPTY_TRIAL_TEXT,
            archiveEmptyText = FiscalYearPageRules.EMPTY_ARCHIVE_TEXT,
            closing = period?.let { closing(it, sep) },
            archiveTitle = period?.let { "تراکنش‌های دوره مالی " + (it.year.title ?: "") }.orEmpty(),
            archiveRows = period?.let { archiveRows(it, base.archiveQuery, sep) }.orEmpty(),
        )
    }

    private fun detail(period: FiscalPeriodRecord, view: FiscalYearPageView): FiscalDetailUi {
        val sep = view.separator
        val d = FiscalYearPageRules.detail(period, view.preview, view.documentCount)
        val netText = when {
            !d.open -> FiscalYearPageRules.prefixed('+', d.net, sep)
            d.net >= 0 -> "+" + FiscalYearPageRules.amount(d.net, sep)
            else -> FiscalYearPageRules.amount(d.net, sep)
        }
        return FiscalDetailUi(
            detail = d,
            incomeLabel = if (d.open) "مجموع درآمدها" else "درآمد قطعی سال",
            expenseLabel = if (d.open) "مجموع هزینه‌ها" else "هزینه قطعی سال",
            incomeText = rial(FiscalYearPageRules.prefixed('+', d.income, sep)),
            expenseText = rial(FiscalYearPageRules.prefixed('-', d.expense, sep)),
            netText = rial(netText),
            netPositive = !d.open || d.net >= 0,
            documentText = d.documentCount?.let { FiscalYearPageRules.te(it.toString()) + " سند مالی" },
            archiveYearText = "آرشیو تراکنش‌های ثبت‌شده در دوره مالی " + (period.year.title ?: ""),
        )
    }

    private fun trialRows(view: FiscalYearPageView, tab: FiscalTrialTab, query: String, src: FiscalYearPageSource): List<FiscalTrialRowUi> {
        val sep = view.separator
        return FiscalYearPageRules.trialRows(view.preview, tab, query).map { line ->
            val name = line.name.orEmpty()
            FiscalTrialRowUi(
                name = name,
                groupText = FiscalYearPageRules.groupLabel(line, tab),
                income = line.group == "income",
                amountText = rial(
                    if (tab == FiscalTrialTab.TEMPORARY) FiscalYearPageRules.amount(line.endingBalance, sep)
                    else FiscalYearPageRules.amount(abs(line.endingBalance), sep),
                ),
                subText = if (tab == FiscalTrialTab.TEMPORARY) "مانده پس از بستن: ۰" else FiscalYearPageRules.transferText(line),
                logo = ChequePageRules.bankLogoKey(name)?.let { src.bankLogos[it] },
                invalidAmount = line.invalidAmount,
            )
        }
    }

    private fun closing(period: FiscalPeriodRecord, sep: String): FiscalClosingUi? {
        val summary = period.summary ?: return null
        return FiscalClosingUi(
            title = "تراز اختتامیه و اسناد انتقال دوره " + (period.year.title ?: ""),
            closingDocText = FiscalYearPageRules.closingDocText(period),
            destination = summary.profitDestinationAccount.orEmpty(),
            openingDocText = FiscalYearPageRules.openingDocText(period),
            accounts = FiscalYearPageRules.closingAccounts(period).map { a ->
                a.accountName.orEmpty() to rial(FiscalYearPageRules.amount(a.endingBalance ?: 0L, sep))
            },
        )
    }

    private fun archiveRows(period: FiscalPeriodRecord, query: String, sep: String): List<FiscalArchiveRowUi> =
        FiscalYearPageRules.archive(period, query).map { d ->
            val income = d.type == "income"
            FiscalArchiveRowUi(
                title = d.title.orEmpty(),
                metaParts = listOf("سند #" + FiscalYearPageRules.documentNumberText(d), d.account.orEmpty(), FiscalYearPageRules.te(d.date.orEmpty())),
                income = income,
                amountText = rial(FiscalYearPageRules.prefixed(if (income) '+' else '-', d.amount ?: 0L, sep)),
                invalidAmount = d.invalidAmount,
            )
        }
}
