package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringPageView
import com.maymoney.app.domain.model.ShortcutsPageView

/**
 * وضعیت صفحهٔ دوتایی «دوره‌ای و میانبرهای سریع» (بند ۳). زبانه و فیلتر فقط در حافظه‌اند (مثل `useState`/مسیر WebView) و هیچ
 * نوشتنی ندارند.
 *
 * @property expenseText/incomeText جمع ماهانه با `Ze`.
 * @property dueText شمار سررسیدشده با ارقام فارسی؛ خالی یعنی بنر نیست.
 * @property filterCounts شمار هر فیلتر با ارقام فارسی به ترتیب [RecurringFilter].
 */
data class RecurringUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val tab: RecurringTab = RecurringTab.RECURRING,
    val filter: RecurringFilter = RecurringFilter.ALL,
    val view: RecurringPageView? = null,
    val cards: List<RecurringCardUi> = emptyList(),
    val expenseText: String = "",
    val incomeText: String = "",
    val dueText: String = "",
    val filterCounts: List<String> = emptyList(),
    val shortcuts: ShortcutsPageView? = null,
)
