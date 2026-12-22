package com.maymoney.app.ui.feature.accounts

/** پنجرهٔ «انتخاب بانک» (`b` در `wk`): متن جست‌وجو، «N بانک و مؤسسه مالی» و بانک‌های دیدنی. */
data class AccountBankPickerUiState(
    val query: String,
    val countText: String,
    val banks: List<AccountBankOptionUi>,
)
