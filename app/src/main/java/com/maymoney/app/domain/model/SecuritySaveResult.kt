package com.maymoney.app.domain.model

/**
 * نتیجهٔ «ذخیره تنظیمات» پنجرهٔ قفل (`data-hesabno-save-security`). [saved] نادرست ⇒ هیچ نوشتنی، پنجره باز و یکی از
 * [invalidPin]/[invalidConfirm]. درست ⇒ نوشتن [pin] (null یعنی کلید PIN دست نمی‌خورد، مثل قفل خاموش)، [lock]، [biometric]
 * (`lock && biometric`) و `permissions.biometrics`، سپس بستن پنجره. [toast] متن پیام کوتاه WebView.
 */
data class SecuritySaveResult(
    val saved: Boolean,
    val toast: String,
    val invalidPin: Boolean = false,
    val invalidConfirm: Boolean = false,
    val lock: Boolean = false,
    val pin: String? = null,
    val biometric: Boolean = false,
)
