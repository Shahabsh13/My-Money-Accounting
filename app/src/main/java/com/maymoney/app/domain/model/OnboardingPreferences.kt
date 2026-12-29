package com.maymoney.app.domain.model

/**
 * گام «یادآورها» (217): کلید یادآوری روزانه، ساعت (`HH:mm`) و روزهای هشدار چک/قسط انتخاب‌شده (رشتهٔ خام؛ گزینه‌ای انتخاب‌شده
 * نشان داده می‌شود که دقیقاً برابر باشد). بی واحد پول (B146).
 */
data class OnboardingPreferences(val dailyReminder: Boolean, val time: String, val checkAlertDays: String)
