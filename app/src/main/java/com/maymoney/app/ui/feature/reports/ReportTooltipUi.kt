package com.maymoney.app.ui.feature.reports

import com.maymoney.app.domain.model.ReportTooltipAnchor

/**
 * حباب ستون انتخاب‌شدهٔ نمودار روزانه/ماهانه ([com.maymoney.app.domain.usecase.reports.ReportDayTooltipRules]): ستون [index]،
 * برچسب، مبلغ (`Ze` یا «۰»)، جایگاه ثلثی و درصدهای ارتفاع ناحیهٔ ستون‌ها (پایین حباب، پایین و ارتفاع خط نقطه‌چین).
 */
data class ReportTooltipUi(
    val index: Int,
    val dateKey: String,
    val label: String,
    val amountText: String,
    val anchor: ReportTooltipAnchor,
    val bubbleBottomPercent: Float,
    val lineBottomPercent: Float,
    val lineHeightPercent: Float,
)
