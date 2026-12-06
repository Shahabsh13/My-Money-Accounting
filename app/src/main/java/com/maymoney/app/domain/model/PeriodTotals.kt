package com.maymoney.app.domain.model

/**
 * جمع درآمد/هزینه/کارمزد یک ماه (کلید «YYYY/MM») یا یک بازه (همان قواعد `reports.splitTransaction`).
 *
 * @property label کلید ماه (`reporting.dateKey`) یا «from..to» برای بازه.
 * @property invalidAmount true یعنی JS برای این جمع NaN یا رشته می‌داد (مبلغ غیرعددی).
 */
data class PeriodTotals(
    val label: String,
    val income: Long,
    val expense: Long,
    val fee: Long,
    val net: Long,
    val count: Long,
    val invalidAmount: Boolean,
)
