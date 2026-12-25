package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringPageView
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ShortcutsPageView
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadUiState
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت صفحهٔ دوتایی «دوره‌ای و میانبرهای سریع» (بند ۳). زبانه و فیلتر فقط در حافظه‌اند (مثل `useState`/مسیر WebView)؛ فاز C
 * (C-7) لایه‌های نوشتن را هم دارد.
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
    // فاز C (C-7): لایه‌های نوشتن.
    val form: RecurringFormUi? = null,
    val shortcutForm: ShortcutFormUi? = null,
    /** جای میانبری که پنجرهٔ «حذف میانبر؟» برای آن باز است. */
    val shortcutDelete: Int? = null,
    val select: RecurringSelectUi? = null,
    val picker: AccountPickerUiState? = null,
    val pickerSubtitle: String? = null,
    val datePicker: RecurringDatePickerUi? = null,
    val keypad: AmountKeypadUiState? = null,
    val toast: TransactionToastUi? = null,
    /** پیام `alert` (004): رد «ثبت نوبت» (B99 سال مالی، B101 مبلغ نامعتبر). */
    val alert: String? = null,
    val writeCount: Int = 0,
)

/** انتخابگر تقویمی «تاریخ شروع (شمسی)» (`B0` با `allowFuture`). */
data class RecurringDatePickerUi(val value: JalaliDate, val today: JalaliDate)
