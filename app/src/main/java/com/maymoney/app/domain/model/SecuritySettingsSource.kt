package com.maymoney.app.domain.model

/**
 * مقدارهای خامی که پنجرهٔ «قفل امنیتی برنامه» (`Rq` در 067، فاز C برش C-8) هنگام باز شدن از `stored_values` می‌خواند.
 *
 * @property lockRaw `hesabno:lock` (`=== "true"` ⇒ قفل روشن).
 * @property pinRaw `hesabno:pin` (هرگز نمایش داده نمی‌شود جز در کادر رمز پنهان پنجره، مثل WebView).
 * @property biometricRaw `hesabno:biometric`.
 */
data class SecuritySettingsSource(
    val lockRaw: String? = null,
    val pinRaw: String? = null,
    val biometricRaw: String? = null,
)
