package com.maymoney.app.domain.model

/**
 * «خلاصه گزارش مالی» فقط-خواندنی (`U9`) برای [selection] در [period]: جمع («مانده حساب»)، جمع دورهٔ قبل، اختلاف و درصد
 * تغییر، متوسط روزانه، ردیف‌های صورتحساب (مرتب `Qr` نزولی)، سهم سرفصل‌ها (قدرمطلق نزولی)، وضعیت دونات و ستون‌های «مقایسه
 * جزیی» ([bars]: فقط سهم‌های مثبت، حداکثر ۸، ارتفاع درصد از بیشینه).
 */
data class FinancialSummary(
    val selection: FinancialSummarySelection,
    val period: FinancialSummaryPeriod,
    val total: Long,
    val previousTotal: Long,
    val difference: Long,
    val changePercent: Long,
    val averageDaily: Long,
    val entries: List<FinancialSummaryEntry>,
    val shares: List<FinancialSummaryShare>,
    val chart: FinancialSummaryChart,
    val bars: List<FinancialSummaryShare>,
    val barHeights: List<Long>,
    val axis: List<Long>,
    val invalidAmountCount: Int,
)
