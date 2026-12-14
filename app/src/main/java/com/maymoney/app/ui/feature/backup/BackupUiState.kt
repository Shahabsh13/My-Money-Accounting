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
)
