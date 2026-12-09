package com.maymoney.app.ui.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.more.GetMorePageUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «بیشتر و امکانات» (۵g، `jq`): پروفایل، `hesabno:last_backup_date` و `hesabno:theme` را فقط از
 * پایگاه دادهٔ Native می‌خواند و هیچ چیز نمی‌نویسد. [appVersion] نسخهٔ برنامهٔ میزبان (`getAppVersionName()`).
 */
class MoreViewModel(
    private val getMorePage: GetMorePageUseCase,
    private val storedValues: StoredValueRepository,
    private val appVersion: () -> String?,
) : ViewModel() {
    private val _state = MutableStateFlow(MoreUiState())
    val state: StateFlow<MoreUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val view = getMorePage(appVersion())
            _state.value = MoreFormatter.state(view, theme)
        }
    }
}
