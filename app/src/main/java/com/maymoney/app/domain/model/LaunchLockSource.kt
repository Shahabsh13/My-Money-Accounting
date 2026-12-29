package com.maymoney.app.domain.model

/** خواندنی‌های قفل شروع (067 WebView): کلیدهای خام `hesabno:lock`، `hesabno:pin` و `hesabno:biometric` (null یعنی کلید نیست). */
data class LaunchLockSource(val lockRaw: String?, val pinRaw: String?, val biometricRaw: String?)
