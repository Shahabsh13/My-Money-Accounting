package com.maymoney.app.domain.model

/**
 * بخش‌های دیدنی فرم وام برای نوع و کلیدهای کنونی (`_q`): فروشنده و پیش‌پرداخت (خرید اقساطی / سایر اقساط)، قرعه‌کشی، «حساب بانکی و
 * وضعیت واریز» (دامنهٔ وام‌ها) با حساب واریز (`!I`) و کلید/جعبهٔ کارمزد (وام بانکی و `!I`؛ جعبه با کلید روشن).
 */
data class LoanFormSections(
    val seller: Boolean,
    val down: Boolean,
    val downFields: Boolean,
    val lottery: Boolean,
    val lotteryFields: Boolean,
    val bank: Boolean,
    val destination: Boolean,
    val feeToggle: Boolean,
    val feeFields: Boolean,
)
