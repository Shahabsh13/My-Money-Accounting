package com.maymoney.app.ui.feature.update

/**
 * N30: کارت «نسخهٔ X آماده است» درون برنامه: [notes] متن فارسی انتشار، [progress] ۰…۱ هنگام دانلود با [progressText]، [message] خطای نرم
 * یا راهنمای اجازهٔ نصب، [primaryLabel] «دانلود و نصب» / «ادامهٔ دانلود» / «نصب».
 */
data class UpdateUiState(
    val visible: Boolean = false,
    val themeRaw: String? = null,
    val title: String = "",
    val notes: String = "",
    val phase: UpdatePhase = UpdatePhase.IDLE,
    val progress: Float = 0f,
    val progressText: String = "",
    val message: String? = null,
    val primaryLabel: String = UpdateViewModel.DOWNLOAD,
)
