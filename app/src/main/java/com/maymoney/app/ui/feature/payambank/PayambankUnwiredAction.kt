package com.maymoney.app.ui.feature.payambank

/**
 * دکمه‌های صفحهٔ «پیامبانک هوشمند» که هنوز وصل نیستند (فقط ظاهر): «دریافت از گوشی» (خواندن پیامک گوشی، گام ۷ نقشهٔ راه).
 * بقیهٔ دکمه‌ها در فاز C (C-4b) با [PayambankActions] وصل شدند.
 */
enum class PayambankUnwiredAction {
    FETCH_FROM_PHONE,
}
