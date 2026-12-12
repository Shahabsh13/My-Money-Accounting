package com.maymoney.app.domain.model

/** نمای فقط-خواندنی صفحهٔ «تنظیمات پایه» (بند ۵). */
data class SettingsPageView(
    val title: String,
    val rows: List<SettingsRow>,
)
