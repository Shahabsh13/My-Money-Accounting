package com.maymoney.app.domain.model

/**
 * وضعیت انتخابگر «بازه زمانی دلخواه» (`ul`): مرحله، تاریخ شروع/پایان (رشتهٔ ذخیره‌شده، همان‌طور که `ul` نگه می‌دارد) و ماه
 * نمایش‌داده‌شدهٔ تقویم. فقط در حافظه است؛ هیچ چیز ذخیره نمی‌شود.
 */
data class ReportRangePickerState(
    val step: ReportRangeStep,
    val start: String,
    val end: String,
    val viewYear: Int,
    val viewMonth: Int,
)
