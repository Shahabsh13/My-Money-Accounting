package com.maymoney.app.ui.feature.reports

import com.maymoney.app.domain.model.ReportRangeDay
import com.maymoney.app.domain.model.ReportRangeStep

/**
 * انتخابگر «بازه زمانی دلخواه» (`ul`) برای رسم: عنوان و راهنمای مرحله، برچسب‌های «از/تا تاریخ» (105)، سال و ماه تقویم،
 * خانه‌های خالی پیش از روز اول و روزها ([com.maymoney.app.domain.usecase.reports.ReportRangePickerRules.grid]).
 */
data class ReportRangePickerUi(
    val step: ReportRangeStep,
    val title: String,
    val hint: String,
    val startLabel: String,
    val endLabel: String,
    val yearText: String,
    val monthName: String,
    val leadingBlanks: Int,
    val days: List<ReportRangeDay>,
)
