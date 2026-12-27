package com.maymoney.app.ui.feature.permissions

/**
 * دکمه‌های پایین «مدیریت دسترسی‌ها» (فاز C، C-8c؛ جای `PermissionsUnwiredAction`): [RESET] «بازنشانی پیش‌فرض» (`db(vu)`) و
 * [GRANT_ALL] «اعطای همه». کلید هر دسترسی با `onToggle` می‌آید؛ «تأیید و ذخیره» مثل WebView فقط می‌بندد.
 */
enum class PermissionsAction { RESET, GRANT_ALL }
