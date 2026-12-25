package com.maymoney.app.domain.model

/**
 * یک ردیف کارت خلاصهٔ «تعداد و مبالغ اقساط بازپرداخت» (`_q`): [label] و مبلغ [amount] (یا متن [text] برای «نوع بازپرداخت» و «توجه»)؛
 * [tone] رنگ ردیف.
 */
data class LoanFormPreviewRow(val label: String, val amount: Long?, val text: String?, val tone: Tone) {
    enum class Tone { INSTALLMENT, TOTAL, DOWN, PROFIT, ZERO, LESS }
}
