package com.maymoney.app.domain.model

/** هفت دسترسی صفحهٔ «مدیریت دسترسی‌ها» (`ub` در 067) به همان ترتیب؛ [key] نام خاصیت در `hesabno:permissions`. */
enum class PermissionKey(val key: String) {
    STORAGE("storage"),
    SMS("sms"),
    NOTIFICATIONS("notifications"),
    CAMERA("camera"),
    BIOMETRICS("biometrics"),
    CLIPBOARD("clipboard"),
    NETWORK("network"),
}
