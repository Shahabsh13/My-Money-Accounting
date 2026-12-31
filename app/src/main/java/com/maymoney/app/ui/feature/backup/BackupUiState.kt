package com.maymoney.app.ui.feature.backup

import com.maymoney.app.domain.model.DataHealthReport

/**
 * وضعیت پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها». متن‌ها قالب‌خورده‌اند (ارقام فارسی): [lastBackupText]، [documentBadge]
 * («۳۹ سند فعال»)، [driveConnected]، [driveFileText] («فایل متصل: …» یا توضیح پیش‌فرض)، [driveSyncDate]/[driveSyncTime]
 * (برچسب 105 و ساعت؛ خالی اگر همگام‌سازی نشده)؛ [health] نتیجهٔ آخرین «بررسی سلامت داده‌ها» در همین باز شدن (null = هنوز نه)؛
 * [resetOpen] لایهٔ هشدار «ریست برنامه».
 */
data class BackupUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val tab: BackupTab = BackupTab.BACKUP,
    val lastBackupText: String = "",
    val documentBadge: String = "",
    val driveConnected: Boolean = false,
    val driveFileText: String = "",
    val driveSyncDate: String = "",
    val driveSyncTime: String = "",
    val health: DataHealthReport? = null,
    val resetOpen: Boolean = false,
    /** برش پشتیبان‌گیری: «در حال آنالیز و بررسی ساختار فایل...». */
    val analyzing: Boolean = false,
    /** متن هشدار «سپر سلامت فایل: فایل انتخابی رد شد» (`ee`). */
    val rejected: String? = null,
    val preview: BackupPreviewUi? = null,
    /** پنجرهٔ PIN ریست (null = بسته). */
    val pin: BackupPinState? = null,
    /** دکمهٔ 205 «بازگرداندن داده‌های قبل از آخرین ریست». */
    val safetyAvailable: Boolean = false,
    /** پیام «تعمیر ایمن» هر کلید خراب (078). */
    val repairMessages: Map<String, String> = emptyMap(),
    /** B199 پشتیبان خودکار: بخش فقط وقتی نوشتن‌ها وصل‌اند ([autoAvailable])؛ کلید (پیش‌فرض روشن)، «آخرین …» و فایل‌های نگه‌داشته. */
    val autoAvailable: Boolean = false,
    val autoEnabled: Boolean = true,
    val autoLastText: String = "",
    val autoFiles: List<AutoBackupFileUi> = emptyList(),
    /**
     * N20 همگام‌سازی گوگل: [cloudAvailable] ورود با گوگل در این نسخه هست (نسخهٔ نصبی)؛ [cloudEmail] حساب پیوندشده (null = نه)؛
     * [cloudLastSyncText] «آخرین همگام‌سازی: امروز، ۱۷:۵۳» (تاریخ شمسی)؛ [cloudNote] صف/خطای نرم؛ [cloudBusy] کار در جریان.
     */
    val cloudAvailable: Boolean = false,
    val cloudEmail: String? = null,
    val cloudLastSyncText: String = "",
    val cloudNote: String = "",
    val cloudEncrypted: Boolean = false,
    val cloudBusy: Boolean = false,
    val request: BackupRequest? = null,
    val toast: com.maymoney.app.ui.feature.transactions.TransactionToastUi? = null,
)
