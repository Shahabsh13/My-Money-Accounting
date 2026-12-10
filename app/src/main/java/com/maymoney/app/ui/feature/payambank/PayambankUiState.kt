package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.BankSmsPageView

/**
 * وضعیت صفحهٔ «پیامبانک هوشمند» (۵l). فیلتر و جست‌وجو فقط در حافظه‌اند (مثل `useState` در `zq`) و هیچ نوشتنی ندارند.
 *
 * @property pendingText شمار «آماده ثبت» با ارقام فارسی (`te(ie)`)؛ خالی وقتی صفر.
 * @property currencyLabel «ریال» یا «تومان» کنار مبلغ.
 */
data class PayambankUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val view: BankSmsPageView? = null,
    val filter: BankSmsFilter = BankSmsFilter.ALL,
    val query: String = "",
    val pendingText: String = "",
    val currencyLabel: String = "ریال",
)
