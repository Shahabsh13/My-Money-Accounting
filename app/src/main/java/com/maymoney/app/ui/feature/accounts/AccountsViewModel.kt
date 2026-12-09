package com.maymoney.app.ui.feature.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.accounts.AccountsPageRules
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import java.util.IdentityHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «سرفصل حساب‌ها» (۵f، `I9`): سرفصل‌ها را فقط از پایگاه دادهٔ Native می‌خواند (همان use case
 * انتخابگر ۵ه-۱) و هیچ چیز نمی‌نویسد. سنجاق، منوی ⋮ (ویرایش/غیرفعال‌سازی/حذف) و دکمه‌های «افزودن …» فقط ظاهرند.
 */
class AccountsViewModel(
    private val pickerAccounts: GetPickerAccountsUseCase,
    private val storedValues: StoredValueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AccountsUiState())
    val state: StateFlow<AccountsUiState> = _state.asStateFlow()

    private val formatter = AccountsFormatter(AccountsPageRules::showsCode, AccountsPageRules::isDimmed)
    private var items: List<PickerAccount> = emptyList()
    private var keys: IdentityHashMap<PickerAccount, Int> = IdentityHashMap()
    private var group: String = AccountsPageRules.INITIAL_GROUP
    private var query: String = ""
    private var expanded: List<LegacyId> = emptyList()
    private var menuKey: Int? = null
    private var themeRaw: String? = null

    init {
        refresh()
    }

    /** باز کردن صفحه: مثل سوار شدن دوبارهٔ `I9`، گروه «هزینه‌ها» بدون جست‌وجو و سرگروه باز. */
    fun open() {
        group = AccountsPageRules.INITIAL_GROUP
        query = ""
        expanded = emptyList()
        menuKey = null
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            items = pickerAccounts()
            keys = IdentityHashMap<PickerAccount, Int>().apply { items.forEachIndexed { i, item -> put(item, i) } }
            publish()
        }
    }

    /** زبانه: جست‌وجو و سرگروه باز پاک می‌شوند (`c(id), x([]), N("")`). */
    fun selectTab(id: String) {
        group = id
        expanded = emptyList()
        query = ""
        menuKey = null
        publish()
    }

    fun search(text: String) {
        query = text
        menuKey = null
        publish()
    }

    fun toggle(key: Int) {
        expanded = AccountsPageRules.toggle(expanded, items.getOrNull(key)?.account?.id)
        menuKey = null
        publish()
    }

    /** دکمهٔ ⋮: منوی همان حساب باز/بسته می‌شود (`j(y === id ? null : id)`)؛ گزینه‌ها هنوز کاری نمی‌کنند. */
    fun toggleMenu(key: Int) {
        menuKey = if (menuKey == key) null else key
        publish()
    }

    /** لمس بیرون منو یا یکی از گزینه‌های فقط-ظاهری آن. */
    fun closeMenu() {
        if (menuKey == null) return
        menuKey = null
        publish()
    }

    private fun publish() {
        val view = AccountsPageRules.view(items, group, query, expanded)
        _state.value = formatter.state(view, { keys[it] ?: -1 }, query, menuKey, themeRaw)
    }
}
