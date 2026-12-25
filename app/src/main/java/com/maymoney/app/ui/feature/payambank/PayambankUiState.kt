package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.BankSmsPageView
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت صفحهٔ «پیامبانک هوشمند» (۵l). فیلتر و جست‌وجو فقط در حافظه‌اند (مثل `useState` در `zq`) و هیچ نوشتنی ندارند.
 *
 * @property pendingText شمار «آماده ثبت» با ارقام فارسی (`te(ie)`)؛ خالی وقتی صفر.
 * @property currencyLabel «ریال» یا «تومان» کنار مبلغ.
 * @property tab زبانهٔ فعال (فاز C، C-4b)؛ [clearConfirm] پنجرهٔ `confirm` 004 «پاک‌سازی»؛ [toast] پیام کوتاه سراسری (`o`).
 */
data class PayambankUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val view: BankSmsPageView? = null,
    val filter: BankSmsFilter = BankSmsFilter.ALL,
    val query: String = "",
    val pendingText: String = "",
    val currencyLabel: String = "ریال",
    val tab: PayambankTab = PayambankTab.INBOX,
    val clearConfirm: Boolean = false,
    val toast: TransactionToastUi? = null,
    val analyzer: SmsAnalyzerUi = SmsAnalyzerUi(),
    val patterns: List<SmsPatternCardUi> = emptyList(),
    val patternForm: SmsPatternFormUi = SmsPatternFormUi(),
    /** «بانک‌های دارای نمونهٔ داخلی:» (`HnBankSmsLibrary.names().join("، ")`). */
    val libraryNames: String = "",
)
