package com.maymoney.app.ui.feature.settings

import com.maymoney.app.domain.model.SettingsPageView

/** وضعیت صفحهٔ فقط-خواندنی «تنظیمات پایه» (بند ۵). [themeRaw] = `hesabno:theme`. */
data class SettingsUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val title: String = "",
    val view: SettingsPageView? = null,
)
