package com.maymoney.app.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.settings.GetSettingsPageUseCase
import com.maymoney.app.domain.usecase.settings.SettingsPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «تنظیمات پایه» (بند ۵، `Rq`). نمای ردیف‌ها را با [GetSettingsPageUseCase] و تم را از `hesabno:theme` می‌خواند.
 * هیچ چیز نمی‌نویسد و `hesabno:currency` را نمی‌خواند (تصمیم صاحب پروژه: Native کاملاً ریالی).
 */
class SettingsViewModel(
    private val getSettingsPage: GetSettingsPageUseCase,
    private val storedValues: StoredValueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState(title = SettingsPageRules.PAGE_TITLE))
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (هر بار باز کردن صفحه، مثل mount شدن `Rq`). */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val view = getSettingsPage()
            _state.value = _state.value.copy(loaded = true, themeRaw = theme, view = view)
        }
    }
}
