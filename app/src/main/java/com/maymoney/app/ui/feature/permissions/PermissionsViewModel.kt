package com.maymoney.app.ui.feature.permissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase
import com.maymoney.app.domain.usecase.settings.PermissionsPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «مدیریت دسترسی‌ها» (بند ۵، `oq`). وضعیت هر دسترسی را با [GetPermissionsPageUseCase] (مقدارهای ذخیره‌شده +
 * `checkSelfPermission`) می‌خواند. هیچ چیز نمی‌نویسد و هیچ مجوز اندرویدی درخواست نمی‌کند؛ فقط باز/بسته شدن جعبهٔ توضیحات در حافظه است.
 */
class PermissionsViewModel(
    private val getPermissionsPage: GetPermissionsPageUseCase,
    private val storedValues: StoredValueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(
        PermissionsUiState(
            title = PermissionsPageRules.PAGE_TITLE,
            grantedLabel = PermissionsPageRules.GRANTED,
            deniedLabel = PermissionsPageRules.DENIED,
            detailsLabel = PermissionsPageRules.DETAILS,
            whyLabel = PermissionsPageRules.WHY_LABEL,
            privacyNoteLabel = PermissionsPageRules.PRIVACY_NOTE_LABEL,
            resetLabel = PermissionsPageRules.RESET,
            grantAllLabel = PermissionsPageRules.GRANT_ALL,
            confirmLabel = PermissionsPageRules.CONFIRM,
        ),
    )
    val state: StateFlow<PermissionsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** باز کردن صفحه مثل `useEffect` در `oq`: همهٔ جعبه‌های توضیح بسته و وضعیت تازه (`B4()`). */
    fun open() {
        _state.value = _state.value.copy(expanded = null)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val view = getPermissionsPage()
            _state.value = _state.value.copy(loaded = true, themeRaw = theme, view = view)
        }
    }

    /** «توضیحات و دلیل نیاز به این دسترسی»: `c(y ? null : key)`؛ فقط یک کارت باز. */
    fun toggleDetails(key: PermissionKey) {
        _state.value = _state.value.copy(expanded = if (_state.value.expanded == key) null else key)
    }
}
