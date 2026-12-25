package com.maymoney.app.ui.feature.loans

import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.model.LoanScheduleSelection
import com.maymoney.app.domain.model.LoansPageView
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadUiState
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت صفحهٔ «وام‌ها و تسهیلات» (۵j). [summaryTexts] چهار مبلغ خلاصه به ترتیب خانه‌های جدول (راست‌بالا، چپ‌بالا،
 * راست‌پایین، چپ‌پایین)، [currencyLabel] برچسب ارز (`Kr`) برای ردیف اقساط.
 */
data class LoansUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val tab: LoanPageTab = LoanPageTab.LOANS,
    val filter: LoanListFilter = LoanListFilter.ACTIVE,
    val schedule: LoanScheduleSelection? = null,
    val view: LoansPageView? = null,
    val summaryTexts: List<String> = emptyList(),
    val cards: List<LoanCardUi> = emptyList(),
    val rows: List<InstallmentRowUi> = emptyList(),
    val currencyLabel: String = "ریال",
    // فاز C (C-5): پنجره‌های نوشتن.
    val pay: LoanPayUi? = null,
    val lottery: LoanLotteryUi? = null,
    val confirm: LoanConfirmUi? = null,
    /** پیام `alert` (004): قفل 194 یا پیام سال مالی (B90). */
    val alert: String? = null,
    val picker: AccountPickerUiState? = null,
    val pickerSubtitle: String? = null,
    val datePicker: LoanDatePickerUi? = null,
    val toast: TransactionToastUi? = null,
    // فاز C (C-5b): فرم افزودن/ویرایش و صفحه‌کلید مبلغ آن.
    val form: LoanFormUi? = null,
    val keypad: AmountKeypadUiState? = null,
    /** شمار نوشتن‌های موفق (صفحه‌های دیگر پیش‌نمایش پس از آن دوباره خوانده می‌شوند). */
    val writeCount: Int = 0,
)
