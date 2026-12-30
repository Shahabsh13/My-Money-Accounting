package com.maymoney.app.domain.model

/**
 * قسط برای یادآور سررسید (`__hesabnoBuildInstallmentNotification` و 218) با وام والدش: [loanFound] = وام با همان `loanId` پیدا شد؛
 * [loanStatus]، [loanTitle]/[loanLender] (کلیدهایی که WebView می‌خواند ولی فرم وام نمی‌نویسد)، [loanName] (نام واقعی وام) و
 * [loanReminder] (`reminder === false` ⇒ بیرون از برنامه). [instLoanTitle]/[instTitle] کلیدهای خوانده‌شدهٔ WebView روی قسط.
 */
data class ReminderInstallment(
    val id: String?,
    val loanId: String?,
    val installmentNumber: String?,
    val status: String?,
    val dueDate: String?,
    val date: String?,
    val instLoanTitle: String?,
    val instTitle: String?,
    val instLoanName: String?,
    val loanFound: Boolean,
    val loanStatus: String?,
    val loanTitle: String?,
    val loanLender: String?,
    val loanName: String?,
    val loanReminder: Boolean?,
)
