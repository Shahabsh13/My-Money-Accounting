package com.maymoney.app.domain.model

/**
 * مقدارهای حساب‌شدهٔ فرم وام (`useMemo`های `_q`): [principal] `Re`، [count] `tt` (کمینه ۱)، [down] `it`، [fee] `yt`، [financed] `gt`
 * (مانده قابل تقسیط)، [installment] `Et`، [total] `Xt` (کل بازپرداخت = قسط × تعداد)، [difference] `Lt` (مابه‌التفاوت بازپرداخت).
 */
data class LoanFormAmounts(
    val principal: Long,
    val count: Long,
    val down: Long,
    val fee: Long,
    val financed: Long,
    val installment: Long,
    val total: Long,
    val difference: Long,
)
