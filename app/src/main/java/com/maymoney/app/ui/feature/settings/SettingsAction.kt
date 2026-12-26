package com.maymoney.app.ui.feature.settings

/**
 * لمس ردیف‌های «تنظیمات پایه» (فاز C، C-8). [SECURITY]، [NOTIFICATIONS] و [NUMBER_FORMAT] پنجرهٔ نوشتنی خود را باز می‌کنند؛
 * [HOME_WIDGETS] («تنظیمات صفحه اول»، `jk`) از C-8b پنجرهٔ جدای `HomeWidgetsViewModel` را باز می‌کند (میزبان آن را می‌فرستد؛
 * `SettingsViewModel` خودش با آن کاری نمی‌کند).
 */
enum class SettingsAction { HOME_WIDGETS, SECURITY, NOTIFICATIONS, NUMBER_FORMAT }
