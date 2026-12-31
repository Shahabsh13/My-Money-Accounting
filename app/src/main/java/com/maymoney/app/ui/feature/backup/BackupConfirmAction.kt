package com.maymoney.app.ui.feature.backup

/** کنشی که پس از «بله» پنجرهٔ تأیید اجرا می‌شود. */
enum class BackupConfirmAction {
    APPLY_RESTORE, RESET_AFTER_BACKUP,

    /** N20: «آخرین پشتیبان ابری بازیابی شود؟» پس از ورود با گوگل. */
    CLOUD_RESTORE,

    /** N20: «خروج از حساب» گوگل. */
    CLOUD_SIGN_OUT,
}
