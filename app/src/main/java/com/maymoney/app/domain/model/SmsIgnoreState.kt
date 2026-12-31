package com.maymoney.app.domain.model

/**
 * N29: پیامک‌هایی که کاربر نادیده گرفته است — [suffixes] جفت‌های «بانک#پسوند» (`SmsAccountLearning.ignoreKey`) و [banks] کلید
 * بانک‌هایی که همهٔ پیامک‌هایشان نادیده گرفته می‌شود. پیامک نادیده نه اعلان می‌دهد و نه در صندوق دیده می‌شود.
 */
data class SmsIgnoreState(val suffixes: Set<String> = emptySet(), val banks: Set<String> = emptySet())
