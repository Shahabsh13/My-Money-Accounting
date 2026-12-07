package com.maymoney.app.domain.model

/**
 * فیلدهای JSON اضافهٔ سند که اسکریپت‌های 069 و 189 می‌خوانند و ستونی ندارند.
 *
 * @property loanLinked `isLoanTransaction || loanId != null || installmentId != null`.
 * @property loanId متن `String(loanId)` یا null.
 */
data class TransactionExtras(
    val loanLinked: Boolean,
    val loanId: String?,
    val loanType: String?,
    val loanName: String?,
    val picture: String?,
    val icon: String?,
) {
    companion object {
        val NONE = TransactionExtras(false, null, null, null, null, null)
    }
}
