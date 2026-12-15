package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.ReportDayAmount
import com.maymoney.app.domain.model.ReportDayTooltip
import com.maymoney.app.domain.model.ReportTooltipAnchor

/**
 * حباب ستون نمودار روزانه/ماهانه در گزارش ساده (`rq`) و «ریز سرفصل» (`sq`): لمس ستون آن را باز و لمس دوباره همان ستون
 * می‌بندد؛ تغییر دوره یا حالت نمودار آن را می‌بندد. جایگاه افقی را لایهٔ 122 (با `!important` در CSS 235) بر اساس ثلث ستون
 * می‌دهد و سبک درون‌خطی React (اولین/آخرین/وسط، [webViewInlineAnchor]) را بی‌اثر می‌کند.
 */
object ReportDayTooltipRules {
    const val BUBBLE_BOTTOM_PERCENT = 73.0

    /** ستون انتخاب‌شده پس از لمس [dateKey]: همان ستون دوباره ⇒ بسته (null). */
    fun toggle(selected: String?, dateKey: String): String? = if (selected == dateKey) null else dateKey

    /** جای حباب ستون [index] از [count] ستون (لایهٔ 122). */
    fun anchor(index: Int, count: Int): ReportTooltipAnchor = when {
        index < count / 3.0 -> ReportTooltipAnchor.LEFT
        index >= count * 2 / 3.0 -> ReportTooltipAnchor.RIGHT
        else -> ReportTooltipAnchor.CENTER
    }

    /** سبک درون‌خطی React پیش از لایهٔ 122 (فقط مستند): ستون اول چپ، آخر راست، بقیه وسط. */
    fun webViewInlineAnchor(index: Int, count: Int): ReportTooltipAnchor = when (index) {
        0 -> ReportTooltipAnchor.LEFT
        count - 1 -> ReportTooltipAnchor.RIGHT
        else -> ReportTooltipAnchor.CENTER
    }

    /** حباب ستون با کلید [dateKey] یا null اگر چنین ستونی نیست. */
    fun tooltip(days: List<ReportDayAmount>, maxDayAmount: Long, dateKey: String?): ReportDayTooltip? {
        val index = days.indexOfFirst { it.dateKey == dateKey }
        if (dateKey == null || index < 0) return null
        val day = days[index]
        val bottom = if (day.amount > 0) SimpleReportRules.dayHeight(day.amount, maxDayAmount) else 4.0
        return ReportDayTooltip(
            index = index, dateKey = day.dateKey, label = day.label, amount = day.amount, showsAmount = day.amount > 0,
            anchor = anchor(index, days.size), bubbleBottomPercent = BUBBLE_BOTTOM_PERCENT,
            lineBottomPercent = bottom, lineHeightPercent = maxOf(BUBBLE_BOTTOM_PERCENT - bottom, 2.0),
        )
    }
}
