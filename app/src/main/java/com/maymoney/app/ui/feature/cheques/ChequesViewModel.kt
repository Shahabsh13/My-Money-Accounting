package com.maymoney.app.ui.feature.cheques

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.ChequePageSource
import com.maymoney.app.domain.model.ChequePaymentForm
import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeTypeFilter
import com.maymoney.app.domain.model.ChequeWriteOutcome
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.cheques.ChequeWriteRules
import com.maymoney.app.domain.usecase.cheques.EditChequesUseCase
import com.maymoney.app.domain.usecase.cheques.GetChequePageUseCase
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
 * صفحهٔ «مدیریت چک‌ها» (۵i، `B9`) و کنش‌های نوشتن آن (فاز C، برش C-4؛ فقط پایگاه پیش‌نمایش Native از طریق [editCheques]):
 * «تایید وصول به حساب» (انتخابگر `Mr` + تاریخ وصول 142)، «تایید پاس‌شدن و کسر از حساب» (پنجرهٔ تأیید + تاریخ)، «برگشت چک»، «تغییر
 * وضعیت» (پنجرهٔ «وضعیت چک N»)، «تسویه یا لغو مانده» و «برگشت خورده»/«مسترد شده» چک پرداختی (پنجرهٔ «پیگیری برگشت چک» 144: لغو
 * معامله یا «ثبت پرداخت جایگزین»)، «لغو ثبت پرداخت با حساب دیگر» و «در جریان» (تأیید 004 برای 135/143). قفل 143 پیام کهربایی
 * می‌دهد. همین کنش‌ها از دکمه‌های چک کارت بازشدهٔ تراکنش‌ها ([cardPass]، [cardReturn]، [cardResume]) صدا زده می‌شوند.
 * زبانه/فیلتر/جست‌وجو بدون دیتابیس با [ChequePageRules] اعمال می‌شوند.
 */
class ChequesViewModel(
    private val getChequePage: GetChequePageUseCase,
    private val storedValues: StoredValueRepository,
    private val editCheques: EditChequesUseCase? = null,
    /** سرفصل‌های انتخابگر درختی (همان `GetPickerAccountsUseCase` فرم ثبت سند). */
    private val pickerAccounts: (suspend () -> List<PickerAccount>)? = null,
    /** امروز «yyyy/MM/dd» (تهران). */
    private val today: () -> String = { "" },
) : ViewModel() {
    private val _state = MutableStateFlow(ChequesUiState())
    val state: StateFlow<ChequesUiState> = _state.asStateFlow()

    private var source: ChequePageSource? = null
    private var numFormat: String? = null

    // تاریخ وصول (142).
    private var settlementPosition = -1
    private var settlementDate = ""
    private var settlementMin: String? = null

    // انتخابگر حساب.
    private enum class PickerPurpose { CLEAR, PAYMENT }
    private var pickerPurpose = PickerPurpose.CLEAR
    private var pickerItems: List<PickerAccount> = emptyList()
    private var pickerKeys: Map<PickerAccount, Int> = emptyMap()
    private var pickerQuery = ""
    private var pickerGroup = "bank"
    private var pickerExpanded: List<LegacyId> = emptyList()

    // فرم پرداخت جایگزین.
    private var paymentForm: ChequePaymentForm? = null
    private var paymentAccount: String? = null
    private var paymentDigits = ""
    private var paymentDate = ""
    private var paymentNotes = ""
    private var paymentError: String? = null

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (مثلاً هنگام باز شدن صفحه)؛ انتخاب زبانه/فیلتر/جست‌وجو حفظ می‌شود. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            numFormat = HomeSettings.numberFormat(storedValues)
            source = getChequePage()
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    fun selectType(type: ChequeTypeFilter) = render(_state.value.copy(type = type))

    fun selectStatus(status: ChequeStatusFilter) = render(_state.value.copy(status = status))

    fun setQuery(query: String) = render(_state.value.copy(query = query))

    private fun render(base: ChequesUiState) {
        val src = source
        if (src == null) {
            _state.value = base
            return
        }
        val view = ChequePageRules.view(src, base.type, base.status, base.query, localeSeparator())
        _state.value = base.copy(
            pendingCountText = ChequePageRules.te(view.pendingCount.toString()),
            cards = view.cards.map { card ->
                ChequeCardUi(
                    card = card,
                    amountText = card.amountSign + Numbers.formatMoney(card.amount?.toDouble(), numFormat),
                    bankLogo = card.bankLogoKey?.let { src.bankLogos[it] },
                )
            },
        )
    }

    // ── دکمه‌های کارت صفحه ───────────────────────────────────────────────────────────────────────────────────────────

    /** دکمه‌های کارت ([ChequeUnwiredAction]) برای سند [position]. */
    fun onCardAction(action: String, position: Int) {
        when (action) {
            ChequeUnwiredAction.CONFIRM -> cardPass(position)
            // «برگشت چک» صفحهٔ چک‌ها: `a(he.id, "bounced")` مستقیم (144 فقط «برگشت زدن» کارت تراکنش را می‌گیرد).
            ChequeUnwiredAction.BOUNCE -> changeStatus(position, "bounced", null, null)
            ChequeUnwiredAction.CHANGE_STATUS -> openStatus(position)
            ChequeUnwiredAction.SETTLE_REMAINDER -> openReturn(position, checkLock = false, statusChange = false)
            ChequeUnwiredAction.CANCEL_RESOLUTION ->
                _state.update { it.copy(confirm = ChequeConfirmUi(ChequeWriteRules.CANCEL_RESOLUTION_CONFIRM, ChequeConfirmKind.CANCEL_RESOLUTION, position)) }
        }
    }

    /** «تایید وصول/پاس» (صفحه یا «وصول چک به حساب»/«پاس‌شدن چک و کسر از حساب» کارت تراکنش). */
    fun cardPass(position: Int) {
        val edit = editCheques ?: return
        viewModelScope.launch {
            when (val r = edit.confirmTarget(position, today())) {
                is EditChequesUseCase.Result.Locked -> notice(r.message)
                is EditChequesUseCase.Result.Confirm -> {
                    val t = r.target
                    settlementPosition = position
                    settlementMin = t.minDate
                    settlementDate = t.defaultDate
                    if (t.income) {
                        openPicker(PickerPurpose.CLEAR, "bank")
                        _state.update {
                            it.copy(pickerSubtitle = "انتخاب حساب بانکی جهت واریز و افزایش موجودی به مبلغ " + money(t.amount), settlement = settlementUi())
                        }
                    } else {
                        _state.update {
                            it.copy(pass = ChequePassUi(position, money(t.amount), t.numberText, t.bankText), settlement = settlementUi())
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    /** «برگشت زدن» کارت تراکنش (144؛ B82 چک دریافتی مستقیم). */
    fun cardReturn(position: Int) = openReturn(position, checkLock = true, status = "bounced")

    /** «تغییر وضعیت به در جریان»/«برگشت به در جریان» کارت تراکنش (تأیید 135 فقط برای چک برگشتی/مسترد بی لغو معامله). */
    fun cardResume(position: Int) {
        val edit = editCheques ?: return
        viewModelScope.launch {
            val message = edit.resumeConfirm(position, fromStatusSheet = false)
            if (message != null) {
                _state.update { it.copy(confirm = ChequeConfirmUi(message, ChequeConfirmKind.RESUME, position)) }
            } else {
                handle(edit.resume(position))
            }
        }
    }

    // ── پنجرهٔ «وضعیت چک N» ─────────────────────────────────────────────────────────────────────────────────────────

    fun openStatus(position: Int) {
        val edit = editCheques ?: return
        viewModelScope.launch {
            edit.lock(position)?.let { notice(it); return@launch }
            val card = source?.records?.firstOrNull { it.position == position } ?: return@launch
            _state.update { it.copy(statusSheet = ChequeStatusSheetUi(position, ChequePageRules.te(card.check.number.orEmpty()), card.check.status)) }
        }
    }

    fun closeStatus() = _state.update { it.copy(statusSheet = null) }

    /** گزینهٔ پنجرهٔ «وضعیت چک» (`in_progress`، `in_bank`، `cleared`، `refunded`، `bounced`). */
    fun statusOption(status: String) {
        val sheet = _state.value.statusSheet ?: return
        val edit = editCheques ?: return
        val position = sheet.position
        closeStatus()
        when (status) {
            "cleared" -> cardPass(position)
            "bounced", "refunded" -> openReturn(position, checkLock = true, status = status)
            "in_progress" -> viewModelScope.launch {
                val message = edit.resumeConfirm(position, fromStatusSheet = true)
                if (message != null) _state.update { it.copy(confirm = ChequeConfirmUi(message, ChequeConfirmKind.RESUME, position)) }
                else handle(edit.resume(position))
            }
            else -> changeStatus(position, status, null, null)
        }
    }

    private fun changeStatus(position: Int, status: String, chosen: String?, settlement: String?) {
        val edit = editCheques ?: return
        viewModelScope.launch { handle(edit.changeStatus(position, status, chosen, settlement)) }
    }

    // ── تأیید 004 ──────────────────────────────────────────────────────────────────────────────────────────────────

    fun confirmYes() {
        val c = _state.value.confirm ?: return
        val edit = editCheques ?: return
        _state.update { it.copy(confirm = null) }
        viewModelScope.launch {
            handle(
                when (c.kind) {
                    ChequeConfirmKind.RESUME -> edit.resume(c.position)
                    ChequeConfirmKind.CANCEL_RESOLUTION -> edit.cancelResolution(c.position).also {
                        if (it == ChequeWriteOutcome.Unchanged) notice("لغو اتصال حساب انجام نشد.")
                    }
                },
            )
        }
    }

    fun confirmNo() = _state.update { it.copy(confirm = null) }

    // ── تاریخ وصول (142) و پنجرهٔ پاس ──────────────────────────────────────────────────────────────────────────────

    private fun settlementUi(): ChequeSettlementUi {
        val date = JalaliCalendar.parse(settlementDate)
        val todayDate = JalaliCalendar.parse(today())
        val label = if (date != null && todayDate != null) friendly(date, todayDate) else ""
        return ChequeSettlementUi(label, "وصول: " + JalaliCalendar.toPersianDigits(settlementDate), settlementMin.isNullOrEmpty() || settlementDate > settlementMin!!)
    }

    /** `friendlyDate` اسکریپت 142: «(امروز)»/«(دیروز)»/«(فردا)» + روز هفته، روز، ماه و سال. */
    private fun friendly(date: JalaliDate, todayDate: JalaliDate): String {
        val base = AddTransactionFormatter.dateLabel(date, JalaliDate(1, 1, 1)).removePrefix("(امروز) ")
        val prefix = when (date) {
            todayDate -> "(امروز) "
            JalaliDays.shift(todayDate, -1) -> "(دیروز) "
            JalaliDays.shift(todayDate, 1) -> "(فردا) "
            else -> ""
        }
        return prefix + base
    }

    fun settlementShift(days: Int) {
        val date = JalaliCalendar.parse(settlementDate) ?: return
        settlementDate = ChequeWriteRules.settlementDefault(JalaliDays.shift(date, days).toStorageString(), settlementMin, today())
        _state.update { it.copy(settlement = settlementUi()) }
    }

    fun openSettlementPicker() {
        val date = JalaliCalendar.parse(settlementDate) ?: return
        val todayDate = JalaliCalendar.parse(today()) ?: date
        _state.update { it.copy(datePicker = ChequeDatePickerUi(date, todayDate, JalaliCalendar.parse(settlementMin), null, forPayment = false)) }
    }

    fun datePicked(date: JalaliDate) {
        val picker = _state.value.datePicker ?: return
        if (picker.forPayment) {
            paymentDate = date.toStorageString()
            _state.update { it.copy(datePicker = null) }
            renderPayment()
        } else {
            settlementDate = ChequeWriteRules.settlementDefault(date.toStorageString(), settlementMin, today())
            _state.update { it.copy(datePicker = null, settlement = settlementUi()) }
        }
    }

    fun closeDatePicker() = _state.update { it.copy(datePicker = null) }

    /** «تایید و کسر از حساب» پنجرهٔ پاس: `a(b.id, "cleared", linkedBank || account)` با تاریخ وصول. */
    fun passConfirm() {
        val pass = _state.value.pass ?: return
        val edit = editCheques ?: return
        _state.update { it.copy(pass = null, settlement = null) }
        viewModelScope.launch {
            val target = (edit.confirmTarget(pass.position, today()) as? EditChequesUseCase.Result.Confirm)?.target
            handle(edit.changeStatus(pass.position, "cleared", target?.chosen, settlementDate))
        }
    }

    fun closePass() = _state.update { it.copy(pass = null, settlement = null) }

    // ── انتخابگر حساب (`Mr` وصول، 144 پرداخت) ─────────────────────────────────────────────────────────────────────

    private suspend fun openPicker(purpose: PickerPurpose, group: String) {
        if (pickerItems.isEmpty()) {
            pickerItems = pickerAccounts?.invoke().orEmpty()
            pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
        }
        pickerPurpose = purpose
        pickerQuery = ""
        pickerGroup = group
        pickerExpanded = emptyList()
        refreshPicker()
    }

    private fun allowedGroups(): List<String> =
        if (pickerPurpose == PickerPurpose.CLEAR) listOf("bank", "cash", "person", "gold", "crypto") else listOf("bank", "cash")

    private fun refreshPicker() {
        val groups = AccountPickerRules.groups(allowedGroups())
        val group = if (groups.any { it.id == pickerGroup }) pickerGroup else AccountPickerRules.initialGroup(pickerItems, groups, null, "bank")
        val items = if (pickerPurpose == PickerPurpose.PAYMENT) pickerItems.filter { it.account.active != false } else pickerItems
        val view = AccountPickerRules.view(items, groups, group, pickerQuery, pickerExpanded, null)
        val selected = if (pickerPurpose == PickerPurpose.PAYMENT) paymentAccount else null
        _state.update { it.copy(picker = pickerUi(view, group, selected)) }
    }

    private fun pickerUi(view: AccountPickerView, group: String, selectedName: String?): AccountPickerUiState {
        fun item(p: PickerAccount) = PickerItemUi(
            key = pickerKeys[p] ?: -1,
            name = p.account.name.orEmpty(),
            picture = p.account.picture.orEmpty(),
            description = p.description,
            selected = selectedName != null && p.account.name == selectedName,
            pinned = p.account.pinned == true,
            bankBackground = p.bankLogo?.background,
            bankLogo = p.bankLogo?.image,
        )
        return AccountPickerUiState(
            title = if (pickerPurpose == PickerPurpose.CLEAR) "تایید وصول چک به حساب" else "انتخاب حساب پرداخت",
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
        if (pickerPurpose == PickerPurpose.PAYMENT) {
            paymentAccount = name
            _state.update { it.copy(picker = null) }
            renderPayment()
            return
        }
        val position = settlementPosition
        val date = settlementDate
        _state.update { it.copy(picker = null, pickerSubtitle = null, settlement = null) }
        changeStatus(position, "cleared", name, date)
    }

    fun closePicker() {
        val payment = pickerPurpose == PickerPurpose.PAYMENT
        _state.update { if (payment) it.copy(picker = null) else it.copy(picker = null, pickerSubtitle = null, settlement = null) }
    }

    // ── «پیگیری برگشت چک» (144) ────────────────────────────────────────────────────────────────────────────────────

    private fun openReturn(position: Int, checkLock: Boolean, status: String = "bounced", statusChange: Boolean = true) {
        val edit = editCheques ?: return
        viewModelScope.launch {
            when (val r = edit.openReturn(position, checkLock, statusChange, localeSeparator())) {
                is EditChequesUseCase.Result.Locked -> notice(r.message)
                EditChequesUseCase.Result.Direct -> handle(edit.changeStatus(position, status, null, null))
                is EditChequesUseCase.Result.Return -> {
                    val d = r.dialog
                    paymentForm = null
                    _state.update { it.copy(returnFlow = ChequeReturnUi(position, returnAmount(position) ?: d.amountText, d.numberText, d.settled, d.note, ChequeWriteRules.RETURN_NOTE)) }
                }
                else -> Unit
            }
        }
    }

    fun returnClose() {
        paymentForm = null
        _state.update { it.copy(returnFlow = null, picker = if (pickerPurpose == PickerPurpose.PAYMENT) null else it.picker) }
    }

    /**
     * 144 متن مبلغ را از پاراگراف «… ریال» کارت لمس‌شده می‌خواند (کارت صفحهٔ چک‌ها: «+ ۲۵،۰۰۰،۰۰۰ ریال» با قالب عدد کاربر)؛ بی کارت
     * (کارت تراکنش) متن `toLocaleString("fa-IR")` دامنه.
     */
    private fun returnAmount(position: Int): String? = _state.value.cards.firstOrNull { it.card.position == position }?.amountText

    /** «معامله / ماندهٔ بدهی لغو شده» با تاریخ امروز. */
    fun returnCancelDebt() {
        val flow = _state.value.returnFlow ?: return
        if (flow.settled) return
        val edit = editCheques ?: return
        viewModelScope.launch {
            val outcome = edit.cancelDebt(flow.position, today())
            if (outcome is ChequeWriteOutcome.Saved) {
                _state.update { it.copy(returnFlow = null) }
                handle(outcome)
            }
        }
    }

    /** «ثبت پرداخت جایگزین»: فرم حساب/مبلغ/تاریخ/شرح. */
    fun returnAccount() {
        val flow = _state.value.returnFlow ?: return
        if (flow.settled) return
        val edit = editCheques ?: return
        viewModelScope.launch {
            val form = edit.paymentForm(flow.position, localeSeparator()) ?: return@launch
            paymentForm = form
            paymentAccount = form.defaultAccount
            paymentDigits = form.amountDigits
            paymentDate = today()
            paymentNotes = ""
            paymentError = null
            renderPayment()
        }
    }

    /** «بازگشت» فرم پرداخت ⇒ نمای گزینه‌ها. */
    fun paymentBack() {
        paymentForm = null
        _state.update { s -> s.copy(returnFlow = s.returnFlow?.copy(payment = null)) }
    }

    private fun renderPayment() {
        val form = paymentForm ?: return
        val chosen = form.accounts.firstOrNull { it.name == paymentAccount }
        val date = JalaliCalendar.parse(paymentDate)
        val todayDate = JalaliCalendar.parse(today())
        val min = JalaliCalendar.parse(form.minDate)
        val ui = ChequePaymentUi(
            intro = form.intro,
            remainingText = form.remainingText,
            accountName = chosen?.name ?: "انتخاب حساب بانکی یا صندوق...",
            accountPicture = chosen?.picture?.takeIf { it.isNotEmpty() } ?: if (chosen?.group == "cash") "💵" else "🏦",
            amountText = if (paymentDigits.isEmpty()) "" else ChequeWriteRules.faGroup(paymentDigits.toLong(), localeSeparator()),
            // `Intl.DateTimeFormat("fa-IR-u-ca-persian", {day, month: "long", year})`: «۱۹ آذر ۱۴۰۵» بی روز هفته.
            dateLabel = if (date != null) AddTransactionFormatter.dateLabel(date, JalaliDate(1, 1, 1)).substringAfter(' ') else "",
            canPrevious = date != null && (min == null || date > min),
            canNext = date != null && (todayDate == null || date < todayDate),
            notes = paymentNotes,
            error = paymentError,
            canSave = form.canSave,
        )
        _state.update { s -> s.copy(returnFlow = s.returnFlow?.copy(payment = ui)) }
    }

    fun paymentOpenAccounts() {
        viewModelScope.launch { openPicker(PickerPurpose.PAYMENT, "bank") }
    }

    fun paymentAmount(text: String) {
        paymentDigits = AddTransactionFormatter.digits(text)
        paymentError = null
        renderPayment()
    }

    fun paymentNotes(text: String) {
        paymentNotes = text
        paymentError = null
        renderPayment()
    }

    fun paymentShift(days: Int) {
        val date = JalaliCalendar.parse(paymentDate) ?: return
        val next = JalaliDays.shift(date, days)
        val min = JalaliCalendar.parse(paymentForm?.minDate)
        val max = JalaliCalendar.parse(today())
        if ((min != null && next < min) || (max != null && next > max)) return
        paymentDate = next.toStorageString()
        renderPayment()
    }

    fun paymentOpenDatePicker() {
        val date = JalaliCalendar.parse(paymentDate) ?: return
        val todayDate = JalaliCalendar.parse(today()) ?: date
        _state.update { it.copy(datePicker = ChequeDatePickerUi(date, todayDate, JalaliCalendar.parse(paymentForm?.minDate), todayDate, forPayment = true)) }
    }

    /** «ثبت پرداخت جایگزین»: خطای مبلغ پیش از نوشتن (144)، خطای ثبت پس از رد شدن 134. */
    fun paymentSave() {
        val flow = _state.value.returnFlow ?: return
        val form = paymentForm ?: return
        val edit = editCheques ?: return
        val account = paymentAccount ?: return
        if (!form.canSave) return
        val amount = paymentDigits.toLongOrNull() ?: 0L
        if (amount <= 0 || amount > form.remaining) {
            paymentError = ChequeWriteRules.PAYMENT_AMOUNT_ERROR
            renderPayment()
            return
        }
        viewModelScope.launch {
            val outcome = edit.savePayment(flow.position, account, paymentDate, paymentDigits, paymentNotes, null, null, today())
            if (outcome is ChequeWriteOutcome.Saved) {
                paymentForm = null
                _state.update { it.copy(returnFlow = null) }
                handle(outcome)
            } else {
                paymentError = ChequeWriteRules.PAYMENT_SAVE_ERROR
                renderPayment()
            }
        }
    }

    // ── نتیجه‌ها و پیام‌ها ─────────────────────────────────────────────────────────────────────────────────────────

    private fun handle(outcome: ChequeWriteOutcome) {
        when (outcome) {
            is ChequeWriteOutcome.Saved -> {
                outcome.plan.toast?.let(::toast)
                _state.update { it.copy(writeCount = it.writeCount + 1) }
                refresh()
            }
            is ChequeWriteOutcome.Blocked -> if (outcome.lock) notice(outcome.message) else toast(outcome.message)
            ChequeWriteOutcome.Unchanged -> Unit
        }
    }

    private fun toast(text: String) {
        _state.update { it.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(text))) }
    }

    private fun notice(text: String) {
        _state.update { it.copy(notice = ChequeNoticeUi(TransactionToastUi.nextId(), text)) }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }

    fun consumeNotice() = _state.update { it.copy(notice = null) }

    /** `Ze(amount)`: مبلغ با قالب عدد کاربر و « ریال». */
    /** فاز C (C-8b2، B122): جداکنندهٔ جاهای `toLocaleString("fa-IR")` (140/144) از تنظیم «جداسازی ارقام». */
    private fun localeSeparator(): String = com.maymoney.app.core.format.NumberFormatPreference.localeSeparator(numFormat)

    private fun money(amount: Long?): String = Numbers.formatMoney((amount ?: 0L).toDouble(), numFormat)
}
