package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.domain.JalaliDate

/** انتخابگر تاریخ فرم ثبت (۵ه-۳ب): تاریخ فعلی سند، «امروز» و سقف (`__hesabnoTransactionDateLimit`). */
data class DatePickerUiState(
    val value: JalaliDate,
    val today: JalaliDate,
    val maxDate: JalaliDate,
)
