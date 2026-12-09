package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color

/** برش نمودار دایره‌ای تفکیک (درجه در دستگاه SVG پیش از `-rotate-90`). */
data class ReportSliceUi(val start: Float, val sweep: Float, val color: Color, val fullCircle: Boolean)
