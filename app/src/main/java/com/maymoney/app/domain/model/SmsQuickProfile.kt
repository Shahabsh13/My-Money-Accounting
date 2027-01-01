package com.maymoney.app.domain.model

/**
 * B233 (۲۰۲۷-۰۱-۰۱): خلاصهٔ کوچک تنظیم‌های پیامک برای «اعلان اول» گیرنده — در یک فایل متنی کوچک همین گوشی (پوشهٔ `no_backup`، بیرون
 * از Room و هر پشتیبانی) تا گیرنده با برنامهٔ بسته، **پیش از** باز کردن پایگاه، بداند پیامک رسیده از بانکی است که کاربر حسابش را دارد
 * و نادیده نیست. پس از هر پردازش، خواندن صندوق و بستن برنامه دوباره نوشته می‌شود.
 *
 * [banks] کلیدهای بانک‌هایی که کاربر حساب بانکی فعالشان را دارد ([com.maymoney.app.domain.usecase.payambank.SmsCaptureRules.bankKey])،
 * [senders] شماره‌فرستنده‌های افزودهٔ کاربر (شماره ⇒ شناسهٔ کتابخانه)، [ignoredBanks]/[ignoredSuffixes] همان «نادیده»های N29.
 */
data class SmsQuickProfile(
    val smsOn: Boolean,
    val notificationsOn: Boolean,
    val banks: Set<String>,
    val ignoredBanks: Set<String> = emptySet(),
    val ignoredSuffixes: Set<String> = emptySet(),
    val senders: Map<String, String> = emptyMap(),
    val savedAt: Long = 0L,
)
