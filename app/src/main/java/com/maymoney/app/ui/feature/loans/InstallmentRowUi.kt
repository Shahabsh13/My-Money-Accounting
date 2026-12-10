package com.maymoney.app.ui.feature.loans

import com.maymoney.app.domain.model.InstallmentRow

/** ردیف قسط آمادهٔ نمایش با متن مبلغ (`Ze`). */
data class InstallmentRowUi(
    val row: InstallmentRow,
    val amountText: String,
)
