package com.maymoney.app.ui.feature.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionTemplate
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDeleteResult
import com.maymoney.app.domain.model.TransactionEditOpen
import com.maymoney.app.domain.model.TransactionEditPrefill
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.transactions.AddTransactionRules
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import com.maymoney.app.domain.usecase.transactions.GetTransactionDateLimitUseCase
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel فرم ثبت سند ساده (مرحلهٔ ۵د، **آزمایشی و فقط پیش‌نمایش debug**): اعتبارسنجی و ساخت سند با همان قواعد
 * WebView ([AddTransactionRules]) و ذخیره فقط در پایگاه دادهٔ Native از طریق [AddTransactionUseCase].
 */
class AddTransactionViewModel(
    private val addTransaction: AddTransactionUseCase,
    private val storedValues: StoredValueRepository,
    /** «امروز» شمسی دستگاه (حد بالای تاریخ سند، مثل `__hesabnoTransactionDateLimit` بدون دورهٔ مالی). */
    private val localToday: () -> JalaliDate,
    /** سرفصل‌های انتخابگر درختی (۵ه-۱، فقط-خواندنی). */
    private val pickerAccounts: GetPickerAccountsUseCase,
    /** حد بالای تاریخ سند (۵ه-۳ب، `__hesabnoTransactionDateLimit`)؛ null یعنی فقط «امروز». */
    private val dateLimit: GetTransactionDateLimitUseCase? = null,
    /** فاز C (C-1): ویرایش و حذف سند موجود؛ null یعنی فرم فقط ثبت سند تازه. */
    private val editTransaction: EditTransactionUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(AddTransactionUiState())
    val state: StateFlow<AddTransactionUiState> = _state.asStateFlow()

    private var accounts: List<Account> = emptyList()
    private var pickerItems: List<PickerAccount> = emptyList()
    private var pickerKeys: Map<PickerAccount, Int> = emptyMap()
    private var pickerGroup: String = "expense"
    private var pickerQuery: String = ""
    private var pickerExpanded: List<LegacyId> = emptyList()
    private var party: Account? = null
    private var wallet: Account? = null
    private var date: JalaliDate = localToday()
    private var limit: JalaliDate = localToday()
    private var amountDigits = ""
    private var feeDigits = ""
    private var numberFormat: String? = null
    private var keypadDraft = ""
    /** سند در حال ویرایش (C-1) و ترتیب آن؛ null یعنی سند تازه. */
    private var editing: Transaction? = null
    private var editPosition = -1
    /** تاریخ خام سند ویرایشی؛ تا کاربر تاریخ را عوض نکرده همان رشته ذخیره می‌شود (`ee` = `f.date`). */
    private var originalDate: String? = null
    private var dateTouched = false

    /**
     * باز کردن فرم برای [type] (income/expense/transfer)؛ با [template] (میانبر خانه، ۵ه-۲) مثل `initialShortcut` در
     * `Vq`: نوع، مبلغ و شرح قالب و حساب‌های `to`/`from` پیش‌پر می‌شوند.
     */
    fun open(type: String, template: TransactionTemplate? = null) {
        val formType = template?.type?.takeIf { it.isNotEmpty() } ?: type
        editing = null
        editPosition = -1
        originalDate = null
        dateTouched = false
        party = null
        wallet = null
        amountDigits = template?.amount?.let { AddTransactionFormatter.digits(it) } ?: ""
        feeDigits = ""
        keypadDraft = ""
        date = localToday()
        limit = date
        _state.value = AddTransactionUiState(
            type = formType,
            title = AddTransactionFormatter.title(formType),
            subtitle = AddTransactionFormatter.subtitle(formType),
            partyLabel = AddTransactionRules.partyLabel(formType),
            walletLabel = AddTransactionRules.walletLabel(formType),
            partyPlaceholder = AddTransactionFormatter.partyPlaceholder(formType),
            feeApplies = AddTransactionRules.feeApplies(formType),
            submitLabel = AddTransactionFormatter.submitLabel(formType),
            description = template?.description.orEmpty(),
        )
        refreshDate()
        viewModelScope.launch {
            val settings = HomeSettings(
                numberFormatRaw = (storedValues.get(HomeSettings.KEY_NUM_FORMAT) ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT))?.rawValue,
            )
            numberFormat = settings.numberFormatRaw
            // تاریخ اولیهٔ فرم = `__hesabnoTransactionDateLimit()` (امروز یا پایان سال مالی فعال اگر زودتر است).
            limit = dateLimit?.invoke(localToday()) ?: localToday()
            date = limit
            refreshDate()
            val themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            accounts = addTransaction.accounts().filter { it.active != false }
            pickerItems = pickerAccounts()
            pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
            if (template != null) {
                party = AddTransactionRules.templateParty(template, pickerItems)
                wallet = AddTransactionRules.templateWallet(template, pickerItems)
            }
            val number = addTransaction.nextDocumentNumber()
            _state.update {
                it.copy(
                    documentBadge = AddTransactionFormatter.documentBadge(number),
                    currency = Numbers.CURRENCY_LABEL,
                    amountText = AddTransactionFormatter.amount(amountDigits, numberFormat),
                    partyName = party?.name,
                    walletName = wallet?.name,
                    themeRaw = themeRaw,
                )
            }
            revalidate()
            // فیلد مبلغ در WebView با باز شدن فرم فوکوس می‌گیرد و صفحه‌کلید مبلغ 214 خودکار باز می‌شود.
            openKeypad(1)
        }
    }

    /**
     * باز کردن صفحه‌کلید مبلغ برای [field] (۱ مبلغ، ۲ کارمزد) با پیش‌نویس = ارقام فعلی فیلد (`activateInput`)؛ ۰ بستن
     * بدون ثبت پیش‌نویس.
     */
    fun openKeypad(field: Int) {
        if (field == 0) {
            keypadClose()
            return
        }
        keypadDraft = AmountKeypadRules.normalize(if (field == 2) feeDigits else amountDigits)
        _state.update { it.copy(keypad = AmountKeypadUiState(field, AmountKeypadRules.display(keypadDraft), it.currency)) }
    }

    /** رقم یا «۰۰»/«۰۰۰» (`appendDigits`). */
    fun keypadDigits(value: String) = updateDraft(AmountKeypadRules.append(keypadDraft, value))

    /** ⌫ (`removeDigit`). */
    fun keypadBackspace() = updateDraft(AmountKeypadRules.backspace(keypadDraft))

    /** C (`setDraft("")`). */
    fun keypadClear() = updateDraft("")

    /** «تأیید»: پیش‌نویس یک‌بار در فیلد نوشته و صفحه‌کلید بسته می‌شود (`confirmAmount`). */
    fun keypadConfirm() {
        val keypad = _state.value.keypad ?: return
        val digits = keypadDraft
        keypadClose()
        if (keypad.field == 2) setFee(digits) else setAmount(digits)
    }

    /** × یا لمس بیرون یا Back: پیش‌نویس دور ریخته می‌شود (`hideKeyboard`). */
    fun keypadClose() {
        keypadDraft = ""
        _state.update { it.copy(keypad = null) }
    }

    private fun updateDraft(draft: String) {
        if (_state.value.keypad == null) return
        keypadDraft = draft
        _state.update { s -> s.copy(keypad = s.keypad?.copy(display = AmountKeypadRules.display(draft))) }
    }

    fun previousDay() {
        date = JalaliDays.shift(date, -1)
        dateTouched = true
        refreshDate()
    }

    fun nextDay() {
        if (date < limit) {
            date = JalaliDays.shift(date, 1)
            dateTouched = true
        }
        refreshDate()
    }

    /** لمس ردیف تاریخ: انتخابگر تقویمی (`Nk` با `maxDate` = حد تاریخ سند). */
    fun openDatePicker() {
        keypadClose()
        _state.update { it.copy(datePicker = DatePickerUiState(date, localToday(), limit)) }
    }

    /** بستن انتخابگر بدون تغییر تاریخ (× یا Back). */
    fun closeDatePicker() {
        _state.update { it.copy(datePicker = null) }
    }

    /** «تأیید تاریخ»: تاریخ در انتظار انتخابگر تاریخ سند می‌شود. */
    fun setDate(value: JalaliDate) {
        date = value
        dateTouched = true
        _state.update { it.copy(datePicker = null) }
        refreshDate()
    }

    fun setAmount(input: String) {
        amountDigits = AddTransactionFormatter.digits(input)
        _state.update { it.copy(amountText = AddTransactionFormatter.amount(amountDigits, numberFormat)) }
        revalidate()
    }

    fun setFee(input: String) {
        feeDigits = AddTransactionFormatter.digits(input)
        _state.update { it.copy(feeText = AddTransactionFormatter.amount(feeDigits, numberFormat)) }
        revalidate()
    }

    fun toggleFee() {
        _state.update { it.copy(feeEnabled = !it.feeEnabled) }
        revalidate()
        // روشن کردن کارمزد در WebView فیلد «مبلغ کارمزد» را فوکوس می‌کند و صفحه‌کلید مبلغ برای آن باز می‌شود.
        if (_state.value.feeEnabled) openKeypad(2) else if (_state.value.keypad?.field == 2) keypadClose()
    }

    fun setDescription(text: String) {
        _state.update { it.copy(description = text) }
    }

    /**
     * ۱ ردیف اول، ۲ ردیف دوم، ۰ بستن. مثل باز شدن `Mr`: گروه حساب انتخاب‌شده (وگرنه اولین زبانه)، والد آن باز،
     * جست‌وجوی خالی؛ در انتقال حساب ردیف دیگر کنار گذاشته می‌شود (`excludeId`).
     */
    fun openPicker(which: Int) {
        if (which == 0) {
            _state.update { it.copy(picker = 0, pickerState = null) }
            return
        }
        keypadClose()
        val groups = AccountPickerRules.groups(allowedGroups(which))
        val selected = selectedId(which)
        pickerGroup = AccountPickerRules.initialGroup(pickerItems, groups, selected)
        pickerExpanded = AccountPickerRules.initialExpanded(pickerItems, selected)
        pickerQuery = ""
        _state.update { it.copy(picker = which) }
        refreshPicker()
    }

    /** لمس زبانهٔ گروه: گروه عوض و جست‌وجو و سرگروه‌های باز پاک می‌شوند. */
    fun pickerTab(groupId: String) {
        pickerGroup = groupId
        pickerExpanded = emptyList()
        pickerQuery = ""
        refreshPicker()
    }

    fun pickerSearch(text: String) {
        pickerQuery = text
        refreshPicker()
    }

    /** لمس سرگروه (یا فلش آن): باز/بسته شدن، فقط یکی باز. */
    fun pickerToggle(key: Int) {
        pickerExpanded = AccountPickerRules.toggle(pickerExpanded, pickerItems.getOrNull(key)?.account?.id)
        refreshPicker()
    }

    /** انتخاب حساب با [key] (جای آن در فهرست انتخابگر) و بستن انتخابگر. */
    fun choose(key: Int) {
        val account = pickerItems.getOrNull(key)?.account
        when (_state.value.picker) {
            1 -> party = account
            2 -> wallet = account
        }
        _state.update { it.copy(picker = 0, pickerState = null, partyName = party?.name, walletName = wallet?.name) }
        revalidate()
    }

    private fun allowedGroups(which: Int): List<String> =
        if (which == 1) AddTransactionRules.partyGroups(_state.value.type) else AddTransactionRules.walletGroups

    private fun selectedId(which: Int): LegacyId? = if (which == 1) party?.id else wallet?.id

    private fun excludeId(which: Int): LegacyId? = if (_state.value.type != "transfer") null else if (which == 1) wallet?.id else party?.id

    private fun refreshPicker() {
        val which = _state.value.picker
        if (which == 0) return
        val view = AccountPickerRules.view(
            pickerItems, AccountPickerRules.groups(allowedGroups(which)), pickerGroup, pickerQuery, pickerExpanded, excludeId(which),
        )
        val title = if (which == 1) _state.value.partyLabel else _state.value.walletLabel
        _state.update { it.copy(pickerState = pickerUi(view, title, selectedId(which))) }
    }

    private fun pickerUi(view: AccountPickerView, title: String, selected: LegacyId?): AccountPickerUiState {
        fun item(p: PickerAccount) = PickerItemUi(
            key = pickerKeys[p] ?: -1,
            name = p.account.name.orEmpty(),
            picture = p.account.picture.orEmpty(),
            description = p.description,
            selected = selected != null && p.account.id == selected,
            pinned = p.account.pinned == true,
            bankBackground = p.bankLogo?.background,
            bankLogo = p.bankLogo?.image,
        )
        return AccountPickerUiState(
            title = title,
            tabs = view.groups.map { PickerTabUi(it.id, it.label, it.iconName, it.id == pickerGroup) },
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

    /**
     * لمس ردیف سند (خانه، گزارش‌ها) یا «ویرایش» (فاز C، C-1): قفل اسناد مرتبط 201 ⇒ [onLocked] با پنجره؛ سند ساده ⇒ فرم ویرایش
     * با مقدارهای همان سند آماده و سپس [onOpened]؛ سندی که فرم Native هنوز ندارد (اصلاحی، وابسته، مرکب، چک) ⇒ [onUnsupported].
     */
    fun requestEdit(
        position: Int,
        onOpened: () -> Unit,
        /** پنجره و مقدار خام `hesabno:theme` برای رنگ آن. */
        onLocked: (LinkedDocumentNotice, String?) -> Unit,
        onUnsupported: (String) -> Unit = {},
    ) {
        val edit = editTransaction ?: return
        viewModelScope.launch {
            when (val r = edit.open(position)) {
                is TransactionEditOpen.Editable -> {
                    // C-2 (گام دامنه/داده): فرم Native هنوز حالت سند اصلاحی و مرکب را نمی‌کشد؛ تا رابط آن‌ها مثل پیش نشان داده نمی‌شوند.
                    if (r.transaction.isReversal == true) return@launch onUnsupported("reversal")
                    if (r.prefill.compound) return@launch onUnsupported("compound")
                    prepareEdit(position, r.transaction, r.prefill)
                    onOpened()
                    // فیلد مبلغ `autoFocus` دارد؛ صفحه‌کلید مبلغ 214 در ویرایش هم باز می‌شود.
                    openKeypad(1)
                }
                is TransactionEditOpen.Locked -> onLocked(r.notice, storedValues.get(HomeSettings.KEY_THEME)?.rawValue)
                is TransactionEditOpen.Unsupported -> onUnsupported(r.kind)
                TransactionEditOpen.Missing -> Unit
            }
        }
    }

    private suspend fun prepareEdit(position: Int, t: Transaction, p: TransactionEditPrefill) {
        val type = p.type
        editing = t
        editPosition = position
        party = p.party
        wallet = p.wallet
        amountDigits = p.amount?.let { AddTransactionFormatter.digits(it.toString()) } ?: ""
        feeDigits = p.feeAmount?.let { AddTransactionFormatter.digits(it.toString()) } ?: ""
        keypadDraft = ""
        originalDate = p.date
        dateTouched = false
        numberFormat = (storedValues.get(HomeSettings.KEY_NUM_FORMAT) ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT))?.rawValue
        val themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
        limit = dateLimit?.invoke(localToday()) ?: localToday()
        // `C(f.date || __hesabnoTransactionDateLimit())`.
        date = p.date?.let { JalaliCalendar.parse(it) } ?: limit
        accounts = addTransaction.accounts().filter { it.active != false }
        pickerItems = pickerAccounts()
        pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
        val key = Numbers.toPersianDigits(LinkedDocumentRules.truthyText(p.documentKey).orEmpty())
        _state.value = AddTransactionUiState(
            type = type,
            title = "ویرایش " + AddTransactionFormatter.title(type),
            subtitle = "ویرایش مشخصات و اقلام سند حسابداری شماره $key",
            documentBadge = "سند #$key",
            partyLabel = AddTransactionRules.partyLabel(type),
            walletLabel = AddTransactionRules.walletLabel(type),
            partyPlaceholder = AddTransactionFormatter.partyPlaceholder(type),
            feeApplies = AddTransactionRules.feeApplies(type),
            feeEnabled = p.feeEnabled,
            feeText = AddTransactionFormatter.amount(feeDigits, numberFormat),
            submitLabel = "ذخیره تغییرات سند #$key ✓",
            description = p.description,
            currency = Numbers.CURRENCY_LABEL,
            amountText = AddTransactionFormatter.amount(amountDigits, numberFormat),
            partyName = party?.name,
            walletName = wallet?.name,
            themeRaw = themeRaw,
            editing = true,
        )
        refreshDate()
        revalidate()
    }

    /** سطل زبالهٔ سربرگ فرم ویرایش: پنجرهٔ وسط‌صفحهٔ تأیید حذف. */
    fun openDeleteConfirm() {
        val t = editing ?: return
        keypadClose()
        val key = Numbers.toPersianDigits(LinkedDocumentRules.truthyText(LinkedDocumentRules.documentNumber(t)).orEmpty())
        val subtitle = t.title?.takeIf { it.isNotEmpty() } ?: t.category?.takeIf { it.isNotEmpty() } ?: "تراکنش"
        _state.update { it.copy(deleteConfirm = TransactionDeleteConfirmUi("حذف سند شماره #$key", subtitle)) }
    }

    /** «بازگشت به فرم»، ×، یا لمس پس‌زمینه: فقط پنجره بسته می‌شود. */
    fun closeDeleteConfirm() {
        _state.update { it.copy(deleteConfirm = null) }
    }

    /** «بله، حذف شود»: حذف فقط از پایگاه دادهٔ Native؛ سند پیوست‌دار فقط پنجرهٔ قفل 201 را نشان می‌دهد. */
    fun confirmDelete() {
        val edit = editTransaction ?: return
        if (editing == null || _state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val undo = runCatching { edit.snapshot(editPosition) }.getOrNull()
            val result = runCatching { edit.delete(editPosition) }
            _state.update { s ->
                result.fold(
                    onSuccess = { r ->
                        when (r) {
                            // `oe`: `Pe(\`سند شماره #${te(Le)} حذف شد 🗑️\`)` با «برگرداندن» (`__hesabnoUndoTransaction`).
                            is TransactionDeleteResult.Deleted -> s.copy(
                                deleteConfirm = null, deleted = true, busy = false,
                                toast = TransactionToastUi(
                                    TransactionToastUi.nextId(),
                                    TransactionToastUi.clean("سند شماره #" + Numbers.toPersianDigits(LinkedDocumentRules.truthyText(r.documentKey).orEmpty()) + " حذف شد 🗑️"),
                                    undo,
                                ),
                            )
                            TransactionDeleteResult.Missing -> s.copy(deleteConfirm = null, deleted = true, busy = false)
                            is TransactionDeleteResult.Locked -> s.copy(deleteConfirm = null, notice = r.notice, busy = false)
                        }
                    },
                    onFailure = { e -> s.copy(deleteConfirm = null, errors = listOf(e.message ?: e::class.java.simpleName), busy = false) },
                )
            }
        }
    }

    /** میزبان پیام کوتاه را برداشت. */
    fun consumeToast() {
        _state.update { it.copy(toast = null) }
    }

    /**
     * متن `Pe` پس از ذخیره: سند تازه (`Fe`) «سند شماره #N با موفقیت ثبت شد ✓»؛ ویرایش (`Y`) «سند شماره #N با موفقیت ویرایش شد ✓» یا برای
     * اصلاحیه «سند اصلاحیه #N برای سند #M با موفقیت ثبت شد ✓» (`te` = ارقام فارسی).
     */
    private fun savedText(t: Transaction, edited: Boolean): String {
        val key = Numbers.toPersianDigits(LinkedDocumentRules.truthyText(LinkedDocumentRules.documentNumber(t)).orEmpty())
        return when {
            !edited -> "سند شماره #$key با موفقیت ثبت شد ✓"
            t.isReversal == true -> "سند اصلاحیه #$key برای سند #" + Numbers.toPersianDigits(LinkedDocumentRules.truthyText(t.reversalOfDocNumber).orEmpty()) + " با موفقیت ثبت شد ✓"
            else -> "سند شماره #$key با موفقیت ویرایش شد ✓"
        }
    }

    /** «متوجه شدم» یا لمس پس‌زمینهٔ پنجرهٔ قفل. */
    fun closeNotice() {
        _state.update { it.copy(notice = null) }
    }

    /** «ثبت»: با خطا فقط فهرست خطاها را نشان می‌دهد؛ بی‌خطا سند را فقط در پایگاه دادهٔ Native می‌نویسد. */
    fun submit() {
        if (_state.value.busy) return
        _state.update { it.copy(showErrors = true, busy = true) }
        viewModelScope.launch {
            val original = editing
            val edit = editTransaction
            val result = runCatching {
                if (original != null && edit != null) {
                    edit.update(editPosition, original, draft(), localToday().toStorageString())
                } else {
                    addTransaction.submit(draft(), localToday().toStorageString())
                }
            }
            _state.update { s ->
                result.fold(
                    onSuccess = { r ->
                        when (r) {
                            is AddTransactionResult.Saved -> s.copy(
                                saved = true, busy = false, errors = emptyList(),
                                toast = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(savedText(r.transaction, original != null))),
                            )
                            is AddTransactionResult.Invalid -> s.copy(errors = r.errors.map { it.message }, fieldErrors = fieldErrorsFor(r.errors), busy = false)
                        }
                    },
                    onFailure = { e -> s.copy(errors = listOf(e.message ?: e::class.java.simpleName), busy = false) },
                )
            }
            // مثل `Bt` در 067: نخستین خطای دارای `refId` فوکوس می‌گیرد؛ فیلد مبلغ (و کارمزد) با فوکوس صفحه‌کلید مبلغ (214) را باز می‌کند.
            val invalid = result.getOrNull() as? AddTransactionResult.Invalid
            when (invalid?.errors?.firstOrNull()?.field) {
                "amount" -> openKeypad(1)
                "fee" -> openKeypad(2)
            }
        }
    }

    private fun fieldErrorsFor(errors: List<com.maymoney.app.domain.model.TransactionDraftError>): Map<String, String> =
        _state.value.let { AddTransactionFormatter.inlineErrors(errors, it.partyLabel, it.walletLabel, it.partyName) }

    private fun draft() = TransactionDraft(
        type = _state.value.type,
        // سند ویرایشی: تا تاریخ دست نخورده همان رشتهٔ ذخیره‌شده (مثل `ee` = `f.date`؛ حتی `1405/1/7`).
        date = originalDate?.takeIf { editing != null && !dateTouched && it.contains('/') } ?: date.toStorageString(),
        amount = amountDigits.toLongOrNull() ?: 0,
        party = party,
        wallet = wallet,
        description = _state.value.description,
        feeEnabled = _state.value.feeEnabled,
        feeAmount = feeDigits.toLongOrNull() ?: 0,
    )

    private fun revalidate() {
        val errors = AddTransactionRules.validate(draft(), accounts)
        _state.update { it.copy(errors = errors.map { e -> e.message }, fieldErrors = fieldErrorsFor(errors)) }
    }

    private fun refreshDate() {
        val today = localToday()
        _state.update {
            it.copy(
                dateRaw = date.toStorageString(),
                dateLabel = AddTransactionFormatter.dateLabel(date, today),
                canGoNext = date < limit,
            )
        }
    }
}
