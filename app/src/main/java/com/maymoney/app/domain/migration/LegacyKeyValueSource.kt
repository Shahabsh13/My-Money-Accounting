package com.maymoney.app.domain.migration

/**
 * منبع فقط-خواندنی دادهٔ نسخهٔ WebView (جدول `kv_store` با کلیدهای `hesabno:*`).
 *
 * پیاده‌سازی‌ها هرگز در منبع نمی‌نویسند یا از آن پاک نمی‌کنند؛ دادهٔ قدیمی تا تأیید کامل مهاجرت دست‌نخورده می‌ماند.
 */
interface LegacyKeyValueSource {
    /** همهٔ کلیدها و مقدار خام رشته‌ای آن‌ها، دقیقاً همان‌طور که ذخیره شده‌اند. */
    suspend fun readAll(): Map<String, String>
}
