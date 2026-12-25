package com.maymoney.app.ui.feature.loans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.InstallmentStatusFilter
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageSource
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.model.LoanScheduleSelection
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.loans.EditLoansUseCase
import com.maymoney.app.domain.usecase.loans.GetLoanPageUseCase
import com.maymoney.app.domain.usecase.loans.LoanPageRules
import com.maymoney.app.domain.usecase.loans.LoanWriteRules
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.AddTransactionFormatter
import com.maymoney.app.ui.feature.addtransaction.PickerItemUi
import com.maymoney.app.ui.feature.addtransaction.PickerParentUi
import com.maymoney.app.ui.feature.addtransaction.PickerTabUi
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * صفحهٔ «وام‌ها و تسهیلات» / «خرید و اقساط» (۵j، `Sq`). داده را از پایگاه دادهٔ Native می‌خواند و زبانه، وضعیت و زمان‌بندی
 * اقساط را با [LoanPageRules] می‌سازد. فاز C (C-5): با [editLoans] دکمه‌های «پرداخت» (پنجرهٔ «پرداخت و تسویه قسط»)، لغو پرداخت،
 * «ثبت دریافت وجه قرعه» و حذف (با قفل 194) فقط در پایگاه پیش‌نمایش Native می‌نویسند؛ دکمهٔ ویرایش فقط قفل 194 را بررسی می‌کند و
 * «ثبت وام/قسط جدید» و فرم ویرایش هنوز وصل نیستند (برش بعد). [today] امروز تهران (`yyyy/MM/dd`).
 */
class LoansViewModel(
    private val getLoanPage: GetLoanPageUseCase,
    private val storedValues: StoredValueRepository,
    private val editLoans: EditLoansUseCase? = null,
    /** سرفصل‌های انتخابگر درختی (`Mr`) و پیش‌فرض حساب (`Oe[0]`). */
    private val pickerAccounts: (suspend () -> List<PickerAccount>)? = null,
    private val today: () -> String,
) : ViewModel() {
    private val _state = MutableStateFlow(LoansUiState())
    val state: StateFlow<LoansUiState> = _state.asStateFlow()

    private var source: LoanPageSource? = null
    private var numFormat: String? = null

    init {
        refresh()
    }

    /** باز شدن صفحه از «بیشتر»: زبانهٔ وام‌ها، «در حال پرداخت» و فهرست (مثل 195)، سپس خواندن دوباره. */
    fun open() {
        _state.value = _state.value.copy(tab = LoanPageTab.LOANS, filter = LoanListFilter.ACTIVE, schedule = null)
        refresh()
    }

    /** خواندن دوباره از پایگاه داده؛ انتخاب‌ها حفظ می‌شوند. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
            source = getLoanPage(today())
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    /** زبانهٔ بالا؛ مثل 195 هر زبانه با «در حال پرداخت» و فهرست باز می‌شود. */
    fun selectTab(tab: LoanPageTab) = render(_state.value.copy(tab = tab, filter = LoanListFilter.ACTIVE, schedule = null))

    fun selectFilter(filter: LoanListFilter) = render(_state.value.copy(filter = filter))

    /** «مشاهده و تسویه اقساط این …»: زمان‌بندی با فیلتر همان مورد. */
    fun openSchedule(loanId: LegacyId?) =
        render(_state.value.copy(schedule = LoanScheduleSelection(loanId, _state.value.schedule?.status ?: InstallmentStatusFilter.ALL)))

    /** «بازگشت به فهرست …». */
    fun closeSchedule() = render(_state.value.copy(schedule = null))

    fun selectScheduleStatus(status: InstallmentStatusFilter) {
        val current = _state.value.schedule ?: return
        render(_state.value.copy(schedule = current.copy(status = status)))
    }

    fun selectScheduleLoan(loanId: LegacyId?) {
        val current = _state.value.schedule ?: return
        render(_state.value.copy(schedule = current.copy(loanId = loanId)))
    }

    // ── فاز C (C-5): کنش‌های نوشتن ─────────────────────────────────────────────────────────────────────────────────

    private var accountsLoaded = false
    private var pickerItems: List<PickerAccount> = emptyList()
    private var pickerKeys: Map<PickerAccount, Int> = emptyMap()
    /** `ne` و `Q` صفحه: حساب پرداخت قسط و حساب واریز قرعه (بین پنجره‌ها می‌مانند). */
    private var payAccount = ""
    private var lotteryAccount = ""
    private var lotteryDate: JalaliDate? = null
    private var pickerForPay = true
    private var pickerQuery = ""
    private var pickerGroup = "bank"
    private var pickerExpanded: List<LegacyId> = emptyList()
    private var toastSeq = 0L

    private fun todayDate(): JalaliDate = JalaliCalendar.parse(today()) ?: JalaliDate(1405, 1, 1)

    private suspend fun ensureAccounts() {
        if (accountsLoaded) return
        accountsLoaded = true
        pickerItems = pickerAccounts?.invoke().orEmpty()
        pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
        val first = LoanWriteRules.defaultAccount(pickerItems.map { it.account })
        if (payAccount.isEmpty()) payAccount = first
        if (lotteryAccount.isEmpty()) lotteryAccount = first
    }

    private fun accountUi(name: String, placeholder: String): LoanAccountUi {
        val account = pickerItems.firstOrNull { it.account.name == name }?.account
        return LoanAccountUi(name.takeIf { it.isNotEmpty() }, account?.picture?.takeIf { it.isNotEmpty() }, placeholder)
    }

    private fun toast(text: String) {
        toastSeq++
        _state.update { it.copy(toast = TransactionToastUi(toastSeq, text)) }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }

    fun closeAlert() = _state.update { it.copy(alert = null) }

    /** «پرداخت» ردیف قسط (`$t`): تاریخ امروز، حساب `ne`، پیش‌نویس خالی. */
    fun openPay(installmentPosition: Int) {
        val row = _state.value.rows.firstOrNull { it.row.position == installmentPosition } ?: return
        viewModelScope.launch {
            ensureAccounts()
            val today = todayDate()
            _state.update {
                it.copy(
                    pay = LoanPayUi(
                        installmentPosition, row.row.loanName, row.row.label, row.amountText, today,
                        AddTransactionFormatter.dateLabel(today, today), false, accountUi(payAccount, PAY_PLACEHOLDER), "",
                    ),
                )
            }
        }
    }

    private fun updatePayDate(date: JalaliDate) {
        val pay = _state.value.pay ?: return
        val today = todayDate()
        val clamped = if (date > today) today else date
        _state.update { it.copy(pay = pay.copy(date = clamped, dateLabel = AddTransactionFormatter.dateLabel(clamped, today), canNext = clamped < today)) }
    }

    /** روز قبل/بعد ردیف `B0` (سقف امروز). */
    fun payShift(days: Int) {
        val pay = _state.value.pay ?: return
        updatePayDate(com.maymoney.app.domain.JalaliDays.shift(pay.date, days))
    }

    fun payNotes(text: String) = _state.update { s -> s.pay?.let { s.copy(pay = it.copy(notes = text)) } ?: s }

    fun closePay() = _state.update { it.copy(pay = null) }

    /** «تایید و ثبت پرداخت قسط» (`Xt`). */
    fun confirmPay() {
        val pay = _state.value.pay ?: return
        val edit = editLoans ?: return
        viewModelScope.launch {
            val outcome = edit.pay(pay.installmentPosition, pay.date.toStorageString(), payAccount, pay.notes)
            handle(outcome) { it.copy(pay = null) }
        }
    }

    /** دکمهٔ لغو ردیف پرداخت‌شده ⇒ «لغو وضعیت پرداخت قسط». */
    fun openCancel(installmentPosition: Int) {
        val row = _state.value.rows.firstOrNull { it.row.position == installmentPosition } ?: return
        _state.update {
            it.copy(
                confirm = LoanConfirmUi(
                    LoanConfirmUi.Kind.CANCEL_PAYMENT, installmentPosition, "لغو وضعیت پرداخت قسط",
                    "آیا از بازگرداندن قسط شماره ${row.row.numberText} به وضعیت «در انتظار پرداخت» اطمینان دارید؟",
                ),
            )
        }
    }

    /** دکمهٔ حذف کارت: قفل 194 (B92: همین کارت) یا «حذف …». */
    fun openDelete(loanPosition: Int) {
        val edit = editLoans ?: return
        val card = _state.value.cards.firstOrNull { it.card.position == loanPosition } ?: return
        viewModelScope.launch {
            val snapshot = edit.snapshot()
            val loan = snapshot.loans.getOrNull(loanPosition) ?: return@launch
            if (LoanWriteRules.isLinked(loan, snapshot.installments, snapshot.documents)) {
                _state.update { it.copy(alert = LoanWriteRules.DELETE_LOCKED) }
                return@launch
            }
            _state.update {
                it.copy(
                    confirm = LoanConfirmUi(
                        LoanConfirmUi.Kind.DELETE, loanPosition, "حذف " + card.card.name,
                        "با حذف این مورد، تمامی اقساط و زمان‌بندی‌های ثبت شده مربوط به آن نیز حذف خواهند شد. آیا ادامه می‌دهید؟",
                    ),
                )
            }
        }
    }

    /** دکمهٔ ویرایش کارت: قفل 194؛ فرم ویرایش هنوز وصل نیست (برش بعد). */
    fun requestEdit(loanPosition: Int) {
        val edit = editLoans ?: return
        viewModelScope.launch { edit.editLock(loanPosition)?.let { msg -> _state.update { it.copy(alert = msg) } } }
    }

    fun closeConfirm() = _state.update { it.copy(confirm = null) }

    fun confirmYes() {
        val c = _state.value.confirm ?: return
        val edit = editLoans ?: return
        viewModelScope.launch {
            val outcome = when (c.kind) {
                LoanConfirmUi.Kind.CANCEL_PAYMENT -> edit.cancelPayment(c.position)
                LoanConfirmUi.Kind.DELETE -> edit.delete(c.position)
            }
            handle(outcome) { it.copy(confirm = null) }
        }
    }

    /** «ثبت دریافت وجه قرعه» (`ce(we), K(Rt())`). */
    fun openLottery(loanPosition: Int) {
        val card = _state.value.cards.firstOrNull { it.card.position == loanPosition } ?: return
        viewModelScope.launch {
            ensureAccounts()
            val today = todayDate()
            lotteryDate = today
            _state.update { it.copy(lottery = LoanLotteryUi(loanPosition, card.amountText, today.toStorageString(), accountUi(lotteryAccount, LOTTERY_PLACEHOLDER))) }
        }
    }

    fun closeLottery() = _state.update { it.copy(lottery = null) }

    /** «تایید دریافت و واریز به حساب» (`zt`). */
    fun confirmLottery() {
        val lottery = _state.value.lottery ?: return
        val edit = editLoans ?: return
        viewModelScope.launch {
            handle(edit.lotteryReceived(lottery.loanPosition, lottery.dateText, lotteryAccount)) { it.copy(lottery = null) }
        }
    }

    // ── تقویم ──
    fun openPayDatePicker() {
        val pay = _state.value.pay ?: return
        val today = todayDate()
        _state.update { it.copy(datePicker = LoanDatePickerUi(pay.date, today, today, forPay = true)) }
    }

    /** B91: تاریخ دریافت وجه با انتخابگر تقویمی (WebView کادر متن آزاد). */
    fun openLotteryDatePicker() {
        val today = todayDate()
        _state.update { it.copy(datePicker = LoanDatePickerUi(lotteryDate ?: today, today, null, forPay = false)) }
    }

    fun datePicked(date: JalaliDate) {
        val picker = _state.value.datePicker ?: return
        _state.update { it.copy(datePicker = null) }
        if (picker.forPay) {
            updatePayDate(date)
        } else {
            lotteryDate = date
            _state.update { s -> s.lottery?.let { s.copy(lottery = it.copy(dateText = date.toStorageString())) } ?: s }
        }
    }

    fun closeDatePicker() = _state.update { it.copy(datePicker = null) }

    // ── انتخابگر حساب (`Mr`: «payFrom» و «claim») ──
    fun openPayPicker() = openPicker(true)

    fun openLotteryPicker() = openPicker(false)

    private fun openPicker(forPay: Boolean) {
        viewModelScope.launch {
            ensureAccounts()
            pickerForPay = forPay
            pickerQuery = ""
            pickerExpanded = emptyList()
            val groups = AccountPickerRules.groups(PICKER_GROUPS)
            pickerGroup = AccountPickerRules.initialGroup(pickerItems, groups, null, "bank")
            refreshPicker()
        }
    }

    private fun refreshPicker() {
        val groups = AccountPickerRules.groups(PICKER_GROUPS)
        val group = if (groups.any { it.id == pickerGroup }) pickerGroup else AccountPickerRules.initialGroup(pickerItems, groups, null, "bank")
        val view = AccountPickerRules.view(pickerItems, groups, group, pickerQuery, pickerExpanded, null)
        val selected = if (pickerForPay) payAccount else lotteryAccount
        _state.update {
            it.copy(
                picker = pickerUi(view, group, selected),
                pickerSubtitle = if (pickerForPay) "حساب بانکی یا صندوق کسر مبلغ قسط را انتخاب کنید"
                else "حساب بانکی مورد نظر برای واریز وجه قرعه‌کشی را انتخاب کنید",
            )
        }
    }

    private fun pickerUi(view: AccountPickerView, group: String, selectedName: String): AccountPickerUiState {
        fun item(p: PickerAccount) = PickerItemUi(
            key = pickerKeys[p] ?: -1,
            name = p.account.name.orEmpty(),
            picture = p.account.picture.orEmpty(),
            description = p.description,
            selected = selectedName.isNotEmpty() && p.account.name == selectedName,
            pinned = p.account.pinned == true,
            bankBackground = p.bankLogo?.background,
            bankLogo = p.bankLogo?.image,
        )
        return AccountPickerUiState(
            title = if (pickerForPay) "انتخاب حساب پرداخت قسط" else "انتخاب حساب واریز قرعه‌کشی",
            tabs = view.groups.map { PickerTabUi(it.id, it.label, it.iconName, it.id == group) },
            query = pickerQuery,
            countText = Numbers.toPersianDigits(view.total.toString()) + " سرفصل/حساب",
            pinnedCountText = Numbers.toPersianDigits(view.pinned.size.toString()) + " / ۱۵",
            pinned = view.pinned.map(::item),
            hierarchical = view.hierarchical,
            parents = view.parents.map { PickerParentUi(item(it.item), it.childCount, it.expanded, it.children.map(::item), pickerQuery.isNotEmpty()) },
            flat = view.flat.map(::item),
            groupLabel = view.group.label,
        )
    }

    fun pickerTab(group: String) {
        pickerGroup = group
        pickerQuery = ""
        pickerExpanded = emptyList()
        refreshPicker()
    }

    fun pickerSearch(text: String) {
        pickerQuery = text
        refreshPicker()
    }

    fun pickerToggle(key: Int) {
        pickerExpanded = AccountPickerRules.toggle(pickerExpanded, pickerItems.getOrNull(key)?.account?.id)
        refreshPicker()
    }

    fun pickerChoose(key: Int) {
        val name = pickerItems.getOrNull(key)?.account?.name ?: return
        if (pickerForPay) payAccount = name else lotteryAccount = name
        _state.update { s ->
            s.copy(
                picker = null,
                pickerSubtitle = null,
                pay = s.pay?.copy(account = accountUi(payAccount, PAY_PLACEHOLDER)),
                lottery = s.lottery?.copy(account = accountUi(lotteryAccount, LOTTERY_PLACEHOLDER)),
            )
        }
    }

    fun closePicker() = _state.update { it.copy(picker = null, pickerSubtitle = null) }

    private suspend fun handle(outcome: LoanWriteOutcome, close: (LoansUiState) -> LoansUiState) {
        when (outcome) {
            is LoanWriteOutcome.Saved -> {
                _state.update { close(it).copy(writeCount = it.writeCount + 1) }
                outcome.plan.toast?.let(::toast)
                source = getLoanPage(today())
                render(_state.value)
            }
            is LoanWriteOutcome.Refused -> _state.update { it.copy(alert = outcome.message) }
            is LoanWriteOutcome.Locked -> _state.update { close(it).copy(alert = outcome.message) }
            LoanWriteOutcome.Unchanged -> Unit
        }
    }

    private companion object {
        const val PAY_PLACEHOLDER = "انتخاب حساب بانکی / صندوق..."
        const val LOTTERY_PLACEHOLDER = "انتخاب حساب واریز..."
        val PICKER_GROUPS = listOf("bank", "cash", "person", "gold", "crypto")
    }

    private fun money(value: Long): String = Numbers.formatMoney(value.toDouble(), numFormat)

    private fun render(base: LoansUiState) {
        val src = source
        if (src == null) {
            _state.value = base
            return
        }
        val view = LoanPageRules.view(src, base.tab, base.filter, base.schedule)
        val s = view.summary
        val purchase = base.tab == LoanPageTab.PURCHASES
        _state.value = base.copy(
            view = view,
            currencyLabel = Numbers.CURRENCY_LABEL,
            summaryTexts = listOf(
                money(s.totalValue),
                money(if (purchase) s.downPayments else s.totalRepay),
                money(s.paidAmount),
                money(s.remaining),
            ),
            cards = view.cards.map { card ->
                LoanCardUi(
                    card = card,
                    amountText = money(card.amount),
                    secondText = money(card.secondAmount),
                    paidText = money(card.paidSum) + card.paidCountText,
                    remainingText = money(card.remaining),
                    feeText = card.upfrontFee?.let(::money),
                    fallbackAmountText = card.detailFallbackAmount?.let(::money),
                )
            },
            rows = view.schedule?.rows.orEmpty().map { InstallmentRowUi(it, money(it.amount)) },
        )
    }
}
