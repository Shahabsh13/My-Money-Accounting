package com.maymoney.app.domain.model

/** انتخاب نمای «زمان‌بندی اقساط»: وام/خرید ([loanId] null یعنی همه) و تراشهٔ وضعیت. */
data class LoanScheduleSelection(
    val loanId: LegacyId?,
    val status: InstallmentStatusFilter,
)
