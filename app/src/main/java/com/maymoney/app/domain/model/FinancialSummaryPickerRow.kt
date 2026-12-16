package com.maymoney.app.domain.model

/**
 * یک ردیف برگهٔ انتخاب حساب: [account] سرفصل، [children] زیرحساب‌های مستقیم (فقط برای هزینه/درآمد)، [picture] شکلک
 * (`picture` یا 📁 برای معین و 📄 برای تفصیلی)، [subtitle] متن کوچک زیر نام (لایه‌های 182/184: «تفصیلی N» برای معین دارای
 * زیرحساب، وگرنه «کد … • N زیرمجموعه»؛ برای تفصیلی «کد …») و [moeinBadge] نشان «معین».
 */
data class FinancialSummaryPickerRow(
    val account: Account,
    val children: List<FinancialSummaryPickerRow>,
    val picture: String,
    val subtitle: String,
    val moeinBadge: Boolean,
)
