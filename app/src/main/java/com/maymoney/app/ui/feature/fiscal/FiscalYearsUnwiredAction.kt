package com.maymoney.app.ui.feature.fiscal

/**
 * دکمه‌های نوشتنی «سال مالی و دوره‌ها» که در این فاز فقط ظاهرند (هیچ نوشتن در `kv_store` یا Room): دکمهٔ «+» (تعریف دوره مالی
 * جدید، `L`)، نوار پایین «باز کردن/بستن اتوماتیک سال های مالی» و «بستن اتوماتیک سال مالی» (`G4`)، «بستن دستی سال مالی
 * (گام‌به‌گام)» (`Bq`) و «بازگشایی مجدد سال مالی».
 *
 * فاز C (C-9 بخش ۱): «+»، نوار پایین، «بستن اتوماتیک» و «بازگشایی» پنجره‌های خود را باز می‌کنند (`FiscalDialogActions`) و نامشان هنوز
 * به [FiscalYearsUnwiredAction] هم می‌رسد (آزمون‌های بند ۶). تا تصمیم مالک دربارهٔ اسناد اختتامیه/افتتاحیه و بازگشایی (بخش ۲) فقط
 * «بستن دستی» و دکمه‌های نهایی [AUTO_CLOSE_CONFIRM] («بستن و ایجاد دوره جدید») و [REOPEN_CONFIRM] («تایید بازگشایی») وصل نیستند.
 */
enum class FiscalYearsUnwiredAction { NEW_PERIOD, AUTO_BAR, AUTO_CLOSE, MANUAL_CLOSE, REOPEN, AUTO_CLOSE_CONFIRM, REOPEN_CONFIRM }
