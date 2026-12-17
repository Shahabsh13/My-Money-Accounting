package com.maymoney.app.domain.model

/**
 * یک حساب زبانهٔ «منابع مالی» (`Ae`/`le` در `V9` + لایهٔ 164): گردش دفترکل همان ماه (`Nr`: [inflow] بدهکار، [outflow]
 * بستانکار)، [heading] عنوان کارت («بانک • عنوان»)، [numberLine] «شماره حساب: …» یا «شماره حساب ثبت نشده» (بانک) / «صندوق نقد»
 * و [logoKey] کلید لوگوی رسمی بانک یا null.
 */
data class ExpenseIncomeSource(
    val name: String,
    val group: String,
    val heading: String,
    val numberLine: String,
    val logoKey: String?,
    val inflow: Long,
    val outflow: Long,
    val invalidAmount: Boolean,
) {
    /** «مانده دوره» (`totalDebits − totalCredits`). */
    val balance: Long get() = inflow - outflow
}
