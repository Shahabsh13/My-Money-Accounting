package com.maymoney.app.ui.feature.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringPageSource
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.recurring.GetRecurringPageUseCase
import com.maymoney.app.domain.usecase.recurring.RecurringPageRules
import com.maymoney.app.domain.usecase.recurring.ShortcutPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.RecurringFormDraft
import com.maymoney.app.domain.model.RecurringRegisterResult
import com.maymoney.app.domain.model.RecurringSaveResult
import com.maymoney.app.domain.model.ShortcutFormDraft
import com.maymoney.app.domain.model.ShortcutSaveResult
import com.maymoney.app.domain.model.RecurringTemplate
import com.maymoney.app.domain.usecase.recurring.EditRecurringUseCase
import com.maymoney.app.domain.usecase.recurring.EditShortcutsUseCase
import com.maymoney.app.domain.usecase.recurring.RecurringWriteRules
import com.maymoney.app.domain.usecase.recurring.ShortcutWriteRules
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.AddTransactionFormatter
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadRules
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadUiState
import com.maymoney.app.ui.feature.addtransaction.PickerItemUi
import com.maymoney.app.ui.feature.addtransaction.PickerParentUi
import com.maymoney.app.ui.feature.addtransaction.PickerTabUi
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * صفحهٔ «دوره‌ای و میانبرهای سریع» (بند ۳، `Aq` + `P9`). قواعد و میانبرها را با [GetRecurringPageUseCase] می‌خواند و نماها را با
 * [RecurringPageRules] و [ShortcutPageRules] می‌سازد؛ زبانه و فیلتر فقط در حافظه‌اند. فاز C (C-7): «تعریف جدید»/مداد (فرم `Eq`)،
 * توقف/فعال‌سازی، سطل و «ثبت نوبت جاری» با [editRecurring] و «میانبر جدید»/مداد (پایین‌برگه)، کلید، جابه‌جایی و حذف میانبر با
 * [editShortcuts] فقط در پایگاه پیش‌نمایش Native می‌نویسند. [today] امروز تهران (`yyyy/MM/dd`).
 */
class RecurringViewModel(
    private val getRecurringPage: GetRecurringPageUseCase,
    private val storedValues: StoredValueRepository,
    /** فاز C (C-7): فرم `Eq`، توقف/فعال‌سازی، حذف و «ثبت نوبت جاری» (فقط پایگاه پیش‌نمایش Native). */
    private val editRecurring: EditRecurringUseCase? = null,
    /** فاز C (C-7): فرم و کنش‌های «مدیریت میانبرها». */
    private val editShortcuts: EditShortcutsUseCase? = null,
    /** حساب‌های انتخابگر درختی (`Mr`) و جعبه‌های `Oo`. */
    private val pickerAccounts: (suspend () -> List<PickerAccount>)? = null,
    private val today: () -> String,
) : ViewModel() {
    private val _state = MutableStateFlow(RecurringUiState())
    val state: StateFlow<RecurringUiState> = _state.asStateFlow()

    private var source: RecurringPageSource? = null
    private var numFormat: String? = null

    init {
        refresh()
    }

    /** باز کردن صفحه روی زبانهٔ [tab] (از «بیشتر»: «دوره‌ای»؛ از «تنظیم میانبرها» خانه: «میانبرهای سریع»)؛ فیلتر از نو. */
    fun open(tab: RecurringTab = RecurringTab.RECURRING) {
        _state.value = _state.value.copy(tab = tab, filter = RecurringFilter.ALL)
        refresh()
    }

    /** خواندن دوباره از پایگاه داده؛ زبانهٔ فعلی می‌ماند و فیلتر مثل WebView از «همه» شروع می‌شود. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            numFormat = HomeSettings.numberFormat(storedValues)
            source = getRecurringPage(today())
            render(_state.value.copy(loaded = true, themeRaw = theme, filter = RecurringFilter.ALL))
        }
    }

    /** زبانه‌های «دوره‌ای / میانبرهای سریع» (در WebView دو صفحهٔ جدا با همان نوار زبانه). */
    fun selectTab(tab: RecurringTab) = render(_state.value.copy(tab = tab, filter = RecurringFilter.ALL))

    /** دکمه‌های فیلتر «همه / هزینه‌ها / درآمدها / انتقال‌ها / متوقف‌شده» (فقط نمایش). */
    fun selectFilter(filter: RecurringFilter) = render(_state.value.copy(filter = filter))

    private fun money(value: Double?): String = Numbers.formatMoney(value, numFormat)

    // ── فاز C (C-7): نوشتن ─────────────────────────────────────────────────────────────────────────────────────────────

    private var accountsLoaded = false
    private var pickerItems: List<PickerAccount> = emptyList()
    private var pickerKeys: Map<PickerAccount, Int> = emptyMap()
    private var pickerTarget: RecurringPickerTarget? = null
    private var pickerQuery = ""
    private var pickerGroup = ""
    private var pickerExpanded: List<LegacyId> = emptyList()
    private var keypadDraft: String? = null
    private var keypadForShortcut = false
    private var toastSeq = 0L

    private fun todayDate(): JalaliDate = JalaliCalendar.parse(today()) ?: JalaliDate(1405, 1, 1)

    private suspend fun ensureAccounts() {
        if (accountsLoaded) return
        accountsLoaded = true
        pickerItems = pickerAccounts?.invoke().orEmpty()
        pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
    }

    private fun toast(text: String) {
        toastSeq++
        _state.update { it.copy(toast = TransactionToastUi(toastSeq, text)) }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }

    fun closeAlert() = _state.update { it.copy(alert = null) }

    private fun accountUi(name: String, placeholder: String): FormAccountUi {
        val item = pickerItems.firstOrNull { it.account.name == name }
        val account = item?.account
        return FormAccountUi(
            name = name.takeIf { it.isNotEmpty() },
            picture = account?.picture?.takeIf { it.isNotEmpty() },
            code = account?.code?.takeIf { it.isNotEmpty() },
            logo = item?.bankLogo?.image,
            logoBackground = item?.bankLogo?.background,
            placeholder = placeholder,
        )
    }

    private fun amountText(digits: String): String =
        if (digits.isEmpty()) "" else Numbers.formatAmount(digits.toDoubleOrNull(), numFormat)

    private fun formUi(draft: RecurringFormDraft, editingPosition: Int?, submitted: Boolean): RecurringFormUi {
        val all = pickerItems.map { it.account }
        val start = JalaliCalendar.parse(draft.startDate) ?: todayDate()
        return RecurringFormUi(
            editingPosition = editingPosition,
            draft = draft,
            submitted = submitted,
            errors = RecurringWriteRules.validate(draft, all),
            amountText = amountText(draft.amountDigits),
            category = accountUi(draft.category, "انتخاب سرفصل..."),
            from = accountUi(draft.fromAccount, "انتخاب حساب بانکی..."),
            to = accountUi(draft.toAccount, "انتخاب حساب مقصد..."),
            frequencyLabel = RecurringWriteRules.FREQUENCIES.firstOrNull { it.first == draft.frequency }?.second.orEmpty(),
            reminderLabel = RecurringWriteRules.REMINDERS.firstOrNull { it.first == draft.remindDaysBefore }?.second.orEmpty(),
            startDate = start,
            dateLabel = AddTransactionFormatter.dateLabel(start, todayDate()),
            maxText = Numbers.toPersianDigits(draft.maxExecutions),
            currency = Numbers.CURRENCY_LABEL,
            dayText = draft.dayOfMonth.toString(),
            intervalText = draft.intervalValue.toString(),
            templates = RecurringWriteRules.TEMPLATES,
        )
    }

    private fun updateForm(change: (RecurringFormDraft) -> RecurringFormDraft) {
        val form = _state.value.form ?: return
        _state.update { it.copy(form = formUi(change(form.draft), form.editingPosition, form.submitted)) }
    }

    /** «تعریف جدید» / «تعریف اولین تراکنش دوره‌ای» (`useEffect` فرم تازه). */
    fun openNewRule() {
        val edit = editRecurring ?: return
        viewModelScope.launch {
            ensureAccounts()
            val draft = RecurringWriteRules.newDraft(edit.accounts(), today())
            _state.update { it.copy(form = formUi(draft, null, false)) }
        }
    }

    /** مداد کارت (B105: قاعدهٔ ناقص پیش‌فرض می‌گیرد). */
    fun openEditRule(position: Int) {
        val edit = editRecurring ?: return
        viewModelScope.launch {
            ensureAccounts()
            val rule = edit.ruleAt(position) ?: return@launch
            _state.update { it.copy(form = formUi(RecurringWriteRules.editDraft(rule, today()), position, false)) }
        }
    }

    fun closeForm() = _state.update { it.copy(form = null) }

    fun applyTemplate(template: RecurringTemplate) = updateForm { RecurringWriteRules.applyTemplate(it, template) }

    /** دکمه‌های نوع؛ B108: سرفصل نامتناسب عوض می‌شود. */
    fun setType(type: String) = updateForm { RecurringWriteRules.withType(it, type, pickerItems.map { p -> p.account }) }

    fun setTitle(text: String) = updateForm { it.copy(title = text) }

    fun setDescription(text: String) = updateForm { it.copy(description = text) }

    /** «روز ماه (۱ تا ۳۱)»: `Math.max(1, Math.min(31, Number(v)))`؛ خالی ⇒ ۱. */
    fun setDayOfMonth(text: String) = updateForm {
        val n = RecurringWriteRules.digits(text).take(4).toLongOrNull() ?: 1L
        it.copy(dayOfMonth = n.coerceIn(1L, 31L))
    }

    /** «فاصله تکرار (ضریب)»: `Math.max(1, Number(v))` (سقف ۹۹۹ برای کادر). */
    fun setInterval(text: String) = updateForm {
        val n = RecurringWriteRules.digits(text).take(3).toLongOrNull() ?: 1L
        it.copy(intervalValue = n.coerceAtLeast(1L))
    }

    /** «حداکثر دفعات اجرا»: فقط ارقام (`te(v.replace(/\D/g, ""))`). */
    fun setMaxExecutions(text: String) = updateForm { it.copy(maxExecutions = RecurringWriteRules.digits(text).take(6)) }

    fun setAutoCreate(on: Boolean) = updateForm { it.copy(autoCreate = on) }

    fun shiftStartDate(days: Int) {
        val form = _state.value.form ?: return
        val next = JalaliDays.shift(form.startDate, days)
        updateForm { it.copy(startDate = next.toStorageString()) }
    }

    fun openStartDatePicker() {
        val form = _state.value.form ?: return
        _state.update { it.copy(datePicker = RecurringDatePickerUi(form.startDate, todayDate())) }
    }

    fun datePicked(date: JalaliDate) {
        _state.update { it.copy(datePicker = null) }
        updateForm { it.copy(startDate = date.toStorageString()) }
    }

    fun closeDatePicker() = _state.update { it.copy(datePicker = null) }

    fun openSelect(kind: RecurringSelectUi.Kind) {
        val form = _state.value.form ?: return
        val select = when (kind) {
            RecurringSelectUi.Kind.FREQUENCY -> RecurringSelectUi(
                kind, "دوره تکرار", RecurringWriteRules.FREQUENCIES.map { it.second },
                RecurringWriteRules.FREQUENCIES.indexOfFirst { it.first == form.draft.frequency },
            )
            RecurringSelectUi.Kind.REMINDER -> RecurringSelectUi(
                kind, "یادآوری قبل از سررسید", RecurringWriteRules.REMINDERS.map { it.second },
                RecurringWriteRules.REMINDERS.indexOfFirst { it.first == form.draft.remindDaysBefore },
            )
        }
        _state.update { it.copy(select = select) }
    }

    fun chooseSelect(index: Int) {
        val select = _state.value.select ?: return
        _state.update { it.copy(select = null) }
        when (select.kind) {
            RecurringSelectUi.Kind.FREQUENCY -> RecurringWriteRules.FREQUENCIES.getOrNull(index)?.let { f -> updateForm { it.copy(frequency = f.first) } }
            RecurringSelectUi.Kind.REMINDER -> RecurringWriteRules.REMINDERS.getOrNull(index)?.let { r -> updateForm { it.copy(remindDaysBefore = r.first) } }
        }
    }

    fun closeSelect() = _state.update { it.copy(select = null) }

    /** «ثبت و فعال‌سازی …» / «ذخیره تغییرات …» (`ge` + `T`). */
    fun submitForm() {
        val form = _state.value.form ?: return
        val edit = editRecurring ?: return
        viewModelScope.launch {
            when (val result = edit.save(form.draft, form.editingPosition, today())) {
                is RecurringSaveResult.Invalid -> _state.update { s -> s.form?.let { s.copy(form = it.copy(submitted = true)) } ?: s }
                is RecurringSaveResult.Saved -> afterWrite(RecurringWriteRules.saveToast(result.edited)) { it.copy(form = null) }
                RecurringSaveResult.Missing -> _state.update { it.copy(form = null) }
            }
        }
    }

    /** دکمهٔ «متوقف/فعال» کارت (`P`؛ B102/B103). */
    fun toggleRule(position: Int) {
        val edit = editRecurring ?: return
        viewModelScope.launch { edit.toggle(position)?.let { msg -> afterWrite(msg) { it } } }
    }

    /** سطل کارت (`I`، بی پنجرهٔ تأیید مثل WebView؛ B103 فقط همان قلم). */
    fun deleteRule(position: Int) {
        val edit = editRecurring ?: return
        viewModelScope.launch { if (edit.delete(position)) afterWrite(RecurringWriteRules.DELETE_TOAST) { it } }
    }

    /** «ثبت نوبت جاری» (`U` + `Fe`؛ B98–B101). */
    fun registerRule(position: Int) {
        val edit = editRecurring ?: return
        viewModelScope.launch {
            when (val result = edit.register(position, today())) {
                is RecurringRegisterResult.Registered -> afterWrite(result.toast) { it }
                is RecurringRegisterResult.Refused -> _state.update { it.copy(alert = result.message) }
                RecurringRegisterResult.Missing -> Unit
            }
        }
    }

    // ── میانبرها ──

    private fun shortcutUi(draft: ShortcutFormDraft, editingPosition: Int?, submitted: Boolean): ShortcutFormUi {
        val income = ShortcutWriteRules.isIncome(draft)
        return ShortcutFormUi(
            editingPosition = editingPosition,
            draft = draft,
            submitted = submitted,
            errors = ShortcutWriteRules.validate(draft),
            to = accountUi(draft.to.orEmpty(), if (income) "انتخاب سرفصل درآمد یا شخص..." else "انتخاب سرفصل هزینه یا شخص..."),
            from = accountUi(draft.from.orEmpty(), "انتخاب حساب بانکی یا صندوق..."),
            amountText = amountText(draft.amountDigits),
            currency = Numbers.CURRENCY_LABEL,
            income = income,
            toLabel = ShortcutWriteRules.toLabel(draft),
            fromLabel = ShortcutWriteRules.fromLabel(draft),
        )
    }

    private fun updateShortcut(change: (ShortcutFormDraft) -> ShortcutFormDraft) {
        val form = _state.value.shortcutForm ?: return
        _state.update { it.copy(shortcutForm = shortcutUi(change(form.draft), form.editingPosition, form.submitted)) }
    }

    fun openNewShortcut() {
        if (editShortcuts == null) return
        viewModelScope.launch {
            ensureAccounts()
            _state.update { it.copy(shortcutForm = shortcutUi(ShortcutWriteRules.newDraft(), null, false)) }
        }
    }

    /** مداد ردیف (`{...X, type: X.type || "expense"}`؛ B106 مبلغ عددی قدیمی). */
    fun openEditShortcut(position: Int) {
        val edit = editShortcuts ?: return
        viewModelScope.launch {
            ensureAccounts()
            val shortcut = edit.shortcutAt(position) ?: return@launch
            _state.update { it.copy(shortcutForm = shortcutUi(ShortcutWriteRules.editDraft(shortcut), position, false)) }
        }
    }

    /** «انصراف» / × (`c(null), b(false)`). */
    fun closeShortcutForm() = _state.update { it.copy(shortcutForm = null) }

    fun setShortcutType(type: String) = updateShortcut { it.copy(type = type) }

    fun setShortcutName(text: String) = updateShortcut { it.copy(name = text) }

    fun setShortcutDescription(text: String) = updateShortcut { it.copy(description = text) }

    /** × کنار «پرداخت به/از حساب» (`{...l, to: undefined}`). */
    fun clearShortcutTo() = updateShortcut { it.copy(to = null) }

    fun clearShortcutFrom() = updateShortcut { it.copy(from = null) }

    fun saveShortcut() {
        val form = _state.value.shortcutForm ?: return
        val edit = editShortcuts ?: return
        viewModelScope.launch {
            when (edit.save(form.draft, form.editingPosition)) {
                is ShortcutSaveResult.Invalid -> _state.update { s -> s.shortcutForm?.let { s.copy(shortcutForm = it.copy(submitted = true)) } ?: s }
                is ShortcutSaveResult.Saved -> afterWrite(null) { it.copy(shortcutForm = null) }
                ShortcutSaveResult.Missing -> _state.update { it.copy(shortcutForm = null) }
            }
        }
    }

    /** کلید «فعال در داشبورد» (`z`؛ B103 فقط همان ردیف). */
    fun toggleShortcut(position: Int) {
        val edit = editShortcuts ?: return
        viewModelScope.launch { if (edit.toggle(position)) afterWrite(null) { it } }
    }

    /** «حرکت به بالا/پایین» (`_`). */
    fun moveShortcut(position: Int, delta: Int) {
        val edit = editShortcuts ?: return
        viewModelScope.launch { if (edit.move(position, delta)) afterWrite(null) { it } }
    }

    /** B237: رها کردن میانبر کشیده‌شده از جای [from] روی ردیف [to]. */
    fun moveShortcutTo(from: Int, to: Int) {
        val edit = editShortcuts ?: return
        viewModelScope.launch { if (edit.moveTo(from, to)) afterWrite(null) { it } }
    }

    /** سطل ردیف ⇒ «حذف میانبر؟». */
    fun askDeleteShortcut(position: Int) = _state.update { it.copy(shortcutDelete = position) }

    fun cancelDeleteShortcut() = _state.update { it.copy(shortcutDelete = null) }

    fun confirmDeleteShortcut() {
        val position = _state.value.shortcutDelete ?: return
        val edit = editShortcuts ?: return
        viewModelScope.launch {
            if (edit.delete(position)) afterWrite(null) { it.copy(shortcutDelete = null) } else _state.update { it.copy(shortcutDelete = null) }
        }
    }

    // ── صفحه‌کلید مبلغ (214) ──

    fun openKeypad(forShortcut: Boolean) {
        val digits = if (forShortcut) _state.value.shortcutForm?.draft?.amountDigits else _state.value.form?.draft?.amountDigits
        keypadDraft = AmountKeypadRules.normalize(digits ?: return)
        keypadForShortcut = forShortcut
        publishKeypad()
    }

    private fun publishKeypad() = _state.update {
        it.copy(keypad = keypadDraft?.let { d -> AmountKeypadUiState(1, AmountKeypadRules.display(d, numFormat), Numbers.CURRENCY_LABEL) })
    }

    private fun updateKeypad(change: (String) -> String) {
        val draft = keypadDraft ?: return
        keypadDraft = change(draft)
        publishKeypad()
    }

    fun keypadDigits(value: String) = updateKeypad { AmountKeypadRules.append(it, value) }

    fun keypadBackspace() = updateKeypad { AmountKeypadRules.backspace(it) }

    fun keypadClear() = updateKeypad { "" }

    fun keypadConfirm() {
        val digits = keypadDraft ?: return
        keypadDraft = null
        publishKeypad()
        if (keypadForShortcut) updateShortcut { it.copy(amountDigits = digits) } else updateForm { it.copy(amountDigits = digits) }
    }

    fun keypadClose() {
        keypadDraft = null
        publishKeypad()
    }

    // ── انتخابگر حساب (`Mr`) ──

    private fun pickerGroups(target: RecurringPickerTarget): List<String> = when (target) {
        RecurringPickerTarget.CATEGORY -> if (_state.value.form?.draft?.type == "expense") listOf("expense") else listOf("income")
        RecurringPickerTarget.FROM, RecurringPickerTarget.TO -> WALLET_GROUPS
        RecurringPickerTarget.SHORTCUT_TO -> ShortcutWriteRules.toGroups(_state.value.shortcutForm?.draft ?: ShortcutWriteRules.newDraft())
        RecurringPickerTarget.SHORTCUT_FROM -> ShortcutWriteRules.FROM_GROUPS
    }

    private fun pickerSelected(target: RecurringPickerTarget): String = when (target) {
        RecurringPickerTarget.CATEGORY -> _state.value.form?.draft?.category
        RecurringPickerTarget.FROM -> _state.value.form?.draft?.fromAccount
        RecurringPickerTarget.TO -> _state.value.form?.draft?.toAccount
        RecurringPickerTarget.SHORTCUT_TO -> _state.value.shortcutForm?.draft?.to
        RecurringPickerTarget.SHORTCUT_FROM -> _state.value.shortcutForm?.draft?.from
    }.orEmpty()

    fun openPicker(target: RecurringPickerTarget) {
        viewModelScope.launch {
            ensureAccounts()
            pickerTarget = target
            pickerQuery = ""
            pickerExpanded = emptyList()
            val groups = AccountPickerRules.groups(pickerGroups(target))
            val selectedId = pickerItems.firstOrNull { it.account.name == pickerSelected(target) }?.account?.id
            pickerGroup = AccountPickerRules.initialGroup(pickerItems, groups, selectedId, groups.firstOrNull()?.id)
            refreshPicker()
        }
    }

    private fun refreshPicker() {
        val target = pickerTarget ?: return
        val groups = AccountPickerRules.groups(pickerGroups(target))
        val group = if (groups.any { it.id == pickerGroup }) pickerGroup else groups.firstOrNull()?.id.orEmpty()
        val view = AccountPickerRules.view(pickerItems, groups, group, pickerQuery, pickerExpanded, null)
        val transfer = _state.value.form?.draft?.type == "transfer"
        val shortcut = _state.value.shortcutForm?.draft ?: ShortcutWriteRules.newDraft()
        val (title, subtitle) = when (target) {
            RecurringPickerTarget.CATEGORY -> "انتخاب سرفصل دسته‌بندی" to "سرفصل مربوط به تراکنش دوره‌ای را انتخاب کنید"
            RecurringPickerTarget.FROM -> (if (transfer) "انتخاب حساب مبدأ" else "انتخاب حساب بانکی یا صندوق") to
                "حساب موردنظر برای پرداخت یا دریافت را انتخاب کنید"
            RecurringPickerTarget.TO -> "انتخاب حساب مقصد انتقال" to "حساب بانکی یا صندوق مقصد را انتخاب کنید"
            RecurringPickerTarget.SHORTCUT_TO -> ShortcutWriteRules.toLabel(shortcut) to null
            RecurringPickerTarget.SHORTCUT_FROM -> ShortcutWriteRules.fromLabel(shortcut) to null
        }
        _state.update { it.copy(picker = pickerUi(view, group, pickerSelected(target), title), pickerSubtitle = subtitle) }
    }

    private fun pickerUi(view: AccountPickerView, group: String, selectedName: String, title: String): AccountPickerUiState {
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
            title = title,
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
        val target = pickerTarget ?: return
        _state.update { it.copy(picker = null, pickerSubtitle = null) }
        pickerTarget = null
        when (target) {
            RecurringPickerTarget.CATEGORY -> updateForm { it.copy(category = name) }
            RecurringPickerTarget.FROM -> updateForm { it.copy(fromAccount = name) }
            RecurringPickerTarget.TO -> updateForm { it.copy(toAccount = name) }
            RecurringPickerTarget.SHORTCUT_TO -> updateShortcut { it.copy(to = name) }
            RecurringPickerTarget.SHORTCUT_FROM -> updateShortcut { it.copy(from = name) }
        }
    }

    fun closePicker() {
        pickerTarget = null
        _state.update { it.copy(picker = null, pickerSubtitle = null) }
    }

    /** نوشتن موفق: بستن لایه، پیام (اگر هست)، خواندن دوباره و شمار نوشتن (صفحه‌های دیگر پیش‌نمایش). */
    private suspend fun afterWrite(message: String?, close: (RecurringUiState) -> RecurringUiState) {
        _state.update { close(it).copy(writeCount = it.writeCount + 1) }
        message?.let(::toast)
        source = getRecurringPage(today())
        render(_state.value)
    }

    private companion object {
        val WALLET_GROUPS = listOf("bank", "cash", "person", "gold", "crypto")
    }


    private fun render(base: RecurringUiState) {
        val src = source ?: run { _state.value = base; return }
        val view = RecurringPageRules.view(src.rules, base.filter, src.today)
        val fa = { n: Int -> Numbers.toPersianDigits(n.toString()) }
        _state.value = base.copy(
            view = view,
            cards = view.cards.map { c ->
                RecurringCardUi(c, (if (c.sign.isEmpty()) "" else c.sign + " ") + money(c.amount), c.bankLogoKey?.let { src.bankLogos[it] })
            },
            expenseText = money(view.monthlyExpense),
            incomeText = money(view.monthlyIncome),
            dueText = if (view.dueCount > 0) fa(view.dueCount) else "",
            filterCounts = listOf(view.allCount, view.expenseCount, view.incomeCount, view.transferCount, view.pausedCount).map(fa),
            shortcuts = ShortcutPageRules.view(src.shortcuts, Numbers.CURRENCY_LABEL, Numbers.separatorFor(numFormat)),
        )
    }
}
