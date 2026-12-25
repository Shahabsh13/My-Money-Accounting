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
import com.maymoney.app.domain.model.LoanFormDraft
import com.maymoney.app.domain.model.LoanFormPreviewRow
import com.maymoney.app.domain.model.LoanFormResult
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.loans.EditLoansUseCase
import com.maymoney.app.domain.usecase.loans.GetLoanPageUseCase
import com.maymoney.app.domain.usecase.loans.LoanFormRules
import com.maymoney.app.domain.usecase.loans.LoanPageRules
import com.maymoney.app.domain.usecase.loans.LoanWriteRules
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.AddTransactionFormatter
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadRules
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadUiState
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
 * C-5b: «ثبت وام جدید» / «ثبت قسط جدید»، «ثبت اولین …» حالت خالی و دکمهٔ ویرایش وام بی سند پیوسته ⇒ فرم `_q`
 * ([LoanFormRules]) که هنگام ذخیره وام، اقساط و اسناد را می‌نویسد. [today] امروز تهران (`yyyy/MM/dd`).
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
    /** «pay»، «lottery» (پنجره‌های C-5) یا «form:down|lottery|destination|fee» (فرم C-5b). */
    private var pickerTarget = "pay"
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

    /** دکمهٔ ویرایش کارت: قفل 194 (پنجرهٔ 004)، وگرنه فرم ویرایش (`it(we)`، C-5b). */
    fun requestEdit(loanPosition: Int) {
        val edit = editLoans ?: return
        viewModelScope.launch {
            val lock = edit.editLock(loanPosition)
            if (lock != null) {
                _state.update { it.copy(alert = lock) }
                return@launch
            }
            ensureAccounts()
            formDraft = edit.openEditForm(loanPosition, formFirstAccount(), today()) ?: return@launch
            periodOpen = false
            renderForm()
        }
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
        if (picker.formTarget != null) {
            setFormDate(picker.formTarget, date)
        } else if (picker.forPay) {
            updatePayDate(date)
        } else {
            lotteryDate = date
            _state.update { s -> s.lottery?.let { s.copy(lottery = it.copy(dateText = date.toStorageString())) } ?: s }
        }
    }

    fun closeDatePicker() = _state.update { it.copy(datePicker = null) }

    // ── انتخابگر حساب (`Mr`: «payFrom» و «claim») ──
    fun openPayPicker() = openPicker("pay")

    fun openLotteryPicker() = openPicker("lottery")

    private fun openPicker(target: String) {
        viewModelScope.launch {
            ensureAccounts()
            pickerTarget = target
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
        val selected = when (pickerTarget) {
            "pay" -> payAccount
            "lottery" -> lotteryAccount
            else -> formAccount(pickerTarget)
        }
        _state.update {
            it.copy(
                picker = pickerUi(view, group, selected),
                pickerSubtitle = when (pickerTarget) {
                    "pay" -> "حساب بانکی یا صندوق کسر مبلغ قسط را انتخاب کنید"
                    "lottery" -> "حساب بانکی مورد نظر برای واریز وجه قرعه‌کشی را انتخاب کنید"
                    else -> FORM_PICKERS[pickerTarget]?.second
                },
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
            title = when (pickerTarget) {
                "pay" -> "انتخاب حساب پرداخت قسط"
                "lottery" -> "انتخاب حساب واریز قرعه‌کشی"
                else -> FORM_PICKERS[pickerTarget]?.first.orEmpty()
            },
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
        when (pickerTarget) {
            "pay" -> payAccount = name
            "lottery" -> lotteryAccount = name
            else -> {
                setFormAccount(pickerTarget, name)
                _state.update { it.copy(picker = null, pickerSubtitle = null) }
                return
            }
        }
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
                if (close(_state.value).form == null) formDraft = null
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

        /** عنوان و زیرعنوان چهار انتخابگر حساب فرم (`Mr` در `_q`). */
        val FORM_PICKERS = mapOf(
            "form:down" to ("انتخاب حساب کسر پیش‌پرداخت" to "حساب بانکی یا صندوق کسر پیش‌پرداخت را مشخص کنید"),
            "form:lottery" to ("انتخاب حساب واریز وجه قرعه‌کشی" to "حسابی که مبلغ قرعه‌کشی به آن واریز شده را انتخاب کنید"),
            "form:destination" to ("انتخاب حساب واریز وام" to "بانک یا حسابی که مبلغ وام به آن واریز شده است"),
            "form:fee" to ("انتخاب حساب کسر کارمزد اولیه" to "حساب بانکی یا صندوق پرداخت‌کننده کارمزد وام"),
        )
        const val KEY_ALERT_DAYS = "hesabno:checkAlertDays"

        /** `kq`. */
        val PERIOD_LABELS = linkedMapOf(
            0 to "۱ ماه (ماهیانه)", 1 to "۲ ماه (دو ماه یکبار)", 2 to "۳ ماه (فصلی)", 3 to "۶ ماه", 4 to "۱ سال",
        )
    }

    // ── فاز C (C-5b): فرم افزودن/ویرایش وام یا خرید اقساطی (`_q`) ──────────────────────────────────────────────────

    private var formDraft: LoanFormDraft? = null
    private var periodOpen = false
    private var keypadTarget = ""
    private var keypadDraft = ""

    /** `Ie[0].name`: نخستین حساب بانک/صندوق. */
    private fun formFirstAccount(): String = LoanWriteRules.defaultAccount(pickerItems.map { it.account })

    /** «ثبت وام جدید» / «ثبت قسط جدید» سربرگ صفحه (`tt(p)`). */
    fun openAdd() = openNewForm(if (_state.value.tab == LoanPageTab.PURCHASES) "purchases" else "loans")

    /** «ثبت اولین …» حالت خالی (`tt("loans")` / `tt("purchases")`). */
    fun openAddFirst() = openAdd()

    private fun openNewForm(domain: String) {
        if (editLoans == null) return
        viewModelScope.launch {
            ensureAccounts()
            formDraft = LoanFormRules.openNew(domain, null, formFirstAccount(), today())
            periodOpen = false
            renderForm()
        }
    }

    fun closeForm() {
        formDraft = null
        periodOpen = false
        keypadDraft = ""
        _state.update { it.copy(form = null, keypad = null) }
    }

    private fun updateForm(change: (LoanFormDraft) -> LoanFormDraft) {
        val d = formDraft ?: return
        formDraft = LoanFormRules.settle(change(d), formFirstAccount())
        renderForm()
    }

    fun formName(text: String) = updateForm { it.copy(name = text) }

    fun formCount(text: String) = updateForm { LoanFormRules.count(it, text) }

    fun formDescription(text: String) = updateForm { it.copy(description = text) }

    fun formNote(text: String) = updateForm { it.copy(lotteryNote = text) }

    fun formToggleIcons() = updateForm { it.copy(iconsOpen = !it.iconsOpen) }

    fun formIcon(icon: String) = updateForm { it.copy(icon = icon, iconsOpen = false) }

    /** کلید «مبلغ وام قبلاً خرج شده است» (`zt`): روشن ⇒ «توجه حسابداری». */
    fun formToggleSpent() = updateForm(LoanFormRules::toggleSpent)

    fun formConfirmSpent() = updateForm(LoanFormRules::confirmSpent)

    /** Back روی «توجه حسابداری»: بی تغییر بسته می‌شود (WebView دکمهٔ انصراف ندارد). */
    fun formDismissSpent() = updateForm { it.copy(spentDialog = false) }

    fun formToggleDown() = updateForm { it.copy(hasDown = !it.hasDown) }

    fun formToggleFee() = updateForm { it.copy(hasFee = !it.hasFee) }

    fun formToggleLottery() = updateForm { it.copy(lotteryReceived = !it.lotteryReceived) }

    fun formTogglePeriods() {
        if (formDraft == null) return
        periodOpen = !periodOpen
        renderForm()
    }

    fun formPeriod(index: Int) {
        val value = LoanFormRules.PERIODS.getOrNull(index) ?: return
        periodOpen = false
        updateForm { it.copy(period = value) }
    }

    /** «down»، «lottery»، «destination»، «fee». */
    fun formOpenPicker(which: String) = openPicker("form:$which")

    private fun formAccount(target: String): String {
        val d = formDraft ?: return ""
        return when (target) {
            "form:down" -> d.downAccount
            "form:lottery" -> d.lotteryAccount
            "form:destination" -> d.destination
            else -> d.feeAccount
        }
    }

    private fun setFormAccount(target: String, name: String) = updateForm {
        when (target) {
            "form:down" -> it.copy(downAccount = name)
            "form:lottery" -> it.copy(lotteryAccount = name)
            "form:destination" -> it.copy(destination = name)
            else -> it.copy(feeAccount = name)
        }
    }

    private fun formDateText(d: LoanFormDraft, target: String) = when (target) {
        "receive" -> d.receiveDate
        "lottery" -> d.lotteryDate
        else -> d.firstDue
    }

    /** سقف امروز برای تاریخ واریز/دریافت (`allowFuture: false`)؛ سررسید اولین قسط بی سقف. */
    private fun formDateMax(target: String): JalaliDate? = if (target == "firstDue") null else todayDate()

    private fun setFormDate(target: String, date: JalaliDate) {
        val max = formDateMax(target)
        val value = (if (max != null && date > max) max else date).toStorageString()
        updateForm {
            when (target) {
                "receive" -> it.copy(receiveDate = value)
                "lottery" -> it.copy(lotteryDate = value)
                else -> it.copy(firstDue = value)
            }
        }
    }

    /** روز قبل/بعد جعبهٔ `B0` («receive»، «lottery»، «firstDue»). */
    fun formShiftDate(target: String, days: Int) {
        val d = formDraft ?: return
        val date = JalaliCalendar.parse(formDateText(d, target)) ?: todayDate()
        setFormDate(target, com.maymoney.app.domain.JalaliDays.shift(date, days))
    }

    fun formOpenDate(target: String) {
        val d = formDraft ?: return
        val today = todayDate()
        val value = JalaliCalendar.parse(formDateText(d, target)) ?: today
        val max = formDateMax(target)
        _state.update { it.copy(datePicker = LoanDatePickerUi(value, today, max, forPay = false, formTarget = target)) }
    }

    // صفحه‌کلید مبلغ 214 («principal»، «down»، «fee»، «installment»).
    fun formOpenKeypad(target: String) {
        val d = formDraft ?: return
        keypadTarget = target
        val current = when (target) {
            "principal" -> d.principalText
            "down" -> d.downText
            "fee" -> d.feeText
            else -> d.installmentText
        }
        keypadDraft = AmountKeypadRules.normalize(LoanFormRules.digits(current)).trimStart('0')
        _state.update { it.copy(keypad = AmountKeypadUiState(1, AmountKeypadRules.display(keypadDraft), Numbers.CURRENCY_LABEL)) }
    }

    fun keypadDigits(value: String) = updateKeypad(AmountKeypadRules.append(keypadDraft, value))

    fun keypadBackspace() = updateKeypad(AmountKeypadRules.backspace(keypadDraft))

    fun keypadClear() = updateKeypad("")

    /** «تأیید»: ارقام در همان فیلد (دستگیرهٔ `onChange` آن). */
    fun keypadConfirm() {
        if (_state.value.keypad == null) return
        val digits = keypadDraft
        keypadClose()
        updateForm {
            when (keypadTarget) {
                "principal" -> LoanFormRules.principal(it, digits)
                "down" -> LoanFormRules.down(it, digits)
                "fee" -> it.copy(feeText = digits)
                else -> LoanFormRules.installment(it, digits)
            }
        }
    }

    fun keypadClose() {
        keypadDraft = ""
        _state.update { it.copy(keypad = null) }
    }

    private fun updateKeypad(next: String) {
        if (_state.value.keypad == null) return
        keypadDraft = next
        _state.update { s -> s.copy(keypad = s.keypad?.copy(display = AmountKeypadRules.display(next))) }
    }

    /** دکمهٔ پایین فرم (`we`). */
    fun formSubmit() {
        val d = formDraft ?: return
        val edit = editLoans ?: return
        viewModelScope.launch {
            when (val result = edit.submitForm(d, today(), storedValues.get(KEY_ALERT_DAYS)?.rawValue)) {
                is LoanFormResult.Invalid -> {
                    formDraft = result.draft
                    renderForm()
                }
                is LoanFormResult.Written -> handle(result.outcome) { it.copy(form = null, keypad = null) }
            }
        }
    }

    private fun amountText(text: String): String = AddTransactionFormatter.amount(AddTransactionFormatter.digits(text), numFormat)

    private fun summary(value: Long): String? = if (value > 0) money(value) else null

    private fun dateUi(text: String, capped: Boolean): LoanFormDateUi {
        val today = todayDate()
        val date = JalaliCalendar.parse(text) ?: return LoanFormDateUi(text, !capped)
        return LoanFormDateUi(AddTransactionFormatter.dateLabel(date, today), !capped || date < today)
    }

    private fun account(name: String, placeholder: String) = accountUi(name, placeholder)

    private fun renderForm() {
        val d = formDraft ?: return
        val a = LoanFormRules.amounts(d)
        val s = LoanFormRules.sections(d)
        val bad = LoanFormRules.invalid(d)
        val t = d.type
        val purchases = d.domain == "purchases"
        val lottery = t == "lottery"
        val title = if (purchases) {
            when (t) { "lottery" -> "قرعه‌کشی و صندوق"; "other_installment" -> "سایر اقساط"; else -> "اقساط" }
        } else {
            when (t) { "org_loan" -> "وام سازمانی"; "personal" -> "قرض شخصی"; else -> "وام بانکی" }
        }
        val submit = when {
            d.editingPosition != null -> "ذخیره تغییرات"
            purchases -> when (t) {
                "lottery" -> "ثبت صندوق قرعه‌کشی و ایجاد سهم‌ها"
                "other_installment" -> "ثبت تعهد و ایجاد اقساط"
                else -> "ثبت خرید اقساطی و ایجاد اقساط"
            }
            else -> "ثبت وام و زمان‌بندی اقساط"
        }
        val form = LoanFormUi(
            title = title,
            icon = d.icon,
            submitLabel = submit,
            error = d.error,
            detailsTitle = when (t) {
                "purchase" -> "مشخصات کالا و مبلغ کل خرید"
                "lottery" -> "مشخصات صندوق و مبلغ قرعه‌کشی"
                "other_installment" -> "مشخصات تعهد و مبلغ کل"
                "org_loan" -> "مشخصات وام سازمانی"
                "personal" -> "مشخصات قرض شخصی"
                else -> "مشخصات تسهیلات و وام بانکی"
            },
            nameLabel = when (t) {
                "purchase" -> "نام کالا یا خرید اقساطی"
                "lottery" -> "نام صندوق یا قرعه‌کشی خانگی"
                "other_installment" -> "عنوان قسط یا تعهد متفرقه"
                else -> "نام وام یا تسهیلات"
            },
            namePlaceholder = when (t) {
                "purchase" -> "مثلاً قسط بیمه شخص ثالث خودرو، خرید لپ‌تاپ دیجی‌کالا..."
                "lottery" -> "مثلاً صندوق قرعه‌کشی خانوادگی، صندوق همکاران..."
                "other_installment" -> "مثلاً شهریه ترم پاییز دانشگاه، حق‌اشتراک سالانه..."
                else -> "مثلاً وام مسکن، تسهیلات بانک مهر..."
            },
            name = d.name,
            nameInvalid = bad.name,
            iconsOpen = d.iconsOpen,
            icons = LoanFormRules.ICONS.map { (icon, label) -> LoanFormIconUi(icon, label, icon == d.icon) },
            principalLabel = when (t) {
                "purchase" -> "مبلغ کل خرید (قیمت کالا یا خدمات)"
                "lottery" -> "مبلغ کل قرعه‌کشی (سهم کل برنده)"
                "other_installment" -> "مبلغ کل تعهد یا بدهی"
                else -> "مبلغ اصل وام دریافتی"
            },
            principalText = amountText(d.principalText),
            principalSummary = summary(a.principal),
            principalInvalid = bad.principal,
            receiveLabel = if (purchases) (if (lottery) "تاریخ شروع صندوق" else "تاریخ خرید یا تعهد") else "تاریخ واریز / دریافت وام",
            receiveDate = dateUi(d.receiveDate, capped = true),
            down = if (s.down) {
                LoanFormDownUi(
                    on = d.hasDown, text = amountText(d.downText), summary = summary(a.down), invalid = bad.down,
                    account = account(d.downAccount, "انتخاب حساب بانکی..."), financed = if (a.financed > 0) money(a.financed) else null,
                )
            } else {
                null
            },
            lottery = if (s.lottery) {
                LoanFormLotteryUi(d.lotteryNote, d.lotteryReceived, account(d.lotteryAccount, "انتخاب حساب واریز..."), dateUi(d.lotteryDate, capped = true))
            } else {
                null
            },
            bank = if (s.bank) {
                LoanFormBankUi(
                    spent = d.alreadySpent == true,
                    destination = if (s.destination) account(d.destination, "انتخاب حساب دریافت وام...") else null,
                    feeToggle = s.feeToggle, feeOn = d.hasFee, feeText = amountText(d.feeText), feeSummary = summary(a.fee),
                    feeInvalid = bad.fee, feeAccount = account(d.feeAccount, "انتخاب حساب پرداخت کارمزد..."),
                )
            } else {
                null
            },
            installmentsTitle = if (lottery) "زمان‌بندی سهم‌های قرعه‌کشی" else "تعداد و مبالغ اقساط بازپرداخت",
            countLabel = if (lottery) "تعداد دوره‌های صندوق" else "تعداد اقساط",
            countText = Numbers.toPersianDigits(d.countText),
            countInvalid = bad.count,
            installmentLabel = if (lottery) "مبلغ سهم ماهانه" else "مبلغ هر قسط",
            installmentPlaceholder = if (lottery) "سهم ماهانه (مثلاً ۵,۰۰۰,۰۰۰)" else "مبلغ قسط",
            installmentText = amountText(d.installmentText),
            installmentSummary = summary(a.installment),
            installmentInvalid = bad.installment,
            preview = LoanFormRules.preview(d).map { row ->
                LoanFormPreviewUi(
                    row.label, row.amount?.let(::money) ?: row.text.orEmpty(),
                    when (row.tone) {
                        LoanFormPreviewRow.Tone.INSTALLMENT -> LoanFormPreviewUi.Tone.INSTALLMENT
                        LoanFormPreviewRow.Tone.TOTAL -> LoanFormPreviewUi.Tone.TOTAL
                        LoanFormPreviewRow.Tone.DOWN -> LoanFormPreviewUi.Tone.DOWN
                        LoanFormPreviewRow.Tone.PROFIT -> LoanFormPreviewUi.Tone.PROFIT
                        LoanFormPreviewRow.Tone.ZERO -> LoanFormPreviewUi.Tone.ZERO
                        LoanFormPreviewRow.Tone.LESS -> LoanFormPreviewUi.Tone.LESS
                    },
                )
            },
            firstDueLabel = if (lottery) "سررسید اولین سهم ماهانه" else "تاریخ اولین قسط",
            firstDue = dateUi(d.firstDue, capped = false),
            periodText = PERIOD_LABELS[LoanFormRules.PERIODS.indexOf(d.period)] ?: Numbers.toPersianDigits(d.period.toString()),
            periodOpen = periodOpen,
            periods = PERIOD_LABELS.values.toList(),
            description = d.description,
            spentDialog = d.spentDialog,
            currency = Numbers.CURRENCY_LABEL,
        )
        _state.update { it.copy(form = form) }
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
