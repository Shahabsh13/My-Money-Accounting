package com.maymoney.app.domain.model

/** N20: توکن دسترسی `drive.appdata` بی‌صدا (کار پس‌زمینه) یا با پنجرهٔ رضایت (لمس کاربر). */
sealed interface CloudTokenResult {
    data class Token(val value: String) : CloudTokenResult
    /** رضایت/ورود دوباره لازم است (فقط با لمس کاربر). */
    data object NeedsSignIn : CloudTokenResult
    data class Unavailable(val message: String) : CloudTokenResult
    data class NetworkError(val message: String) : CloudTokenResult
}
