package com.maymoney.app.ui.feature.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.AccountDeletePlan
import com.maymoney.app.domain.model.AccountDeleteUndo
import com.maymoney.app.domain.model.AccountFormState
import com.maymoney.app.domain.model.AccountPinOutcome
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.accounts.AccountFormRules
import com.maymoney.app.domain.usecase.accounts.AccountWriteRules
import com.maymoney.app.domain.usecase.accounts.AccountsPageRules
import com.maymoney.app.domain.usecase.accounts.EditAccountsUseCase
import com.maymoney.app.domain.usecase.home.BankCatalog
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadRules
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadUiState
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import java.util.IdentityHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ «سرفصل حساب‌ها» (۵f، `I9`): سرفصل‌ها را از پایگاه دادهٔ Native می‌خواند (همان use case انتخابگر ۵ه-۱). فاز C (C-3) با
 * [editAccounts]: سنجاق، منوی ⋮ (ویرایش، فعال/غیرفعال‌سازی، حذف با پنجرهٔ «حذف «X»؟» و پرسش 004)، «افزودن …» و فرم `wk` فقط در
 * پایگاه پیش‌نمایش Native می‌نویسند؛ هرگز `kv_store`. بی [editAccounts] (آزمون‌های قبلی) همه‌چیز مثل ۵f فقط-خواندنی است.
 */
class AccountsViewModel(
    private val pickerAccounts: GetPickerAccountsUseCase,
    private val storedValues: StoredValueRepository,
    private val editAccounts: EditAccountsUseCase? = null,
    private val bankLogos: BankLogoRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(AccountsUiState())
    val state: StateFlow<AccountsUiState> = _state.asStateFlow()

    private val formatter = AccountsFormatter(AccountsPageRules::isDimmed)
    private var items: List<PickerAccount> = emptyList()
    private var keys: IdentityHashMap<PickerAccount, Int> = IdentityHashMap()
    private var group: String = AccountsPageRules.INITIAL_GROUP
    private var query: String = ""
    private var expanded: List<LegacyId> = emptyList()
    /** B235: سرگروه‌هایی که در همین جست‌وجو لمس شده‌اند (باز/بستهٔ برعکس)؛ با خالی شدن جست‌وجو پاک می‌شود. */
    private var searchToggles: Set<LegacyId> = emptySet()
    private var menuKey: Int? = null
    private var themeRaw: String? = null

    // ── فاز C (C-3) ──
    private var form: AccountFormState? = null
    private var editingPosition: Int? = null
    private var iconCategory: String = AccountIcons.INITIAL
    private var bankQuery: String? = null
    private val logoCache = HashMap<String, ByteArray?>()
    private var keypadDraft: String? = null
    private var dialog: AccountDialogUi? = null
    private var pendingPlan: AccountDeletePlan? = null
    private var toast: TransactionToastUi? = null
    private var pendingUndo: AccountDeleteUndo? = null
    /** فرم باز از «افزودن …» انتخابگر حساب فرم سند (`Mr` → `ke`)؛ پس از ذخیره رکورد به میزبان داده می‌شود. */
    private var pickerSaved: ((AccountRecord) -> Unit)? = null
    /** فاز C (C-8b2، B122): قالب ارقام (`numFormat || number_format`) برای نمایش صفحه‌کلید مبلغ. */
    private var numberFormat: String? = null

    init {
        refresh()
    }

    /** باز کردن صفحه: مثل سوار شدن دوبارهٔ `I9`، گروه «هزینه‌ها» بدون جست‌وجو و سرگروه باز. */
    fun open() {
        group = AccountsPageRules.INITIAL_GROUP
        query = ""
        expanded = emptyList()
        searchToggles = emptySet()
        menuKey = null
        closeAll()
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            numberFormat = HomeSettings.numberFormat(storedValues)
            items = pickerAccounts()
            keys = IdentityHashMap<PickerAccount, Int>().apply { items.forEachIndexed { i, item -> put(item, i) } }
            publish()
        }
    }

    /** زبانه: جست‌وجو و سرگروه باز پاک می‌شوند (`c(id), x([]), N("")`). */
    fun selectTab(id: String) {
        group = id
        expanded = emptyList()
        searchToggles = emptySet()
        query = ""
        menuKey = null
        publish()
    }

    /** B235: با جست‌وجو سرگروه‌های زیرمجموعه‌دار منطبق خودکار باز می‌شوند؛ خالی شدن آن باز بودن پیشین را برمی‌گرداند. */
    fun search(text: String) {
        query = text
        if (text.trim().isEmpty()) searchToggles = emptySet()
        menuKey = null
        publish()
    }

    /** لمس سرگروه؛ در حال جست‌وجو (B235) فقط همان سرگروه را در این جست‌وجو برعکس می‌کند و باز بودن دستی پیشین دست نمی‌خورد. */
    fun toggle(key: Int) {
        val id = items.getOrNull(key)?.account?.id
        if (query.trim().isNotEmpty()) {
            if (id != null) searchToggles = if (id in searchToggles) searchToggles - id else searchToggles + id
        } else {
            expanded = AccountsPageRules.toggle(expanded, id)
        }
        menuKey = null
        publish()
    }

    /** دکمهٔ ⋮: منوی همان حساب باز/بسته می‌شود (`j(y === id ? null : id)`). */
    fun toggleMenu(key: Int) {
        menuKey = if (menuKey == key) null else key
        publish()
    }

    /** لمس بیرون منو. */
    fun closeMenu() {
        if (menuKey == null) return
        menuKey = null
        publish()
    }

    /** دکمهٔ «برگشت» سیستم: اول لایهٔ بالایی بسته می‌شود؛ false یعنی لایه‌ای باز نبود. */
    fun back(): Boolean {
        when {
            keypadDraft != null -> keypadClose()
            bankQuery != null -> bankPickerClose()
            dialog != null -> dialogDismiss()
            form != null -> closeForm()
            else -> return false
        }
        return true
    }

    private fun closeAll() {
        pickerSaved = null
        form = null
        editingPosition = null
        bankQuery = null
        keypadDraft = null
        dialog = null
        pendingPlan = null
    }

    private fun positionOf(key: Int): Int? = items.getOrNull(key)?.account?.position

    // ── سنجاق، فعال/غیرفعال، حذف ───────────────────────────────────────────────────────────────────────────────────

    /** سنجاق (`C`): سقف ۱۵ ⇒ پیام `alert` 004؛ وگرنه فقط همان حساب (B71). */
    fun pin(key: Int) {
        val use = editAccounts ?: return
        val position = positionOf(key) ?: return
        viewModelScope.launch {
            if (use.togglePin(position) == AccountPinOutcome.LIMIT) {
                dialog = AccountDialogUi.Alert(AccountWriteRules.PAGE_PIN_LIMIT_ALERT)
                publish()
            } else {
                reload()
            }
        }
    }

    /** «فعال‌سازی»/«غیرفعال‌سازی» (`W`). */
    fun toggleActive(key: Int) {
        val use = editAccounts ?: return
        val position = positionOf(key) ?: return
        menuKey = null
        viewModelScope.launch {
            use.toggleActive(position)
            reload()
        }
    }

    /** «حذف» منو: پنجرهٔ وسط «حذف «X»؟» (`S(K)`). */
    fun delete(key: Int) {
        if (editAccounts == null) return
        val item = items.getOrNull(key) ?: return
        if (item.account.system == true) return
        menuKey = null
        dialog = AccountDialogUi.Delete(key, item.account.name.orEmpty())
        publish()
    }

    /**
     * «تأیید و حذف» ⇒ پرسش دوم 004 (قفل: «باشه»؛ در اسناد: «غیرفعال شود؟»؛ وگرنه «آیا از حذف …»)؛ «بله» ⇒ همان کنش (B70: WebView با
     * «بله» هیچ نمی‌کند)؛ «باشه» ⇒ بستن.
     */
    fun dialogConfirm() {
        val use = editAccounts ?: return
        when (val current = dialog) {
            is AccountDialogUi.Delete -> viewModelScope.launch {
                val position = positionOf(current.key)
                val plan = if (position == null) AccountDeletePlan.None else use.deletePlan(position)
                pendingPlan = plan
                dialog = when (plan) {
                    AccountDeletePlan.None -> null
                    is AccountDeletePlan.Locked -> AccountDialogUi.Alert(plan.message)
                    is AccountDeletePlan.Deactivate -> AccountDialogUi.Confirm(plan.message)
                    is AccountDeletePlan.Delete -> AccountDialogUi.Confirm(plan.message)
                }
                publish()
            }
            is AccountDialogUi.Confirm -> viewModelScope.launch {
                val plan = pendingPlan
                dialog = null
                pendingPlan = null
                when (plan) {
                    is AccountDeletePlan.Deactivate -> use.deactivate(plan)
                    is AccountDeletePlan.Delete -> {
                        pendingUndo = use.delete(plan)
                        toast = TransactionToastUi(TransactionToastUi.nextId(), AccountWriteRules.DELETED_TOAST, undoKey = 1L)
                    }
                    else -> Unit
                }
                reload()
            }
            is AccountDialogUi.Alert -> {
                dialog = null
                pendingPlan = null
                publish()
            }
            null -> Unit
        }
    }

    fun dialogDismiss() {
        dialog = null
        pendingPlan = null
        publish()
    }

    /** «برگرداندن» پیام کوتاه حذف: قلم‌ها سر جای اصلی‌شان (B74). */
    fun undo() {
        val use = editAccounts ?: return
        val removed = pendingUndo ?: return
        pendingUndo = null
        toast = null
        viewModelScope.launch {
            use.undo(removed)
            reload()
        }
    }

    fun toastDone() {
        toast = null
        pendingUndo = null
        publish()
    }

    // ── فرم `wk` ─────────────────────────────────────────────────────────────────────────────────────────────────────

    /** «افزودن …» (`X(K)`): [parentKey] سرگروه یا null. */
    fun add(parentKey: Int?) {
        val use = editAccounts ?: return
        val parentPosition = parentKey?.let(::positionOf)
        menuKey = null
        viewModelScope.launch {
            val draft = use.newDraft(group, parentPosition, picker = false)
            openForm(AccountFormRules.open(draft, group == "bank", isNew = true, hierarchical = AccountWriteRules.isHierarchical(group)), null)
        }
    }

    /** «ویرایش» (`B(K)`): حساب سیستمی فرم ندارد. */
    fun edit(key: Int) {
        val use = editAccounts ?: return
        val position = positionOf(key) ?: return
        menuKey = null
        viewModelScope.launch {
            val record = use.recordAt(position) ?: return@launch
            if (record.system == true) return@launch
            record.bankName?.let { BankCatalog.find(it) }?.let { logo(it.shortName) }
            openForm(AccountFormRules.open(record, group == "bank", isNew = false, hierarchical = AccountWriteRules.isHierarchical(group)), position)
        }
    }

    /**
     * فاز C (C-3): «افزودن …» در انتخابگر حساب فرم سند (`H(parent)` در `Mr`): پیش‌نویس گروه [groupId] زیر سرگروه
     * [parentPosition] با تصویر پیش‌فرض انتخابگر (`⚖️` برای سرمایه)، همان فرم `wk`؛ پس از ذخیره [onSaved] (`ke`).
     */
    fun openPickerForm(groupId: String, parentPosition: Int?, onSaved: (AccountRecord) -> Unit) {
        val use = editAccounts ?: return
        viewModelScope.launch {
            themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            numberFormat = HomeSettings.numberFormat(storedValues)
            items = pickerAccounts()
            keys = IdentityHashMap<PickerAccount, Int>().apply { items.forEachIndexed { i, item -> put(item, i) } }
            val draft = use.newDraft(groupId, parentPosition, picker = true)
            openForm(AccountFormRules.open(draft, groupId == "bank", isNew = true, hierarchical = AccountWriteRules.isHierarchical(groupId)), null)
            pickerSaved = onSaved
            publish()
        }
    }

    private fun openForm(state: AccountFormState, position: Int?) {
        pickerSaved = null
        form = state
        editingPosition = position
        iconCategory = AccountIcons.INITIAL
        bankQuery = null
        keypadDraft = null
        publish()
    }

    fun closeForm() {
        pickerSaved = null
        form = null
        editingPosition = null
        bankQuery = null
        keypadDraft = null
        publish()
    }

    private fun update(change: (AccountFormState) -> AccountFormState) {
        val current = form ?: return
        form = change(current)
        publish()
    }

    /** B73: ارقام فارسی/عربی تایپ‌شده لاتین می‌شوند (WebView با `\D` آن‌ها را بی‌صدا دور می‌ریخت). */
    private fun latin(text: String): String = buildString(text.length) {
        text.forEach { c ->
            append(
                when (c) {
                    in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
                    in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
                    else -> c
                },
            )
        }
    }

    fun setName(text: String) = update { AccountFormRules.name(it, text) }

    fun setDescription(text: String) = update { AccountFormRules.description(it, text) }

    fun setPicture(emoji: String) = update { AccountFormRules.picture(it, emoji) }

    fun setIconCategory(id: String) {
        iconCategory = id
        publish()
    }

    fun setAccountNumber(text: String) = update { AccountFormRules.accountNumber(it, latin(text)) }

    fun setTitle(text: String) = update { AccountFormRules.title(it, text) }

    fun setBranch(text: String) = update { AccountFormRules.branch(it, text) }

    fun setCardNumber(text: String) = update { AccountFormRules.cardNumber(it, latin(text)) }

    fun setSheba(text: String) = update { AccountFormRules.sheba(it, latin(text)) }

    /** «ذخیره سرفصل»/«ثبت و ذخیره بانک» (`ce` → `ee`): نامعتبر ⇒ حلقه/پیام؛ تازه ⇒ انتهای آرایه؛ ویرایش ⇒ همان قلم (B71). */
    fun submit() {
        val use = editAccounts ?: return
        val current = form ?: return
        val (next, record) = AccountFormRules.submit(current)
        if (record == null) {
            form = next
            publish()
            return
        }
        val position = editingPosition
        val saved = pickerSaved
        pickerSaved = null
        viewModelScope.launch {
            use.save(record, position)
            if (saved != null) {
                form = null
                bankQuery = null
                keypadDraft = null
                saved(record)
                reload()
                return@launch
            }
            expanded = AccountWriteRules.expandAfterSave(expanded, record)
            form = null
            editingPosition = null
            bankQuery = null
            keypadDraft = null
            reload()
        }
    }

    // ── «انتخاب بانک» ────────────────────────────────────────────────────────────────────────────────────────────────

    fun openBankPicker() {
        if (form == null) return
        bankQuery = ""
        viewModelScope.launch {
            BankCatalog.banks.forEach { logo(it.shortName) }
            publish()
        }
    }

    fun bankSearch(text: String) {
        if (bankQuery == null) return
        bankQuery = text
        publish()
    }

    /** انتخاب بانک (`V`): نام حساب دوباره ساخته و پنجره بسته می‌شود (`g(!1), y("")`). */
    fun selectBank(name: String) {
        bankQuery = null
        val shortName = BankCatalog.find(name)?.shortName
        viewModelScope.launch {
            if (shortName != null) logo(shortName)
            update { AccountFormRules.selectBank(it, name) }
        }
    }

    fun bankPickerClose() {
        bankQuery = null
        publish()
    }

    private suspend fun logo(shortName: String): ByteArray? {
        if (logoCache.containsKey(shortName)) return logoCache[shortName]
        val bytes = bankLogos?.logo(shortName)
        logoCache[shortName] = bytes
        return bytes
    }

    // ── صفحه‌کلید مبلغ (214) برای «مانده اولیه» ──────────────────────────────────────────────────────────────────────

    fun openKeypad() {
        val current = form ?: return
        keypadDraft = AmountKeypadRules.normalize(current.balanceText)
        publish()
    }

    fun keypadDigits(value: String) = updateKeypad { AmountKeypadRules.append(it, value) }

    fun keypadBackspace() = updateKeypad { AmountKeypadRules.backspace(it) }

    fun keypadClear() = updateKeypad { "" }

    fun keypadConfirm() {
        val digits = keypadDraft ?: return
        keypadDraft = null
        update { AccountFormRules.balance(it, digits) }
    }

    fun keypadClose() {
        keypadDraft = null
        publish()
    }

    private fun updateKeypad(change: (String) -> String) {
        val draft = keypadDraft ?: return
        keypadDraft = change(draft)
        publish()
    }

    // ── نمایش ────────────────────────────────────────────────────────────────────────────────────────────────────────

    private suspend fun reload() {
        items = pickerAccounts()
        keys = IdentityHashMap<PickerAccount, Int>().apply { items.forEachIndexed { i, item -> put(item, i) } }
        publish()
    }

    private fun persian(value: Int): String = Numbers.toPersianDigits(value.toString())

    private fun formUi(state: AccountFormState): AccountFormUiState {
        val d = state.draft
        // C-3: فرم انتخابگر حساب گروه پیش‌نویس خودش را دارد (زبانهٔ انتخابگر)، نه زبانهٔ صفحه.
        val formGroup = if (pickerSaved != null) d.group ?: group else group
        val pageGroup = AccountWriteRules.group(formGroup)
        val parentName = if (state.hierarchical && d.parentId != null) {
            items.firstOrNull { it.explicitRoot && it.account.group == formGroup && it.account.id == d.parentId }?.account?.name
        } else {
            null
        }
        val title = if (state.isNew) {
            when {
                state.bank -> "تعریف حساب بانکی جدید"
                d.parentId != null -> "تعریف تفضیلی جدید"
                else -> "تعریف حساب جدید"
            }
        } else if (state.bank) {
            "ویرایش اطلاعات بانک"
        } else {
            "ویرایش حساب"
        }
        val bank = d.bankName?.let { BankCatalog.find(it) }
        val accountDigits = d.accountNumber.orEmpty().count { it in '0'..'9' }
        val cardDigits = d.cardNumber.orEmpty().count { it in '0'..'9' }
        return AccountFormUiState(
            title = title,
            bank = state.bank,
            groupLabel = pageGroup.label,
            parentName = parentName,
            nameLabel = if (state.hierarchical && d.parentId == null) "نام سرفصل اصلی / گروه" else "نام حساب / تفضیلی",
            namePlaceholder = when {
                !state.hierarchical -> "مثلاً صندوق مرکزی یا علی محمدی"
                d.parentId != null -> "مثلاً شهریه دانشگاه"
                else -> "مثلاً آموزش و فرهنگ"
            },
            name = d.name.orEmpty(),
            nameCount = persian(d.name.orEmpty().length) + "/۲۵",
            nameInvalid = AccountFormRules.nameInvalid(state),
            picture = d.picture.orEmpty(),
            description = d.description.orEmpty(),
            iconCategory = iconCategory,
            error = if (state.bank) state.error else null,
            bankName = d.bankName,
            bankBackground = bank?.background ?: d.bankName?.let { 0xFFF1F5F9 },
            bankLogo = bank?.let { logoCache[it.shortName] },
            bankInvalid = AccountFormRules.bankInvalid(state),
            accountNumber = d.accountNumber.orEmpty(),
            accountDigits = if (d.accountNumber.isNullOrEmpty()) null else persian(accountDigits) + " رقم",
            accountInvalid = AccountFormRules.accountNumberInvalid(state),
            customTitle = state.customTitle,
            titleCount = if (state.customTitle.isEmpty()) null else persian(state.customTitle.length) + " نویسه",
            branch = d.branch.orEmpty(),
            cardNumber = d.cardNumber.orEmpty(),
            cardCount = if (d.cardNumber.isNullOrEmpty()) null else persian(cardDigits) + " / ۱۶ رقم",
            sheba = d.sheba.orEmpty(),
            // `new Intl.NumberFormat("en-US").format(Number(j))`.
            balanceText = state.balanceText.toLongOrNull()?.let { "%,d".format(java.util.Locale.US, it) }.orEmpty(),
            submitLabel = if (state.bank) "ثبت و ذخیره بانک" else "ذخیره سرفصل",
        )
    }

    private fun bankPickerUi(): AccountBankPickerUiState? {
        val q = bankQuery ?: return null
        val banks = AccountFormRules.bankSearch(q)
        return AccountBankPickerUiState(
            query = q,
            countText = persian(banks.size) + " بانک و مؤسسه مالی",
            banks = banks.map { b ->
                AccountBankOptionUi(b.name, b.shortName, b.background, logoCache[b.shortName], AccountFormRules.isSelectedBank(form?.draft?.bankName, b))
            },
        )
    }

    private fun publish() {
        val view = AccountsPageRules.view(items, group, query, expanded, autoExpand = true, searchToggles = searchToggles)
        _state.value = formatter.state(view, { keys[it] ?: -1 }, query, menuKey, themeRaw).copy(
            form = form?.let(::formUi),
            bankPicker = if (form != null) bankPickerUi() else null,
            keypad = keypadDraft?.let { AmountKeypadUiState(1, AmountKeypadRules.display(it, numberFormat), Numbers.CURRENCY_LABEL) },
            dialog = dialog,
            toast = toast,
        )
    }
}
