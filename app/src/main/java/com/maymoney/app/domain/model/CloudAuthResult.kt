package com.maymoney.app.domain.model

/** N20: نتیجهٔ «ورود با گوگل» (Credential Manager + مجوز `drive.appdata`). پیام‌ها فارسی و آمادهٔ نمایش‌اند. */
sealed interface CloudAuthResult {
    data class Linked(val email: String) : CloudAuthResult
    data object Cancelled : CloudAuthResult
    /** سرویس‌های گوگل یا Credential Manager روی گوشی نیست. */
    data class Unavailable(val message: String) : CloudAuthResult
    /** شکست نرم (شبکه/VPN یا خطای دیگر). */
    data class Failed(val message: String) : CloudAuthResult
}
