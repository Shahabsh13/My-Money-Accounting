package com.maymoney.app.ui.feature.addtransaction

/** صفحه‌کلید مبلغ باز (۵ه-۳): [field] ۱ مبلغ سند، ۲ مبلغ کارمزد؛ [display] پیش‌نویس قالب‌بندی‌شده. */
data class AmountKeypadUiState(
    val field: Int,
    val display: String,
    val currency: String,
)
