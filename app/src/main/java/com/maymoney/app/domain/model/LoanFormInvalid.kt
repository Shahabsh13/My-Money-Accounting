package com.maymoney.app.domain.model

/** حلقه‌های قرمز فیلدهای فرم وام پس از نخستین ارسال (`aria-invalid` در `_q`). */
data class LoanFormInvalid(
    val name: Boolean = false,
    val principal: Boolean = false,
    val down: Boolean = false,
    val fee: Boolean = false,
    val count: Boolean = false,
    val installment: Boolean = false,
)
