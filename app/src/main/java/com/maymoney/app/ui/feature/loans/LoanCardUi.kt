package com.maymoney.app.ui.feature.loans

import com.maymoney.app.domain.model.LoanCard

/** کارت آمادهٔ نمایش: [card] از قواعد دامنه و متن مبلغ‌ها با `Ze` (جداکنندهٔ تنظیمات و برچسب ارز). */
data class LoanCardUi(
    val card: LoanCard,
    val amountText: String,
    val secondText: String,
    val paidText: String,
    val remainingText: String,
    val feeText: String?,
    val fallbackAmountText: String?,
)
