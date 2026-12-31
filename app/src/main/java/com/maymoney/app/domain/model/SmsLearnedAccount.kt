package com.maymoney.app.domain.model

/**
 * N29: «پیامک‌های بعدی با …[suffix] هم همین حساب» — پسوند شمارهٔ حساب/کارت پیامک بانک [bankKey] (کلید `SmsCaptureRules.bankKey`)
 * ⇒ مرجع پایدار حساب [ref] (`id:<شناسه>` یا `name:<نام>`، مثل B155). فقط در `device_preferences` همین گوشی (بیرون از پشتیبان، مثل
 * بقیهٔ تنظیم‌های پیامک بانکی `sms_capture_*`).
 */
data class SmsLearnedAccount(val bankKey: String, val suffix: String, val ref: String)
