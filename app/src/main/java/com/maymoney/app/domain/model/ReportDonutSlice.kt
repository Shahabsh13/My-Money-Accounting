package com.maymoney.app.domain.model

/**
 * یک برش نمودار دایره‌ای تفکیک (path در SVG `viewBox 0 0 160 160`، مرکز ۸۰ و شعاع ۷۰): زاویهٔ شروع و طول به درجه
 * در دستگاه SVG پیش از `-rotate-90`؛ [fullCircle] یعنی تنها ردیف که دایرهٔ کامل رسم می‌شود.
 */
data class ReportDonutSlice(
    val name: String,
    val startDegrees: Double,
    val sweepDegrees: Double,
    val color: String,
    val fullCircle: Boolean,
)
