package com.maymoney.app.ui.feature.fiscal

/**
 * کنش‌های پنجره‌های نوشتنی «سال مالی و دوره‌ها» (فاز C، C-9): فرم «تعریف دوره مالی جدید» (عنوان، بازه، یادداشت، «ثبت دوره مالی»،
 * «انصراف»/✕)، انتخابگر بازهٔ `ul` و پنجره‌های تأیید «بستن اتوماتیک» و «بازگشایی» با دکمه‌های نهایی‌شان و پنجرهٔ چهارمرحله‌ای «بستن دستی» (بخش
 * ۲). پیش‌فرض‌ها هیچ کاری نمی‌کنند (آزمون‌های فاز A).
 */
data class FiscalDialogActions(
    val onNewPeriod: () -> Unit = {},
    val onTitle: (String) -> Unit = {},
    val onNotes: (String) -> Unit = {},
    val onOpenRange: () -> Unit = {},
    val onSubmitNewPeriod: () -> Unit = {},
    val onCloseNewPeriod: () -> Unit = {},
    val onRangeStep: (com.maymoney.app.domain.model.ReportRangeStep) -> Unit = {},
    val onRangePrevious: () -> Unit = {},
    val onRangeNext: () -> Unit = {},
    val onRangeDay: (Int) -> Unit = {},
    val onRangeToday: () -> Unit = {},
    val onRangeMonthStart: () -> Unit = {},
    val onRangeYearStart: () -> Unit = {},
    val onRangeConfirm: () -> Unit = {},
    val onRangeCancel: () -> Unit = {},
    val onAutoClose: () -> Unit = {},
    val onAutoConfirmed: (Boolean) -> Unit = {},
    val onCloseAutoClose: () -> Unit = {},
    val onReopen: () -> Unit = {},
    val onCloseReopen: () -> Unit = {},
    // C-9 بخش ۲: دکمه‌های نهایی و پنجرهٔ «بستن دستی».
    val onAutoConfirm: () -> Unit = {},
    val onReopenConfirm: () -> Unit = {},
    val onManual: () -> Unit = {},
    val onCloseManual: () -> Unit = {},
    val onManualPrevious: () -> Unit = {},
    val onManualNext: () -> Unit = {},
    val onManualClosingDate: (String) -> Unit = {},
    val onManualNotes: (String) -> Unit = {},
    val onManualDestination: (String) -> Unit = {},
    val onManualTitle: (String) -> Unit = {},
    val onManualRange: () -> Unit = {},
    val onManualSubmit: () -> Unit = {},
)
