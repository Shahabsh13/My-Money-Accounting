package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import com.maymoney.app.ui.components.Lucide

/**
 * صفحهٔ فقط-خواندنی «ریز سرفصل» (`sq`): سربرگ با نشان و نام ردیف، و [chart] همان فیلدهای دوره، جمع، اختلاف/میانگین و نمودار
 * گزارش ساده برای این ردیف ([ReportsUiState] بدون تفکیک)، سپس فهرست «تراکنش‌های «X»».
 */
data class ReportDrillDownUiState(
    val name: String,
    val emoji: String?,
    val icon: Lucide?,
    val iconColor: Color,
    val chart: ReportsUiState,
    val title: String,
    val countText: String,
    val rows: List<ReportDrillDownRowUi>,
    val emptyText: String,
)
