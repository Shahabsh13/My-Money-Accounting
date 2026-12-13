package com.maymoney.app.ui.feature.fiscal

/**
 * دکمه‌های نوشتنی «سال مالی و دوره‌ها» که در این فاز فقط ظاهرند (هیچ نوشتن در `kv_store` یا Room): دکمهٔ «+» (تعریف دوره مالی
 * جدید، `L`)، نوار پایین «باز کردن/بستن اتوماتیک سال های مالی» و «بستن اتوماتیک سال مالی» (`G4`)، «بستن دستی سال مالی
 * (گام‌به‌گام)» (`Bq`) و «بازگشایی مجدد سال مالی».
 */
enum class FiscalYearsUnwiredAction { NEW_PERIOD, AUTO_BAR, AUTO_CLOSE, MANUAL_CLOSE, REOPEN }
