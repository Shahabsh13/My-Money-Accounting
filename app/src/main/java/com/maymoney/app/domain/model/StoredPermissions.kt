package com.maymoney.app.domain.model

/**
 * مقدارهای ذخیره‌شدهٔ مربوط به دسترسی‌ها (فقط خواندن).
 *
 * @property flags خاصیت‌های **بولی** شیء JSON `hesabno:permissions` (مثلاً `sms`، `clipboardGranted`). مقدار غیربولی، JSON
 *   نامعتبر یا غیرشیء هیچ خاصیتی نمی‌دهد؛ چون `B4` فقط `=== true` و `!== false` می‌سنجد، نتیجه با WebView یکی است.
 * @property smsRaw `hesabno:sms`.
 * @property biometricRaw `hesabno:biometric`.
 */
data class StoredPermissions(
    val flags: Map<String, Boolean> = emptyMap(),
    val smsRaw: String? = null,
    val biometricRaw: String? = null,
)
