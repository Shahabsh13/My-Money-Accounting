package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.domain.model.BudgetPageView
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadUiState

/**
 * وضعیت صفحهٔ «بودجه‌بندی هوشمند» (۵k). متن‌ها همان قالب WebView‌اند: مبلغ با `Ze` (جداکنندهٔ تنظیمات و برچسب ارز)
 * و اعداد با ارقام فارسی (`te`).
 */
data class BudgetsUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val view: BudgetPageView? = null,
    /** «آذر ۱۴۰۵». */
    val periodText: String = "",
    val limitText: String = "",
    val spentText: String = "",
    val remainingText: String = "",
    val percentText: String = "",
    val zeroText: String = "",
    /** «۱۱ روز». */
    val daysText: String = "",
    val dailyText: String = "",
    /** «۶ مورد». */
    val countText: String = "",
    val cards: List<BudgetCardUi> = emptyList(),
    /** فاز C (C-6): فرم باز (`j`)؛ null یعنی بسته. */
    val form: BudgetFormUiState? = null,
    /** انتخابگر سرفصل فرم (`p`)؛ [specialSelected] ردیف «کل هزینه‌ها» انتخاب‌شده است. */
    val picker: AccountPickerUiState? = null,
    val specialSelected: Boolean = false,
    /** صفحه‌کلید مبلغ 214 روی «سقف مجاز بودجه». */
    val keypad: AmountKeypadUiState? = null,
    /** پنجرهٔ «مدل استاندارد بودجه ۵۰-۳۰-۲۰» (`z`). */
    val modelOpen: Boolean = false,
    /** پیام کوتاه پس از ثبت/ویرایش/حذف/مدل (`onToast` ← `.hn-toast`)؛ پیش‌نمایش آن را برمی‌دارد. */
    val toast: com.maymoney.app.ui.feature.transactions.TransactionToastUi? = null,
)
