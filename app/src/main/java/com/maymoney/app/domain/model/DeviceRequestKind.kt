package com.maymoney.app.domain.model

/**
 * راه گرفتن یک مجوز اندروید (فاز C، C-8c)، هم‌معنای `HnBridge.request*Permission` در `MainActivity`:
 * [GRANTED] مجوز همین حالا در گوشی داده شده (پل `true` برمی‌گرداند)، [RUNTIME_DIALOG] پنجرهٔ مجوز سیستم (`requestPermissions`)،
 * [APP_SETTINGS] صفحهٔ «اعلان‌ها»ی برنامه در تنظیمات اندروید (اندروید زیر ۱۳ با اعلان‌های خاموش).
 */
enum class DeviceRequestKind { GRANTED, RUNTIME_DIALOG, APP_SETTINGS }
