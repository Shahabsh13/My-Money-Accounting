package com.maymoney.app.ui.feature.settings

/**
 * ردیف‌های «تنظیمات پایه» که پنجرهٔ نوشتنی WebView را باز می‌کنند و هنوز وصل نیستند (فقط ظاهر؛ ممیزی بند ۵-۲):
 * «تنظیمات صفحه اول» (`jk`)، «قفل امنیتی» (پنجرهٔ PIN/اثر انگشت)، «اعلان‌ها» (یادآوری روزانه + هشدار چک وام و قسط) و
 * «جداسازی ارقام» (`Oq` بدون گزینهٔ واحد پول). لمس فقط این رویداد را می‌دهد و هیچ نوشتنی نیست.
 */
enum class SettingsUnwiredAction { HOME_WIDGETS, SECURITY, NOTIFICATIONS, NUMBER_FORMAT }
