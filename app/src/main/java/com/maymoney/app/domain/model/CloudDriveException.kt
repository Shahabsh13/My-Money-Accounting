package com.maymoney.app.domain.model

/**
 * N20: خطای تماس با Drive REST v3. [kind] تعیین می‌کند چه کنیم: [Kind.NETWORK] (بی اینترنت، VPN قطع، ۴۲۹/۵xx) = نرم، در صف می‌ماند و
 * بعداً دوباره تلاش می‌شود؛ [Kind.AUTH] (۴۰۱/مجوز ناکافی) = ورود دوباره لازم؛ [Kind.SERVER] = خطای دیگر (بی تکرار پیاپی).
 */
class CloudDriveException(val kind: Kind, message: String, cause: Throwable? = null) : Exception(message, cause) {
    enum class Kind { NETWORK, AUTH, SERVER }
}
