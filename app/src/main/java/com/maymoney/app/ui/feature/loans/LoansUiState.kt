package com.maymoney.app.ui.feature.loans

import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.model.LoanScheduleSelection
import com.maymoney.app.domain.model.LoansPageView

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
)
