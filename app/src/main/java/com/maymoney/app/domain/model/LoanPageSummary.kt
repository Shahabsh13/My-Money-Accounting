package com.maymoney.app.domain.model

/**
 * خلاصهٔ بالای فهرست (`me` برای وام‌ها، `fe` برای خریدها). برای وام‌ها [totalValue] اصل مبالغ و [totalRepay] کل
 * بازپرداخت است؛ برای خریدها [totalValue] ارزش کل فاکتورها، [downPayments] پیش‌پرداخت نقدی و [totalRepay] مبلغ
 * تقسیط‌شده (`totalFinanced`). مبالغ Long به واحد ذخیره‌شده.
 */
data class LoanPageSummary(
    val totalValue: Long,
    val downPayments: Long,
    val totalRepay: Long,
    val paidAmount: Long,
    val remaining: Long,
    val activeCount: Int,
    val completedCount: Int,
    val progressPercent: Int,
)
