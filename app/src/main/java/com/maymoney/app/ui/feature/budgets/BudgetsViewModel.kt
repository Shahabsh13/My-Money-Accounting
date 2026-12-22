package com.maymoney.app.ui.feature.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.BudgetFormDraft
import com.maymoney.app.domain.model.BudgetPageSource
import com.maymoney.app.domain.model.BudgetSaveResult
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.TransactionTemplate
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.budgets.BudgetPageRules
import com.maymoney.app.domain.usecase.budgets.BudgetWriteRules
import com.maymoney.app.domain.usecase.budgets.EditBudgetUseCase
import com.maymoney.app.domain.usecase.budgets.GetBudgetPageUseCase
import com.maymoney.app.domain.usecase.reports.ReportCalendar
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
 * صفحهٔ «بودجه‌بندی هوشمند» (۵k، `Mq`). داده را با [GetBudgetPageUseCase] از پایگاه دادهٔ Native می‌خواند و نما را با
 * [BudgetPageRules] می‌سازد. [today] امروز تهران (`yyyy/MM/dd`).
 *
 * فاز C (C-6): با [editBudget] دکمه‌های نوشتن وصل‌اند (فقط پایگاه پیش‌نمایش Native، هرگز `kv_store`): «افزودن»/«تعریف سرفصل
 * بودجه» و مداد کارت فرم `Dq` را باز می‌کنند (پیشنهادها، انتخابگر سرفصل با «کل هزینه‌ها»، صفحه‌کلید مبلغ 214، دوره، آستانه،
 * چرخشی، توضیحات، حلقهٔ خطا پس از «ثبت»)، سطل کارت همان قلم را حذف می‌کند (B52)، «مدل ۵۰-۳۰-۲۰» پنجره و «تولید و اعمال خودکار»
 * را دارد و «ثبت هزینه در این سرفصل» قالب فرم ثبت سند را می‌دهد ([requestAddExpense]). پس از هر نوشتن پیام کوتاه WebView و
 * خواندن دوباره. بی [editBudget] (آزمون‌های ۵k) صفحه فقط-خواندنی می‌ماند.
 */
class BudgetsViewModel(
    private val getBudgetPage: GetBudgetPageUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
    private val editBudget: EditBudgetUseCase? = null,
    /** سرفصل‌های انتخابگر درختی (همان `GetPickerAccountsUseCase` فرم ثبت سند). */
    private val pickerAccounts: (suspend () -> List<PickerAccount>)? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(BudgetsUiState())
    val state: StateFlow<BudgetsUiState> = _state.asStateFlow()

    private var source: BudgetPageSource? = null
    private var numFormat: String? = null

    private var draft: BudgetFormDraft? = null
    private var editingPosition: Int? = null
    /** `_bs`: «ثبت» یک‌بار زده شد ⇒ حلقهٔ خطا تا درست شدن فیلد. */
    private var submitted = false
    private var keypadDraft = ""
    private var pickerItems: List<PickerAccount> = emptyList()
    private var pickerKeys: Map<PickerAccount, Int> = emptyMap()
    private var pickerQuery = ""
    private var pickerExpanded: List<LegacyId> = emptyList()

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (باز شدن صفحه از «بیشتر» و پس از هر نوشتن). */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
            source = getBudgetPage(today())
            render(_state.value.copy(loaded = true, themeRaw = theme))
            if (draft != null) renderForm()
        }
    }

    private fun money(value: Long): String = Numbers.formatMoney(value.toDouble(), numFormat)

    private fun fa(value: Any): String = ReportCalendar.fa(value)

    private fun render(base: BudgetsUiState) {
        val src = source ?: run { _state.value = base; return }
        val view = BudgetPageRules.view(src)
        val o = view.overview
        _state.value = base.copy(
            view = view,
            periodText = view.monthName + " " + fa(view.year),
            limitText = money(o.limit),
            spentText = money(o.spent),
            remainingText = money(o.remaining),
            percentText = fa(o.percent) + "٪",
            zeroText = money(0),
            daysText = fa(o.daysLeft) + " روز",
            dailyText = money(o.dailyAllowance) + " / روز",
            countText = fa(view.cards.size) + " مورد",
            cards = view.cards.map { c ->
                BudgetCardUi(
                    card = c,
                    percentText = fa(c.percent) + "٪",
                    limitText = money(c.limit),
                    remainingText = money(c.remaining),
                    spentText = money(c.spent),
                )
            },
        )
    }

    // ── فرم `Dq` ─────────────────────────────────────────────────────────────────────────────────────────────────────

    private fun period() = BudgetPageRules.period(today())

    /** «افزودن» و «تعریف سرفصل بودجه» (`_(null), k(!0)`). */
    fun openAdd() {
        if (editBudget == null) return
        val p = period()
        draft = BudgetWriteRules.newDraft(p.year, p.month)
        editingPosition = null
        submitted = false
        renderForm()
    }

    /** مداد کارت (`_(ne), k(!0)`): فرم ویرایش همان قلم. */
    fun openEdit(position: Int) {
        val edit = editBudget ?: return
        viewModelScope.launch {
            val entry = edit.entryAt(position) ?: return@launch
            val p = period()
            draft = BudgetWriteRules.editDraft(entry, p.year, p.month)
            editingPosition = position
            submitted = false
            renderForm()
        }
    }

    /** × سربرگ فرم یا Back (`s()`). */
    fun closeForm() {
        draft = null
        editingPosition = null
        submitted = false
        keypadDraft = ""
        _state.update { it.copy(form = null, picker = null, keypad = null, specialSelected = false) }
    }

    private fun updateDraft(change: (BudgetFormDraft) -> BudgetFormDraft) {
        val d = draft ?: return
        draft = change(d)
        renderForm()
    }

    fun suggestion(index: Int) {
        val s = BudgetWriteRules.SUGGESTIONS.getOrNull(index) ?: return
        updateDraft { BudgetWriteRules.applySuggestion(it, s) }
    }

    fun setTitle(text: String) = updateDraft { it.copy(title = text) }

    fun setPeriod(value: String) {
        if (value !in BudgetWriteRules.PERIODS) return
        updateDraft { it.copy(period = value) }
    }

    fun setMonth(value: String) = updateDraft { it.copy(periodMonth = value) }

    fun setYear(text: String) = updateDraft { it.copy(periodYear = text) }

    /** نوار آستانه (`min 50, max 95, step 5`). */
    fun setThreshold(value: Long) {
        val step = BudgetWriteRules.THRESHOLD_STEP
        val clamped = value.coerceIn(BudgetWriteRules.MIN_THRESHOLD, BudgetWriteRules.MAX_THRESHOLD)
        val snapped = BudgetWriteRules.MIN_THRESHOLD + ((clamped - BudgetWriteRules.MIN_THRESHOLD + step / 2) / step) * step
        updateDraft { it.copy(alertThresholdPercent = snapped.coerceAtMost(BudgetWriteRules.MAX_THRESHOLD)) }
    }

    fun setRollover(value: Boolean) = updateDraft { it.copy(rollover = value) }

    fun setNotes(text: String) = updateDraft { it.copy(notes = text) }

    /** «ثبت و اعمال بودجه‌بندی» / «ذخیره تغییرات بودجه» (`C`): نامعتبر ⇒ حلقهٔ خطا؛ معتبر ⇒ نوشتن، بستن، پیام و خواندن دوباره. */
    fun submit() {
        val edit = editBudget ?: return
        val d = draft ?: return
        submitted = true
        val position = editingPosition
        viewModelScope.launch {
            when (edit.save(d, position, today())) {
                is BudgetSaveResult.Invalid -> renderForm()
                is BudgetSaveResult.Saved -> {
                    closeForm()
                    toast(if (position != null) "بودجه با موفقیت بروزرسانی شد" else "بودجه‌بندی جدید با موفقیت ثبت شد 🎯")
                    refresh()
                }
                BudgetSaveResult.Missing -> {
                    closeForm()
                    refresh()
                }
            }
        }
    }

    private fun renderForm() {
        val d = draft ?: return
        val accounts = source?.accounts.orEmpty()
        val account = accounts.firstOrNull { it.name == d.category && it.group == "expense" }
        val label = account?.name?.takeIf { it.isNotEmpty() }
            ?: if (d.category == BudgetWriteRules.ALL_EXPENSES) BudgetFormUiState.ALL_EXPENSES_LABEL else d.category?.takeIf { it.isNotEmpty() }
        val monthIndex = ReportCalendar.parseInt(d.periodMonth)
        val form = BudgetFormUiState(
            editing = editingPosition != null,
            suggestions = if (editingPosition == null) BudgetWriteRules.SUGGESTIONS.map { it.title } else emptyList(),
            title = d.title,
            titleInvalid = submitted && d.title.trim().isEmpty(),
            categoryLabel = label,
            categoryPicture = account?.picture?.takeIf { it.isNotEmpty() },
            limitText = AddTransactionFormatter.amount(d.limitDigits, numFormat),
            limitInvalid = submitted && BudgetWriteRules.limitValue(d.limitDigits) <= 0L,
            period = d.period,
            periodLabel = BudgetFormUiState.PERIOD_LABELS[d.period] ?: "",
            month = d.periodMonth,
            monthLabel = if (monthIndex != null && monthIndex in 1..12) BudgetFormUiState.MONTHS[monthIndex - 1] else "",
            year = d.periodYear,
            threshold = d.alertThresholdPercent,
            thresholdText = fa(d.alertThresholdPercent) + "٪",
            thresholdNumber = fa(d.alertThresholdPercent),
            rollover = d.rollover,
            notes = d.notes,
        )
        _state.update { it.copy(form = form, specialSelected = d.category == BudgetWriteRules.ALL_EXPENSES) }
    }

    // ── صفحه‌کلید مبلغ (214) ──────────────────────────────────────────────────────────────────────────────────────────

    /** لمس «سقف مجاز بودجه»: پیش‌نویس = ارقام فعلی فیلد (`activateInput`). */
    fun openKeypad() {
        val d = draft ?: return
        keypadDraft = AmountKeypadRules.normalize(d.limitDigits)
        _state.update { it.copy(keypad = AmountKeypadUiState(1, AmountKeypadRules.display(keypadDraft), Numbers.CURRENCY_LABEL)) }
    }

    fun keypadDigits(value: String) = updateKeypad(AmountKeypadRules.append(keypadDraft, value))

    fun keypadBackspace() = updateKeypad(AmountKeypadRules.backspace(keypadDraft))

    fun keypadClear() = updateKeypad("")

    /** «تأیید»: پیش‌نویس در فیلد سقف (`Ot`) نوشته می‌شود. */
    fun keypadConfirm() {
        if (_state.value.keypad == null) return
        val digits = keypadDraft
        keypadClose()
        updateDraft { it.copy(limitDigits = digits) }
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

    // ── انتخابگر سرفصل (`Mr`، `allowedGroups: ["expense"]`، گزینهٔ ویژهٔ «کل هزینه‌ها») ─────────────────────────────────

    fun openPicker() {
        if (draft == null) return
        keypadClose()
        viewModelScope.launch {
            if (pickerItems.isEmpty()) {
                pickerItems = pickerAccounts?.invoke().orEmpty()
                pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
            }
            pickerQuery = ""
            pickerExpanded = emptyList()
            refreshPicker()
        }
    }

    fun closePicker() = _state.update { it.copy(picker = null) }

    fun pickerSearch(text: String) {
        pickerQuery = text
        refreshPicker()
    }

    /** سرگروه: فقط یکی باز. */
    fun pickerToggle(key: Int) {
        pickerExpanded = AccountPickerRules.toggle(pickerExpanded, pickerItems.getOrNull(key)?.account?.id)
        refreshPicker()
    }

    /** انتخاب سرفصل (`m(W.name), b(!1)`). */
    fun pickerChoose(key: Int) {
        val name = pickerItems.getOrNull(key)?.account?.name ?: return
        closePicker()
        updateDraft { it.copy(category = name) }
    }

    /** «🌐 کل هزینه‌ها (سقف کلی ماهانه)» (`onSelectSpecial`). */
    fun pickerSpecial() {
        closePicker()
        updateDraft { it.copy(category = BudgetWriteRules.ALL_EXPENSES) }
    }

    private fun refreshPicker() {
        val d = draft ?: return
        val groups = AccountPickerRules.groups(listOf("expense"))
        val group = AccountPickerRules.initialGroup(pickerItems, groups, null, "expense")
        val view = AccountPickerRules.view(pickerItems, groups, group, pickerQuery, pickerExpanded, null)
        _state.update { it.copy(picker = pickerUi(view, group, d.category)) }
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
            title = BudgetFormUiState.PICKER_TITLE,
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

    // ── حذف، مدل ۵۰-۳۰-۲۰، «ثبت هزینه در این سرفصل» ────────────────────────────────────────────────────────────────

    /** سطل کارت (`Q(ne.id)`، بی پنجرهٔ تأیید مثل WebView): فقط همان قلم (B52). */
    fun delete(position: Int) {
        val edit = editBudget ?: return
        viewModelScope.launch {
            if (edit.delete(position)) {
                toast("بودجه حذف شد")
                refresh()
            }
        }
    }

    fun openModel() {
        if (editBudget == null) return
        _state.update { it.copy(modelOpen = true) }
    }

    fun closeModel() = _state.update { it.copy(modelOpen = false) }

    /** «تولید و اعمال خودکار» (`he`)؛ درآمد پایه = درآمد ماه جاری صفحه (B58، تصمیم مالک 2026-12-22). */
    fun applyModel() {
        val edit = editBudget ?: return
        val p = period()
        val income = source?.let { BudgetPageRules.monthIncome(it) } ?: 0L
        viewModelScope.launch {
            edit.applyModel(p.year, p.month, today(), income)
            _state.update { it.copy(modelOpen = false) }
            toast("بودجه‌بندی هوشمند بر اساس مدل ۵۰-۳۰-۲۰ با موفقیت اعمال شد ✨")
            refresh()
        }
    }

    /**
     * «ثبت هزینه در این سرفصل» کارت [position]: [onOpen] با قالب فرم ثبت سند (سرفصل، نخستین بانک یا «کارت شتاب») یا null برای
     * «کل هزینه‌ها» (فرم هزینهٔ خالی، `J("expense", null)`).
     */
    fun requestAddExpense(position: Int, onOpen: (TransactionTemplate?) -> Unit) {
        val card = _state.value.cards.firstOrNull { it.card.position == position }?.card ?: return
        onOpen(BudgetWriteRules.expenseTemplate(card.expenseCategory, source?.accounts.orEmpty()))
    }

    private fun toast(text: String) {
        _state.update { it.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(text))) }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}
