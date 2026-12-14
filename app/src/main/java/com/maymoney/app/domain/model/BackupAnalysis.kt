package com.maymoney.app.domain.model

/**
 * نتیجهٔ «سپر سلامت فایل پشتیبان» (`gq` در 067) برای یک پشتیبان My Money. مبلغ‌ها همان مقدار ذخیره‌شده‌اند (بدون تبدیل
 * ریال/تومان)؛ [detectedCurrency] فقط گزارش فیلد `currency` فایل است و Native هرگز با آن چیزی را تبدیل یا ذخیره نمی‌کند.
 */
data class BackupAnalysis(
    val success: Boolean,
    val errorMessage: String?,
    val healthVerified: Boolean,
    val sourceType: String,
    val sourceTitle: String,
    val sourceDescription: String,
    val transactionsCount: Int,
    val newAccounts: List<BackupNewAccount>,
    val existingAccountsCount: Int,
    val dateFrom: String,
    val dateTo: String,
    val totalTurnover: Double,
    val detectedCurrency: String,
    val samplePreviewCount: Int,
    val rawRowCount: Int,
    val encrypted: Boolean,
    val legacyStorage: Boolean,
    val restoreMode: BackupRestoreMode,
)
