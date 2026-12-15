package com.maymoney.app.domain.model

/**
 * حباب ستون انتخاب‌شدهٔ نمودار روزانه/ماهانه (`P`/`X` در `rq`/`sq`): برچسب ستون، مبلغ (UI با `Ze` می‌نویسد؛ [showsAmount]
 * false یعنی «۰» برای مبلغ ≤ ۰)، جایگاه افقی، پایین حباب ۷۳٪ ارتفاع نمودار، و خط نقطه‌چین از سر ستون (یا ۴٪ برای نقطه) تا
 * زیر حباب (ارتفاع دست‌کم ۲٪). درصدها از ارتفاع ناحیهٔ ستون‌هاست.
 */
data class ReportDayTooltip(
    val index: Int,
    val dateKey: String,
    val label: String,
    val amount: Long,
    val showsAmount: Boolean,
    val anchor: ReportTooltipAnchor,
    val bubbleBottomPercent: Double,
    val lineBottomPercent: Double,
    val lineHeightPercent: Double,
)
