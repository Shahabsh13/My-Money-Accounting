package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.domain.model.ChequeCard

/**
 * کارت چک آمادهٔ نمایش: [card] از قواعد دامنه، [amountText] متن جعبهٔ «مبلغ چک» (`+ ` + `Ze(amount)` برای دریافتی) و
 * [bankLogo] تصویر لوگوی «بانک X» (069) یا null.
 */
data class ChequeCardUi(
    val card: ChequeCard,
    val amountText: String,
    val bankLogo: ByteArray?,
) {
    override fun equals(other: Any?): Boolean =
        other is ChequeCardUi && other.card == card && other.amountText == amountText && other.bankLogo.contentEquals(bankLogo)

    override fun hashCode(): Int = 31 * (31 * card.hashCode() + amountText.hashCode()) + (bankLogo?.contentHashCode() ?: 0)
}
