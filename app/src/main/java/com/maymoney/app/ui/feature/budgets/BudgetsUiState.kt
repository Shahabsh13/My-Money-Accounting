package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.domain.model.BudgetPageView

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
)
