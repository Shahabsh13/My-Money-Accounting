package com.maymoney.app.ui.feature.backup

import com.maymoney.app.domain.model.ExportFile

/**
 * کاری که فقط میزبان اندروید می‌تواند بکند (پنجرهٔ ذخیره/انتخاب SAF، فایل درایو، Downloads، پنجرهٔ سیستم، کلیپ‌بورد، شروع دوباره)؛
 * میزبان پس از انجام، نتیجه را به [BackupViewModel] برمی‌گرداند و درخواست را مصرف می‌کند.
 */
sealed interface BackupRequest {
    /** `Q$` ⇒ `HnBridge.saveManualBackup`: پنجرهٔ ذخیرهٔ JSON با نام پیشنهادی. */
    data class SaveJson(val filename: String, val text: String) : BackupRequest

    /** فایل در Downloads (`Ua`/`HnBridge.saveBackup`)؛ [report] = نتیجه به ViewModel برگردد (پشتیبان پیش از ریست). */
    data class Download(val file: ExportFile, val report: Boolean = false) : BackupRequest

    /** «انتخاب فایل پشتیبان از دستگاه». */
    data object PickFile : BackupRequest

    /** `connectCloudDrive`: ساخت فایل در درایو (SAF، مجوز ماندگار) و نوشتن [payload]. */
    data class DriveConnect(val payload: String) : BackupRequest

    /** `syncToCloudDrive`: نوشتن در فایل متصل؛ شکست ⇒ اتصال دوباره (مثل `handleCloudSync`). */
    data class DriveSync(val payload: String) : BackupRequest

    data object DriveDisconnect : BackupRequest

    /** `pickCloudBackupToRestore`: انتخابگر درایو (بستهٔ `com.google.android.apps.docs`) یا پنجرهٔ «گوگل درایو در دسترس نیست». */
    data object DrivePick : BackupRequest

    /** `window.confirm` (پنجرهٔ سیستم «بله»/«انصراف» مثل `onJsConfirm` در `MainActivity`). */
    data class Confirm(val message: String, val action: BackupConfirmAction) : BackupRequest

    /** `window.alert` («باشه»). */
    data class Alert(val message: String) : BackupRequest

    data class Clipboard(val text: String) : BackupRequest

    /**
     * N20: پنجرهٔ گذرواژهٔ پشتیبان ابری ([forRestore] = برای بازکردن پشتیبان رمزدار ابر، وگرنه روشن کردن رمزگذاری؛ [wrong] = گذرواژهٔ قبلی
     * نادرست بود).
     */
    data class CloudPassphrase(val forRestore: Boolean, val wrong: Boolean = false) : BackupRequest

    /** بارگذاری دوباره پس از بازیابی/ریست (`__hesabnoSoftReload`): کل برنامه از نو. */
    data object Restart : BackupRequest
}
