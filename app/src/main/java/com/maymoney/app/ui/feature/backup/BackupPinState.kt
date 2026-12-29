package com.maymoney.app.ui.feature.backup

/** پنجرهٔ «تأیید ریست با PIN» (108): [entered] رقم‌های لاتین (حداکثر ۴)، [error] پیام خطا، [withBackup] ریست با پشتیبان. */
data class BackupPinState(val entered: String = "", val error: String? = null, val withBackup: Boolean = false)
