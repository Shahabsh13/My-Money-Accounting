package com.maymoney.app.domain.model

/** N20: متن آخرین پشتیبان ابری برای مسیر بازیابی موجود (جایگزینی/ادغام). */
sealed interface CloudRestoreText {
    /** متن JSON پشتیبان My Money (رمزگشایی‌شده اگر رمزدار بود) و نام فایل ابری. */
    data class Ready(val text: String, val name: String) : CloudRestoreText
    data object NoBackups : CloudRestoreText
    /** فایل رمزدار است و رمزی نداریم ([wrong] = رمز داده‌شده نادرست بود). */
    data class NeedsPassword(val name: String, val wrong: Boolean) : CloudRestoreText
    data class Failed(val outcome: CloudSyncOutcome, val message: String) : CloudRestoreText
}
