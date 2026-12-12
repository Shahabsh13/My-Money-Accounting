package com.maymoney.app.domain.model

/** نمای فقط-خواندنی صفحهٔ «مدیریت دسترسی‌ها» (بند ۵، `oq`). */
data class PermissionsPageView(
    val title: String,
    val summaryLabel: String,
    val grantedCount: Int,
    val total: Int,
    val countText: String,
    val percent: Int,
    val percentText: String,
    val barTone: PermissionBarTone,
    val privacyLabel: String,
    val privacyText: String,
    val cards: List<PermissionCard>,
)
