package com.maymoney.app.ui.feature.fiscal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.domain.model.FiscalYearPageSource
import com.maymoney.app.domain.model.FiscalYearPageView
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.fiscal.FiscalYearPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «سال مالی و دوره‌ها» (بند ۶-۲، `Lq`). داده را با [getFiscalYearPage] (همان `GetFiscalYearPageUseCase.invoke`
 * با امروز تهران [today]) یک‌بار از پایگاه دادهٔ Native می‌خواند و نما، جزئیات، تراز آزمایشی، تراز اختتامیه و آرشیو را با
 * [FiscalYearPageRules] در حافظه می‌سازد. هیچ چیز نمی‌نویسد (نه دورهٔ پیش‌فرض، نه سندی) و `hesabno:currency` را نمی‌خواند؛
 * مبالغ همیشه «ریال». جست‌وجوها و زبانه فقط در حافظه‌اند.
 */
class FiscalYearsViewModel(
    private val getFiscalYearPage: suspend (today: String) -> FiscalYearPageSource,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
) : ViewModel() {
    private val _state = MutableStateFlow(FiscalYearsUiState())
    val state: StateFlow<FiscalYearsUiState> = _state.asStateFlow()

    private var source: FiscalYearPageSource? = null

    init {
        refresh()
    }

    /** باز شدن از «بیشتر»: فهرست بدون پنجره (زبانهٔ تراز می‌ماند)، سپس خواندن دوباره. */
    fun open() {
        _state.value = _state.value.copy(selected = null, overlay = FiscalOverlay.NONE, trialQuery = "", archiveQuery = "")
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
