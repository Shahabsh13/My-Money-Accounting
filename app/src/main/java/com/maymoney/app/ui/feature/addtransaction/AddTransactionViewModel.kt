package com.maymoney.app.ui.feature.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.AccountPinOutcome
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.usecase.accounts.AccountWriteRules
import com.maymoney.app.domain.usecase.accounts.EditAccountsUseCase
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
import com.maymoney.app.domain.model.CompoundLegDraft
import com.maymoney.app.domain.model.RefundContext
import com.maymoney.app.domain.model.RefundSaveResult
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.transactions.AttachmentRules
import com.maymoney.app.domain.usecase.transactions.CompoundDocumentRules
import com.maymoney.app.domain.usecase.transactions.CheckFormRules
import com.maymoney.app.domain.model.CheckDraft
import com.maymoney.app.domain.usecase.transactions.CorrectionDocumentUseCase
import com.maymoney.app.domain.usecase.transactions.TransactionMoreOptionsRules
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
    /** فاز C (C-2): «اصلاحی / برگشت وجه»؛ null یعنی دکمه کاری نمی‌کند. */
    private val correctionDocument: CorrectionDocumentUseCase? = null,
    /** فاز C (C-2): فهرست پروژه‌ها/اعضای «گزینه‌ها و امکانات بیشتر». */
    private val projectFamily: ProjectFamilyPageRepository? = null,
    /** فاز C (C-3): سنجاق و «افزودن …» انتخابگر حساب (`_e`/`Oe`)؛ null یعنی دکمه‌ها فقط ظاهرند. */
    private val editAccounts: EditAccountsUseCase? = null,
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

    /** B178: ساعت پیامک بانکی فرم باز شده از اعلان پیامک (null ⇒ لحظهٔ ثبت). */
    private var templateTime: String? = null

    // فاز C (C-2): سند مرکب، گزینه‌های بیشتر، پیوست و سند اصلاحی/برگشت وجه.
    private var compound = false
    private var sources: List<CompoundLegDraft> = listOf(CompoundLegDraft("src-1", null, 0))
    private var destinations: List<CompoundLegDraft> = listOf(CompoundLegDraft("dst-1", null, 0))
    private var legSource = true
    private var legIndex = 0
    private var legCounter = 0L
    /** پیوست پیش‌نویس: null بی‌تغییر، "" حذف، data URL تازه. */
    private var attachmentValue: String? = null
    private var correctionTemplate: Transaction? = null
    /** ترتیب سند اصلاحی موجود (ویرایش)؛ null یعنی سند اصلاحی تازه از دکمهٔ کارت. */
    private var correctionPosition: Int? = null
    private var correctionContext: RefundContext? = null
    private var refundMode = false
    private var refundDigits = ""
    private var refundDescription = ""
    private var refundError: String? = null
    private var attachmentLabel = ""
    private var attachmentPreview: String? = null

    // فاز C (C-4b): روش «چک صیادی» (`_`، `ze`، `Oe`، `pe`، `se`، `X`، `Se`).
    private var method = "normal"
    private var checkNumber = ""
    private var sayadiId = ""
    private var dueDate: JalaliDate? = null
    private var issuerBank = ""
    private var checkBank: Account? = null
    private var checkStatus = CheckFormRules.IN_PROGRESS

    /** قاعدهٔ فشرده‌سازی «انتخاب تصویر» برای میزبان ([AttachmentImageReader]). */
    val attachmentPolicy = AttachmentImagePolicy(AttachmentRules::shouldCompress, AttachmentRules::scaledSize, AttachmentRules.QUALITY)

    private fun money(value: Long): String = Numbers.formatMoney(value.toDouble(), numberFormat)

    /** وضعیت تازهٔ بخش‌های C-2 برای فرم تازه یا ویرایش. */
    private fun resetExtras() {
        compound = false
        sources = listOf(CompoundLegDraft("src-1", null, 0))
        destinations = listOf(CompoundLegDraft("dst-1", null, 0))
        attachmentValue = null
        attachmentLabel = ""
        attachmentPreview = null
        correctionTemplate = null
        correctionPosition = null
        correctionContext = null
        refundMode = false
        refundDigits = ""
        refundDescription = ""
        refundError = null
        legSource = true
        legIndex = 0
        method = "normal"
        checkNumber = ""
        sayadiId = ""
        dueDate = null
        issuerBank = ""
        checkBank = null
        checkStatus = CheckFormRules.IN_PROGRESS
    }

    /** فرم «ثبت سند اصلاحی» (`f.isReversal`): فیلدها جز تاریخ قفل‌اند (حالت «اصلاح سند») یا پنهان (حالت «برگشت وجه»). */
    private fun formLocked(): Boolean = _state.value.correction != null

    /** `hesabno:always_show_more_tx_options` در Native: کلید خود Native، وگرنه مقدار مهاجرت‌شدهٔ WebView (فقط خواندن). */
    private suspend fun alwaysOpenStored(): Boolean = TransactionMoreOptionsRules.alwaysOpen(
        (storedValues.get(NATIVE_ALWAYS_OPEN_KEY) ?: storedValues.get(TransactionMoreOptionsRules.ALWAYS_OPEN_KEY))?.rawValue,
    )

    private suspend fun loadOptions(project: String, member: String) {
        val open = alwaysOpenStored()
        val repo = projectFamily
        val projects = repo?.let { TransactionMoreOptionsRules.projects(it.getProjects()) }.orEmpty()
        val members = repo?.let { TransactionMoreOptionsRules.familyMembers(it.getFamilyMembers(), it.getLegacyFamilyMembers()) }.orEmpty()
        _state.update { it.copy(more = MoreOptionsUi(open = open, alwaysOpen = open, project = project, member = member, projects = projects, members = members)) }
    }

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
        templateTime = template?.time?.takeIf { it.isNotEmpty() }
        party = null
        wallet = null
        amountDigits = template?.amount?.let { AddTransactionFormatter.digits(it) } ?: ""
        feeDigits = ""
        keypadDraft = ""
        resetExtras()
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
            compoundLabel = AddTransactionFormatter.compoundLabel(formType),
        )
        refreshDate()
        refreshAttachment()
        viewModelScope.launch {
            loadOptions(template?.project.orEmpty(), template?.familyMember.orEmpty())
            val settings = HomeSettings(
                numberFormatRaw = HomeSettings.numberFormat(storedValues),
            )
            numberFormat = settings.numberFormatRaw
            // تاریخ اولیهٔ فرم = `__hesabnoTransactionDateLimit()` (امروز یا پایان سال مالی فعال اگر زودتر است).
            limit = dateLimit?.invoke(localToday()) ?: localToday()
            // B178: فرم از اعلان پیامک بانکی ⇒ تاریخ پیامک (دیرتر از حد تاریخ سند ⇒ همان حد).
            date = template?.date?.let { JalaliCalendar.parse(it) }?.takeIf { it <= limit } ?: limit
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
                    partyPicture = party?.picture,
                    walletPicture = wallet?.picture,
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
        if (field != 4 && formLocked()) return
        keypadDraft = AmountKeypadRules.normalize(
            when (field) {
                2 -> feeDigits
                3 -> legs(legSource).getOrNull(legIndex)?.amount?.takeIf { it > 0 }?.toString().orEmpty()
                4 -> refundDigits
                else -> amountDigits
            },
        )
        _state.update { it.copy(keypad = AmountKeypadUiState(field, AmountKeypadRules.display(keypadDraft, numberFormat), it.currency)) }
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
        when (keypad.field) {
            2 -> setFee(digits)
            3 -> setLegAmount(legSource, legIndex, digits)
            4 -> setRefundAmount(digits)
            else -> setAmount(digits)
        }
    }

    /** × یا لمس بیرون یا Back: پیش‌نویس دور ریخته می‌شود (`hideKeyboard`). */
    fun keypadClose() {
        keypadDraft = ""
        _state.update { it.copy(keypad = null) }
    }

    private fun updateDraft(draft: String) {
        if (_state.value.keypad == null) return
        keypadDraft = draft
        _state.update { s -> s.copy(keypad = s.keypad?.copy(display = AmountKeypadRules.display(draft, numberFormat))) }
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
        if (_state.value.datePicker?.due == true) {
            dueDate = value
            _state.update { it.copy(datePicker = null) }
            refreshCheck()
            revalidate()
            return
        }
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
        if (formLocked()) return
        _state.update { it.copy(feeEnabled = !it.feeEnabled) }
        revalidate()
        // روشن کردن کارمزد در WebView فیلد «مبلغ کارمزد» را فوکوس می‌کند و صفحه‌کلید مبلغ برای آن باز می‌شود.
        if (_state.value.feeEnabled) openKeypad(2) else if (_state.value.keypad?.field == 2) keypadClose()
    }

    fun setDescription(text: String) {
        if (formLocked()) return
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
        if (formLocked()) return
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
            3 -> updateLeg(legSource, legIndex) { it.copy(account = account) }
            4 -> checkBank = account
        }
        _state.update { it.copy(picker = 0, pickerState = null, partyName = party?.name, walletName = wallet?.name, partyPicture = party?.picture, walletPicture = wallet?.picture) }
        refreshCheck()
        revalidate()
    }

    // ── فاز C (C-3): سنجاق و «افزودن …» در انتخابگر حساب ─────────────────────────────────────────────────────────

    /** انتخابگر با کنش‌های نوشتن (سنجاق و «افزودن …») کار می‌کند. */
    val pickerWritable: Boolean get() = editAccounts != null

    /**
     * سنجاق/برداشتن سنجاق ردیف [key] (`_e`): سقف ۱۵ ⇒ فقط پیام؛ وگرنه فقط همان قلم (B71) و پیام کوتاه، و انتخابگر با همان
     * زبانه/جست‌وجو/سرگروه باز تازه می‌شود.
     */
    fun pickerPin(key: Int) {
        val use = editAccounts ?: return
        val account = pickerItems.getOrNull(key)?.account ?: return
        viewModelScope.launch {
            val text = when (use.togglePin(account.position)) {
                AccountPinOutcome.LIMIT -> AccountWriteRules.PICKER_PIN_LIMIT_TOAST
                AccountPinOutcome.UNPINNED -> AccountWriteRules.PICKER_UNPIN_TOAST
                AccountPinOutcome.PINNED -> AccountWriteRules.PICKER_PIN_TOAST
            }
            reloadPickerItems()
            refreshPicker()
            _state.update { it.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), text)) }
        }
    }

    /**
     * «افزودن …» / «ایجاد اولین حساب تفصیلی» (`H(parent)` در `Mr`): [open] فرم `wk` را با گروه زبانهٔ فعلی و جای سرگروه
     * [parentKey] (فقط در گروه درختی؛ وگرنه سطح اول) باز می‌کند.
     */
    fun pickerAdd(parentKey: Int?, open: (groupId: String, parentPosition: Int?) -> Unit) {
        if (editAccounts == null || _state.value.picker == 0) return
        val parent = if (AccountWriteRules.isHierarchical(pickerGroup)) parentKey?.let { pickerItems.getOrNull(it)?.account?.position } else null
        open(pickerGroup, parent)
    }

    /**
     * پس از ذخیرهٔ فرم انتخابگر (`ke` → `Oe`): فهرست تازه، سرگروه رکورد باز، زبانهٔ گروه رکورد، جست‌وجوی پاک و پیام
     * «حساب «…» با موفقیت ثبت شد ✨».
     */
    fun pickerAccountSaved(record: AccountRecord) {
        viewModelScope.launch {
            reloadPickerItems()
            record.parentId?.let { parent -> if (parent !in pickerExpanded) pickerExpanded = pickerExpanded + parent }
            record.group?.let { pickerGroup = it }
            pickerQuery = ""
            refreshPicker()
            _state.update { it.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), AccountWriteRules.pickerSavedToast(record.name))) }
        }
    }

    private suspend fun reloadPickerItems() {
        pickerItems = pickerAccounts()
        pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
    }

    private fun allowedGroups(which: Int): List<String> = when (which) {
        1 -> AddTransactionRules.partyGroups(_state.value.type)
        3 -> if (legSource) CompoundDocumentRules.sourceGroups(_state.value.type) else CompoundDocumentRules.destinationGroups(_state.value.type)
        4 -> CHECK_BANK_GROUPS
        else -> AddTransactionRules.walletGroups
    }

    private fun selectedId(which: Int): LegacyId? = when (which) {
        1 -> party?.id
        3 -> legs(legSource).getOrNull(legIndex)?.account?.id
        4 -> checkBank?.id
        else -> wallet?.id
    }

    private fun excludeId(which: Int): LegacyId? =
        if (which >= 3 || _state.value.type != "transfer") null else if (which == 1) wallet?.id else party?.id

    private fun refreshPicker() {
        val which = _state.value.picker
        if (which == 0) return
        val view = AccountPickerRules.view(
            pickerItems, AccountPickerRules.groups(allowedGroups(which)), pickerGroup, pickerQuery, pickerExpanded, excludeId(which),
        )
        val title = when (which) {
            1 -> _state.value.partyLabel
            3 -> CompoundDocumentRules.pickerTitle(_state.value.type, legSource, legIndex)
            4 -> CHECK_BANK_TITLE
            else -> _state.value.walletLabel
        }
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
     * لمس ردیف سند (خانه، گزارش‌ها) یا «ویرایش» (فاز C، C-1): قفل اسناد مرتبط 201 ⇒ [onLocked] با پنجره؛ سند ساده، مرکب یا اصلاحی
     * (C-2) ⇒ فرم ویرایش با مقدارهای همان سند آماده و سپس [onOpened]؛ سندی که فرم Native هنوز ندارد (رسید برگشت وجه که پنجرهٔ 132 دارد،
     * چک، وابسته) ⇒ [onUnsupported].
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
                    val context = if (r.transaction.isReversal == true) correctionDocument?.contextFor(r.transaction) else null
                    prepareEdit(position, r.transaction, r.prefill, context, existing = true)
                    onOpened()
                    // فیلد مبلغ `autoFocus` دارد؛ صفحه‌کلید مبلغ 214 در ویرایش هم باز می‌شود (جز فرم اصلاحی که فیلدهایش قفل‌اند).
                    if (!r.prefill.compound) openKeypad(1)
                }
                is TransactionEditOpen.Locked -> onLocked(r.notice, storedValues.get(HomeSettings.KEY_THEME)?.rawValue)
                is TransactionEditOpen.Unsupported -> onUnsupported(r.kind)
                TransactionEditOpen.Missing -> Unit
            }
        }
    }

    /**
     * دکمهٔ «اصلاحی» / «اصلاحی / برگشت وجه» کارت سند [position] (`Te`): فرم «ثبت سند اصلاحی» با قالب خنثی‌کننده و زبانه‌های
     * «اصلاح سند / برگشت وجه» (133، B61/B62).
     */
    fun requestCorrection(position: Int, onOpened: () -> Unit) {
        val use = correctionDocument ?: return
        viewModelScope.launch {
            val open = use.open(position, localToday().toStorageString()) ?: return@launch
            prepareEdit(-1, open.template, open.prefill, open.context, existing = false)
            onOpened()
        }
    }

    private suspend fun prepareEdit(position: Int, t: Transaction, p: TransactionEditPrefill, context: RefundContext?, existing: Boolean) {
        val type = p.type
        resetExtras()
        editing = t
        editPosition = position
        party = p.party
        wallet = p.wallet
        amountDigits = p.amount?.let { AddTransactionFormatter.digits(it.toString()) } ?: ""
        feeDigits = p.feeAmount?.let { AddTransactionFormatter.digits(it.toString()) } ?: ""
        keypadDraft = ""
        originalDate = p.date
        dateTouched = false
        compound = p.compound
        if (p.compound) {
            sources = p.sources.ifEmpty { listOf(CompoundLegDraft("src-1", null, 0)) }
            destinations = p.destinations.ifEmpty { listOf(CompoundLegDraft("dst-1", null, 0)) }
        }
        val reversal = t.isReversal == true
        if (reversal) {
            correctionTemplate = t
            correctionPosition = if (existing) position else null
            correctionContext = context
            refundMode = context?.startInRefund == true
        }
        attachmentValue = null
        val (preview, label) = AttachmentRules.formAttachment(p.attachment, editTransaction?.resolveAttachment(p.attachment))
        attachmentPreview = preview
        attachmentLabel = label
        numberFormat = HomeSettings.numberFormat(storedValues)
        val themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
        limit = dateLimit?.invoke(localToday()) ?: localToday()
        // `C(f.date || __hesabnoTransactionDateLimit())`.
        date = p.date?.let { JalaliCalendar.parse(it) } ?: limit
        accounts = addTransaction.accounts().filter { it.active != false }
        pickerItems = pickerAccounts()
        pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
        val key = Numbers.toPersianDigits(LinkedDocumentRules.truthyText(p.documentKey).orEmpty())
        val reversalOf = Numbers.toPersianDigits(LinkedDocumentRules.truthyText(t.reversalOfDocNumber).orEmpty())
        _state.value = AddTransactionUiState(
            type = type,
            title = if (reversal) "ثبت سند اصلاحی" else "ویرایش " + AddTransactionFormatter.title(type),
            subtitle = if (reversal) "اصلاح و خنثی‌سازی اقلام سند حسابداری شماره $reversalOf" else "ویرایش مشخصات و اقلام سند حسابداری شماره $key",
            documentBadge = "سند #$key",
            partyLabel = AddTransactionRules.partyLabel(type),
            walletLabel = AddTransactionRules.walletLabel(type),
            partyPlaceholder = AddTransactionFormatter.partyPlaceholder(type),
            feeApplies = AddTransactionRules.feeApplies(type),
            feeEnabled = p.feeEnabled,
            feeText = AddTransactionFormatter.amount(feeDigits, numberFormat),
            submitLabel = if (reversal) "ثبت نهایی سند اصلاحیه #$reversalOf ✓" else "ذخیره تغییرات سند #$key ✓",
            description = p.description,
            currency = Numbers.CURRENCY_LABEL,
            amountText = AddTransactionFormatter.amount(amountDigits, numberFormat),
            partyName = party?.name,
            walletName = wallet?.name,
            partyPicture = party?.picture,
            walletPicture = wallet?.picture,
            themeRaw = themeRaw,
            editing = true,
            compoundLabel = AddTransactionFormatter.compoundLabel(type),
            compoundOn = p.compound,
            modeLocked = !reversal,
            // C-4b: فرم ویرایش سند غیراصلاحی زبانهٔ روش مقابل («چک صیادی») را قفل می‌کند.
            methodLocked = !reversal,
        )
        loadOptions(p.project, p.familyMember)
        refreshDate()
        refreshAttachment()
        refreshCorrection()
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

    /**
     * B177: حساب ردیف دوم فرم (برای سند درآمد/هزینه همان حساب بانکی) تا پس از ثبت سند از پیامک، بانک ⇒ حساب به خاطر سپرده شود.
     */
    fun walletAccount(): com.maymoney.app.domain.model.Account? = wallet

    /** «ثبت»: با خطا فقط فهرست خطاها را نشان می‌دهد؛ بی‌خطا سند را فقط در پایگاه دادهٔ Native می‌نویسد. */
    fun submit() {
        if (_state.value.busy || refundMode) return
        _state.update { it.copy(showErrors = true, busy = true) }
        viewModelScope.launch {
            val original = editing
            val edit = editTransaction
            val template = correctionTemplate
            val correction = correctionDocument
            val today = localToday().toStorageString()
            val more = _state.value.more
            val shortcutName = if (more.shortcutOn) more.shortcutName else null
            val draft = draft()
            val result = runCatching {
                when {
                    template != null && correction != null -> correction.saveCorrection(template, correctionPosition, draft, today, ::money)
                    original != null && edit != null -> edit.update(editPosition, original, draft, today, ::money)
                    else -> addTransaction.submit(draft, today, ::money, shortcutName)
                }
            }
            // ویرایش و سند اصلاحی هم میانبر می‌سازند (`R && c(...)` پس از `m(Xs)`).
            val saved = result.getOrNull() as? AddTransactionResult.Saved
            val shortcut = when {
                saved == null || shortcutName == null -> false
                original != null -> runCatching { addTransaction.createShortcut(draft, shortcutName, saved.transaction.title.orEmpty()) }.getOrDefault(false)
                else -> saved.shortcutSaved
            }
            _state.update { s ->
                result.fold(
                    onSuccess = { r ->
                        when (r) {
                            is AddTransactionResult.Saved -> s.copy(
                                saved = true, busy = false, errors = emptyList(),
                                // `onCreateShortcut` پس از ثبت سند `Pe` خودش را صدا می‌زند؛ پیام میانبر آخرین پیام است.
                                toast = TransactionToastUi(
                                    TransactionToastUi.nextId(),
                                    TransactionToastUi.clean(if (shortcut) TransactionMoreOptionsRules.SHORTCUT_TOAST else savedText(r.transaction, original != null)),
                                ),
                            )
                            is AddTransactionResult.Invalid -> s.copy(errors = r.errors.map { it.message }, fieldErrors = fieldErrorsFor(r.errors), busy = false)
                        }
                    },
                    onFailure = { e -> s.copy(errors = listOf(e.message ?: e::class.java.simpleName), busy = false) },
                )
            }
            // مثل `Bt` در 067: نخستین خطای دارای `refId` فوکوس می‌گیرد؛ فیلد مبلغ (و کارمزد) با فوکوس صفحه‌کلید مبلغ (214) را باز می‌کند.
            val invalid = result.getOrNull() as? AddTransactionResult.Invalid
            if (!compound) {
                when (invalid?.errors?.firstOrNull()?.field) {
                    "amount" -> openKeypad(1)
                    "fee" -> openKeypad(2)
                }
            }
        }
    }

    private fun fieldErrorsFor(errors: List<com.maymoney.app.domain.model.TransactionDraftError>): Map<String, String> =
        _state.value.let { AddTransactionFormatter.inlineErrors(errors, it.partyLabel, it.walletLabel, it.partyName, check = isCheck()) }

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
        compound = compound,
        sources = if (compound) sources else emptyList(),
        destinations = if (compound) destinations else emptyList(),
        project = _state.value.more.project,
        familyMember = _state.value.more.member,
        attachment = attachmentValue,
        method = if (isCheck()) CheckFormRules.METHOD else "normal",
        check = if (isCheck()) CheckDraft(checkNumber, sayadiId, dueDate?.toStorageString().orEmpty(), issuerBank, checkBank, checkStatus) else null,
        time = templateTime.takeIf { editing == null },
    ).let { if (isCheck()) it.copy(feeEnabled = false, feeAmount = 0) else it }

    private fun revalidate() {
        val errors = AddTransactionRules.validateAny(draft(), accounts, ::money)
        _state.update { it.copy(errors = errors.map { e -> e.message }, fieldErrors = fieldErrorsFor(errors)) }
        refreshCompound(errors.isEmpty())
    }

    // ——— سند مرکب (`fe`) ———

    /** زبانهٔ «پرداخت/دریافت» ([on] false) یا «پرداخت مرکب/دریافت مرکب» (`qe`، `Et(!1)`)؛ ویرایش سند غیراصلاحی قفل است. */
    fun setCompound(on: Boolean) {
        val s = _state.value
        if (s.modeLocked || s.correction != null || s.compoundLabel == null || compound == on) return
        keypadClose()
        compound = on
        _state.update { it.copy(compoundOn = on, showErrors = false) }
        if (editing == null) {
            _state.update {
                it.copy(
                    title = if (on) AddTransactionFormatter.compoundTitle(it.type) else AddTransactionFormatter.title(it.type),
                    subtitle = if (on) AddTransactionFormatter.compoundSubtitle(it.type) else AddTransactionFormatter.subtitle(it.type),
                )
            }
        }
        // C-4b: زبانهٔ روش در فرم مرکب پنهان است؛ برگشت به فرم ساده روش قبلی (`_`) را نگه می‌دارد.
        refreshCheck()
        revalidate()
    }

    private fun legs(source: Boolean): List<CompoundLegDraft> = if (source) sources else destinations

    private fun updateLeg(source: Boolean, index: Int, change: (CompoundLegDraft) -> CompoundLegDraft) {
        val list = legs(source).mapIndexed { i, leg -> if (i == index) change(leg) else leg }
        if (source) sources = list else destinations = list
    }

    /** «افزودن … دیگر» (`st`/`lt`): ردیف خالی تازه با شناسهٔ `src-…`/`dst-…`. */
    fun addLeg(source: Boolean) {
        if (formLocked()) return
        legCounter++
        val leg = CompoundLegDraft((if (source) "src-" else "dst-") + "n$legCounter", null, 0)
        if (source) sources = sources + leg else destinations = destinations + leg
        revalidate()
    }

    /** سطل «حذف این ردیف» (`Ye`/`_t`): فقط وقتی بیش از یک ردیف هست. */
    fun removeLeg(source: Boolean, index: Int) {
        if (formLocked()) return
        val list = legs(source)
        if (list.size <= 1 || index !in list.indices) return
        val next = list.filterIndexed { i, _ -> i != index }
        if (source) sources = next else destinations = next
        revalidate()
    }

    /** دکمهٔ حساب ردیف (`yt({type, index})`): انتخابگر با گروه‌های همان بخش. */
    fun openLegPicker(source: Boolean, index: Int) {
        if (formLocked()) return
        legSource = source
        legIndex = index
        openPicker(3)
    }

    /** لمس مبلغ ردیف: صفحه‌کلید مبلغ (214 روی هر `input[inputmode=numeric]`). */
    fun openLegKeypad(source: Boolean, index: Int) {
        if (formLocked()) return
        legSource = source
        legIndex = index
        openKeypad(3)
    }

    private fun setLegAmount(source: Boolean, index: Int, input: String) {
        val digits = AddTransactionFormatter.digits(input)
        updateLeg(source, index) { it.copy(amount = digits.toLongOrNull() ?: 0) }
        revalidate()
    }

    private fun refreshCompound(valid: Boolean) {
        val type = _state.value.type
        if (!compound || type == "transfer") {
            _state.update {
                it.copy(
                    compound = null,
                    submitLabel = if (correctionTemplate != null || editing != null) it.submitLabel else AddTransactionFormatter.submitLabel(type),
                )
            }
            return
        }
        val balance = CompoundDocumentRules.balance(draft(), accounts)
        fun leg(l: CompoundLegDraft, source: Boolean, removable: Boolean) = CompoundLegUi(
            id = l.id,
            name = l.account?.name,
            picture = l.account?.picture,
            code = l.account?.code,
            amountText = if (l.amount > 0) AddTransactionFormatter.amount(l.amount.toString(), numberFormat) else "",
            placeholder = AddTransactionFormatter.legPlaceholder(type, source),
            removable = removable,
        )
        fun section(source: Boolean, total: Long) = CompoundSectionUi(
            source = source,
            title = AddTransactionFormatter.compoundSectionTitle(type, source),
            sumText = "جمع: " + money(total),
            legs = legs(source).map { leg(it, source, legs(source).size > 1) },
            addLabel = AddTransactionFormatter.compoundAddLabel(type, source),
        )
        val src = section(true, balance.sourceTotal)
        val dst = section(false, balance.destinationTotal)
        val expense = type == "expense"
        val form = CompoundFormUi(
            descriptionPlaceholder = if (expense) "مثلاً پرداخت کرایه و خرید همزمان از کارت و نقد" else "مثلاً دریافت از چند فروشگاه یا تسویه چند فاکتور",
            // پرداخت: اول «سرفصل‌های هزینه (بابت):» سپس «بانک و صندوق (پرداخت از):».
            sections = if (expense) listOf(dst, src) else listOf(src, dst),
            balanced = balance.balanced,
            badge = if (balance.balanced) "تراز شد (" + money(balance.sourceTotal) + ")" else "ناتراز",
            firstLabel = "مجموع سرفصل‌ها:",
            firstValue = money(if (expense) balance.destinationTotal else balance.sourceTotal),
            secondLabel = "مجموع بانک/صندوق:",
            secondValue = money(if (expense) balance.sourceTotal else balance.destinationTotal),
            statusText = if (balance.difference == 0L) "کاملاً تراز" else "اختلاف: " + money(kotlin.math.abs(balance.difference)),
            statusBalanced = balance.difference == 0L,
        )
        _state.update {
            it.copy(
                compound = form,
                submitLabel = when {
                    correctionTemplate != null || editing != null -> it.submitLabel
                    valid -> if (expense) "ثبت نهایی پرداخت مرکب (تراز شده) ✓" else "ثبت نهایی دریافت مرکب (تراز شده) ✓"
                    else -> "تکمیل و ثبت سند مرکب"
                },
            )
        }
    }

    // ——— گزینه‌ها و امکانات بیشتر ———

    /** «گزینه‌ها و امکانات بیشتر (پیوست، پروژه، تنظیمات)» (`Z(!ae)`). */
    fun toggleMore() {
        if (formLocked()) return
        _state.update { it.copy(more = it.more.copy(open = !it.more.open)) }
    }

    /** «همیشه در حالت گزینه‌های بیشتر …» (`Xt`): فقط مقدار یادآوری عوض و ذخیره می‌شود (کلید Native؛ نه `hesabno:`). */
    fun toggleAlwaysOpen() {
        if (formLocked()) return
        val next = !_state.value.more.alwaysOpen
        _state.update { it.copy(more = it.more.copy(alwaysOpen = next)) }
        viewModelScope.launch { runCatching { storedValues.save(StoredValue(NATIVE_ALWAYS_OPEN_KEY, TransactionMoreOptionsRules.storedValue(next))) } }
    }

    /** برگهٔ «انتخاب پروژه» (`project`) یا «انتخاب عضو خانواده» (`member`)؛ null بستن. */
    fun openOptionSheet(sheet: String?) {
        if (sheet != null && formLocked()) return
        keypadClose()
        _state.update { it.copy(more = it.more.copy(sheet = sheet)) }
    }

    /** انتخاب در برگهٔ باز؛ رشتهٔ خالی «بدون پروژه»/«بدون انتساب (مشترک)». */
    fun chooseOption(value: String) {
        _state.update {
            val m = it.more
            it.copy(
                more = when (m.sheet) {
                    "project" -> m.copy(project = value, sheet = null)
                    "member" -> m.copy(member = value, sheet = null)
                    else -> m.copy(sheet = null)
                },
            )
        }
    }

    /** کلید «ذخیره به عنوان میانبر در داشبورد» (`Y(!R)`). */
    fun toggleShortcut() {
        if (formLocked()) return
        _state.update { it.copy(more = it.more.copy(shortcutOn = !it.more.shortcutOn)) }
    }

    fun setShortcutName(text: String) {
        _state.update { it.copy(more = it.more.copy(shortcutName = text)) }
    }

    // ——— پیوست ———

    /** تصویر انتخاب‌شده ([name] نام فایل، [dataUrl] data URL پس از فشرده‌سازی `__hesabnoReadAndCompressImage`). */
    fun setAttachment(name: String, dataUrl: String) {
        if (formLocked()) return
        attachmentLabel = name
        attachmentValue = dataUrl
        attachmentPreview = dataUrl
        refreshAttachment()
    }

    /** «حذف» / سطل «حذف تصویر» (`le(""), A("")`). */
    fun removeAttachment() {
        if (formLocked()) return
        attachmentLabel = ""
        attachmentValue = ""
        attachmentPreview = null
        refreshAttachment()
    }

    /** نمای «مشاهده تصویر در اندازه واقعی» (`J`). */
    fun setViewer(open: Boolean) {
        _state.update { it.copy(attachment = it.attachment.copy(viewerOpen = open && attachmentPreview != null)) }
    }

    private fun refreshAttachment() {
        _state.update { it.copy(attachment = AttachmentUi(attachmentLabel, attachmentPreview, it.attachment.viewerOpen && attachmentPreview != null)) }
    }

    // ——— سند اصلاحی / برگشت وجه (133) ———

    /** زبانهٔ «اصلاح سند» ([refund] false) یا «برگشت وجه»؛ زبانهٔ غیرفعال (B61/B62) کاری نمی‌کند. */
    fun setCorrectionMode(refund: Boolean) {
        val c = _state.value.correction ?: return
        if (!c.showTabs || refund == refundMode) return
        if (refund && !c.refundEnabled || !refund && !c.correctionEnabled) return
        keypadClose()
        refundMode = refund
        refreshCorrection()
    }

    private fun setRefundAmount(input: String) {
        refundDigits = AddTransactionFormatter.digits(input)
        refundError = null
        refreshCorrection()
    }

    fun setRefundDescription(text: String) {
        refundDescription = text
        refreshCorrection()
    }

    /** «ثبت برگشت وجه» پنل 133: رسید تازه فقط در پایگاه دادهٔ Native؛ پیام خطای پنل یا بستن فرم. */
    fun saveRefund() {
        val use = correctionDocument ?: return
        val original = correctionContext?.original ?: return
        if (_state.value.busy || !refundMode) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = runCatching {
                use.saveRefund(original.position, refundDigits.toLongOrNull() ?: 0, date.toStorageString(), refundDescription, localToday().toStorageString())
            }
            result.fold(
                onSuccess = { r ->
                    when (r) {
                        // 133 پس از ذخیره صفحه را تازه و فهرست تراکنش‌ها را باز می‌کند (بی پیام کوتاه).
                        is RefundSaveResult.Saved -> _state.update { it.copy(saved = true, busy = false) }
                        is RefundSaveResult.Invalid -> {
                            refundError = r.message
                            _state.update { it.copy(busy = false) }
                            refreshCorrection()
                        }
                    }
                },
                onFailure = { e ->
                    refundError = e.message ?: e::class.java.simpleName
                    _state.update { it.copy(busy = false) }
                    refreshCorrection()
                },
            )
        }
    }

    private fun refreshCorrection() {
        val t = correctionTemplate
        if (t == null) {
            _state.update { it.copy(correction = null) }
            return
        }
        val c = correctionContext
        val reversalOf = Numbers.toPersianDigits(LinkedDocumentRules.truthyText(t.reversalOfDocNumber).orEmpty())
        val showTabs = t.type != "transfer"
        val ui = CorrectionFormUi(
            reversalBadge = if (t.reversalOfDocNumber != null) "عطف به سند #$reversalOf" else "",
            noticeText = "این سند به عنوان سند اصلاحی برای سند شماره #$reversalOf صادر می‌شود. مبالغ و گردش‌های مالی به صورت خودکار خنثی و در دفاتر تعدیل خواهند شد.",
            showTabs = showTabs,
            correctionEnabled = c?.correctionEnabled ?: true,
            refundEnabled = c?.refundEnabled ?: false,
            refundMode = refundMode && showTabs,
            locked = !(refundMode && showTabs),
            referenceText = c?.let { "مرتبط با سند پرداختی #" + LinkedDocumentRules.truthyText(it.documentKey).orEmpty() }.orEmpty(),
            amountText = if (refundDigits.isEmpty()) "" else AddTransactionFormatter.faLocale(refundDigits.toLong(), numberFormat),
            remainingText = c?.let { AddTransactionFormatter.faLocale(it.remaining, numberFormat) + " ریال" }.orEmpty(),
            accountName = c?.accountName?.ifEmpty { "حساب پرداختی مشخص نشده" } ?: "حساب پرداختی مشخص نشده",
            accountPicture = c?.accountName?.let { name -> accounts.firstOrNull { it.name == name }?.picture },
            description = refundDescription,
            error = refundError,
        )
        _state.update { it.copy(correction = ui) }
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

    // ——— فاز C (C-4b): روش «چک صیادی» (`zt`) ———

    private fun isCheck(): Boolean = CheckFormRules.applies(method, _state.value.type) && !_state.value.compoundOn

    /**
     * زبانهٔ «عادی / چک صیادی» (`z(...)`, `Et(!1)`): خطاهای نشان‌داده پاک می‌شوند؛ فرم ویرایش و فرم اصلاحی زبانه را عوض نمی‌کنند.
     * با چک: 096 سررسید خالی را امروز می‌کند (کلیک روز بعد و قبل) و 136 کلید کارمزد را خاموش و مبلغش را پاک می‌کند.
     */
    fun setMethod(value: String) {
        val s = _state.value
        if (s.editing || formLocked() || s.compoundOn || s.type == "transfer" || value == method) return
        method = if (value == CheckFormRules.METHOD) CheckFormRules.METHOD else "normal"
        if (method == CheckFormRules.METHOD) {
            if (dueDate == null) dueDate = localToday()
            feeDigits = ""
            if (keypadDraft.isNotEmpty() && s.keypad?.field == 2) keypadClose()
            _state.update { it.copy(feeEnabled = false, feeText = "") }
        }
        _state.update { it.copy(showErrors = false, method = method) }
        refreshCheck()
        revalidate()
    }

    fun setCheckNumber(text: String) {
        checkNumber = text
        refreshCheck()
        revalidate()
    }

    /** `maxLength: 16`. */
    fun setSayadiId(text: String) {
        sayadiId = text.take(16)
        refreshCheck()
    }

    fun setIssuerBank(text: String) {
        issuerBank = text
        refreshCheck()
        revalidate()
    }

    /** روز قبل/بعد ردیف سررسید (`B0 allowFuture`: بی سقف). */
    fun dueShift(days: Int) {
        dueDate = JalaliDays.shift(dueDate ?: localToday(), days)
        refreshCheck()
        revalidate()
    }

    /** «+N ماه»: `lr(Rt(), N)` از امروز. */
    fun quickDue(months: Int) {
        dueDate = JalaliCalendar.addMonths(localToday(), months)
        refreshCheck()
        revalidate()
    }

    fun openDuePicker() {
        keypadClose()
        val today = localToday()
        _state.update { it.copy(datePicker = DatePickerUiState(dueDate ?: today, today, today, due = true)) }
    }

    private fun refreshCheck() {
        val s = _state.value
        if (!isCheck()) {
            _state.update { it.copy(check = null, subtitle = baseSubtitle(it)) }
            return
        }
        val type = s.type
        val system = CheckFormRules.systemAccount(type, accounts)
        val due = dueDate
        val ui = CheckFormUi(
            chip = if (type == "expense") "چک صادرشده (پرداختی)" else null,
            systemName = system?.name ?: "حساب اسناد",
            systemPicture = system?.picture?.takeIf { it.isNotEmpty() } ?: "\uD83D\uDCC4",
            systemHint = if (type == "income") CheckFormUi.SYSTEM_HINT else null,
            statusLabel = CheckFormRules.statusLabel(checkStatus),
            cleared = checkStatus == CheckFormRules.CLEARED,
            dueBadge = CheckFormRules.dueBadge(due?.toStorageString().orEmpty()),
            dueLabel = due?.let { AddTransactionFormatter.dateLabel(it, localToday()) }.orEmpty(),
            number = checkNumber,
            sayadiId = sayadiId,
            issuerBank = issuerBank,
            checkBankName = checkBank?.name,
            checkBankPicture = checkBank?.picture,
        )
        _state.update { it.copy(check = ui, subtitle = baseSubtitle(it) + " (با چک صیادی)") }
    }

    /** زیرعنوان سربرگ بی پسوند چک (`Lt.subtitle`). */
    private fun baseSubtitle(s: AddTransactionUiState): String =
        if (s.editing || s.correction != null || s.compoundOn) s.subtitle.removeSuffix(" (با چک صیادی)") else AddTransactionFormatter.subtitle(s.type)

    companion object {
        /** «انتخاب بانک دسته چک» (`Mr` با `allowedGroups: ["bank"]`). */
        const val CHECK_BANK_TITLE = "انتخاب بانک دسته چک"
        val CHECK_BANK_GROUPS = listOf("bank")

        /** یادآوری Native «همیشه در حالت گزینه‌های بیشتر» (کلید `hesabno:` WebView فقط به‌عنوان مقدار مهاجرت‌شده خوانده می‌شود). */
        const val NATIVE_ALWAYS_OPEN_KEY = "native:always_show_more_tx_options"
    }
}
