package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.domain.model.BudgetCard

/** کارت سرفصل بودجه با متن‌های قالب‌بندی‌شده (`Ze` و `te`). */
data class BudgetCardUi(
    val card: BudgetCard,
    val percentText: String,
    val limitText: String,
    val remainingText: String,
    val spentText: String,
)
