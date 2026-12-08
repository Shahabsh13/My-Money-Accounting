package com.maymoney.app.ui.feature.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.transactions.AddTransactionRules
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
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
) : ViewModel() {
    private val _state = MutableStateFlow(AddTransactionUiState())
    val state: StateFlow<AddTransactionUiState> = _state.asStateFlow()

    private var accounts: List<Account> = emptyList()
    private var partyChoices: List<Account> = emptyList()
    private var walletChoices: List<Account> = emptyList()
    private var party: Account? = null
    private var wallet: Account? = null
    private var date: JalaliDate = localToday()
    private var amountDigits = ""
    private var feeDigits = ""
    private var numberFormat: String? = null

    /** باز کردن فرم خالی برای [type] (income/expense/transfer). */
    fun open(type: String) {
        party = null
        wallet = null
        amountDigits = ""
        feeDigits = ""
        date = localToday()
        _state.value = AddTransactionUiState(
            type = type,
            title = AddTransactionFormatter.title(type),
            subtitle = AddTransactionFormatter.subtitle(type),
            partyLabel = AddTransactionRules.partyLabel(type),
            walletLabel = AddTransactionRules.walletLabel(type),
            partyPlaceholder = AddTransactionFormatter.partyPlaceholder(type),
            feeApplies = AddTransactionRules.feeApplies(type),
            submitLabel = AddTransactionFormatter.submitLabel(type),
        )
        refreshDate()
        viewModelScope.launch {
            val settings = HomeSettings(
                currencyRaw = storedValues.get(HomeSettings.KEY_CURRENCY)?.rawValue,
                numberFormatRaw = (storedValues.get(HomeSettings.KEY_NUM_FORMAT) ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT))?.rawValue,
            )
            numberFormat = settings.numberFormatRaw
            accounts = addTransaction.accounts().filter { it.active != false }
            partyChoices = accounts.filter { it.group in AddTransactionRules.partyGroups(type) }
            walletChoices = accounts.filter { it.group in AddTransactionRules.walletGroups }
            val number = addTransaction.nextDocumentNumber()
            _state.update {
                it.copy(
                    documentBadge = AddTransactionFormatter.documentBadge(number),
                    currency = if (settings.isToman) "تومان" else "ریال",
                    partyOptions = partyChoices.mapIndexed { i, a -> AccountOptionUi(i, a.name.orEmpty(), a.picture) },
                    walletOptions = walletChoices.mapIndexed { i, a -> AccountOptionUi(i, a.name.orEmpty(), a.picture) },
                )
            }
            revalidate()
        }
    }

    fun previousDay() {
        date = JalaliDays.shift(date, -1)
        refreshDate()
    }

    fun nextDay() {
        if (date < localToday()) date = JalaliDays.shift(date, 1)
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
    }

    fun setDescription(text: String) {
        _state.update { it.copy(description = text) }
    }

    /** ۱ ردیف اول، ۲ ردیف دوم، ۰ بستن. */
    fun openPicker(which: Int) {
        _state.update { it.copy(picker = which) }
    }

    fun choose(index: Int) {
        when (_state.value.picker) {
            1 -> party = partyChoices.getOrNull(index)
            2 -> wallet = walletChoices.getOrNull(index)
        }
        _state.update { it.copy(picker = 0, partyName = party?.name, walletName = wallet?.name) }
        revalidate()
    }

    /** «ثبت»: با خطا فقط فهرست خطاها را نشان می‌دهد؛ بی‌خطا سند را فقط در پایگاه دادهٔ Native می‌نویسد. */
    fun submit() {
        if (_state.value.busy) return
        _state.update { it.copy(showErrors = true, busy = true) }
        viewModelScope.launch {
            val result = runCatching { addTransaction.submit(draft(), localToday().toStorageString()) }
            _state.update { s ->
                result.fold(
                    onSuccess = { r ->
                        when (r) {
                            is AddTransactionResult.Saved -> s.copy(saved = true, busy = false, errors = emptyList())
                            is AddTransactionResult.Invalid -> s.copy(errors = r.errors.map { it.message }, busy = false)
                        }
                    },
                    onFailure = { e -> s.copy(errors = listOf(e.message ?: e::class.java.simpleName), busy = false) },
                )
            }
        }
    }

    private fun draft() = TransactionDraft(
        type = _state.value.type,
        date = date.toStorageString(),
        amount = amountDigits.toLongOrNull() ?: 0,
        party = party,
        wallet = wallet,
        description = _state.value.description,
        feeEnabled = _state.value.feeEnabled,
        feeAmount = feeDigits.toLongOrNull() ?: 0,
    )

    private fun revalidate() {
        val errors = AddTransactionRules.validate(draft(), accounts).map { it.message }
        _state.update { it.copy(errors = errors) }
    }

    private fun refreshDate() {
        val today = localToday()
        _state.update {
            it.copy(
                dateRaw = date.toStorageString(),
                dateLabel = AddTransactionFormatter.dateLabel(date, today),
                canGoNext = date < today,
            )
        }
    }
}
