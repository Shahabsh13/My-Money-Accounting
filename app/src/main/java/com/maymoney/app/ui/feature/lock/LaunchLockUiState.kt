package com.maymoney.app.ui.feature.lock

/**
 * وضعیت صفحهٔ قفل شروع (067 WebView، `#hesabno-app-lock-overlay`). [enteredCount] فقط شمار رقم‌ها (خود رقم‌ها در ViewModel
 * می‌مانند)؛ [pristine] تا نخستین لمس: حلقهٔ فوکوس روی «۱» مثل مرجع (237 فوکوس را به نخستین دکمهٔ قفل می‌دهد)؛ [biometricRequest]
 * با هر لمس «بازگشایی با اثر انگشت» یک واحد بالا می‌رود تا میزبان پنجرهٔ BiometricPrompt را باز کند.
 */
data class LaunchLockUiState(
    val visible: Boolean = false,
    val enteredCount: Int = 0,
    val error: Boolean = false,
    val biometric: Boolean = false,
    val isLight: Boolean = false,
    val pristine: Boolean = true,
    val biometricRequest: Long = 0,
    val texts: LaunchLockTexts = LaunchLockViewModel.TEXTS,
    /** B213: قفل با دکمهٔ سربرگ خانه باز شد ⇒ ورود نرم (محو + بزرگ‌نمایی کوچک)؛ قفل هنگام باز شدن برنامه همیشه بی‌درنگ. */
    val animatedEntry: Boolean = false,
)
