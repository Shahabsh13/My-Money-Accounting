package com.maymoney.app.ui.feature.settings

/**
 * لمس ردیف‌های «تنظیمات پایه» (فاز C، C-8). [SECURITY]، [NOTIFICATIONS] و [NUMBER_FORMAT] پنجرهٔ نوشتنی خود را باز می‌کنند؛
 * [HOME_WIDGETS] («تنظیمات صفحه اول»، `jk`) در برش C-8b وصل می‌شود و تا آن زمان هیچ کاری نمی‌کند (ممیزی «فاز C — C-8»).
 */
enum class SettingsAction { HOME_WIDGETS, SECURITY, NOTIFICATIONS, NUMBER_FORMAT }
