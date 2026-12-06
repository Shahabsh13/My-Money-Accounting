package com.maymoney.app.ui.feature.nativemigration

import com.maymoney.app.domain.migration.LegacyMigrationReport

/**
 * وضعیت صفحهٔ آزمایشی مهاجرت دادهٔ WebView به Native.
 *
 * [report] آخرین گزارش موفق (یا null اگر هنوز مهاجرتی نشده)، [busy] در حال اجرا بودن یک عمل و
 * [errorMessage] پیام خطای آخرین عمل ناموفق است (مهاجرت ناموفق کامل برمی‌گردد).
 */
data class NativeMigrationUiState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val report: LegacyMigrationReport? = null,
    val errorMessage: String? = null,
    val cleared: Boolean = false,
)
