package com.maymoney.app.ui.feature.payambank

/**
 * دکمه‌های صفحهٔ «پیامبانک هوشمند» که از راه `onUnwired` به میزبان می‌رسند: «دریافت از گوشی» — از گام ۷ (۲۰۲۶-۱۲-۳۰) میزبان آن را
 * به `PayambankViewModel.fetchFromPhone` می‌دهد (خواندن صندوق پیامک گوشی). بقیهٔ دکمه‌ها در فاز C (C-4b) با [PayambankActions] وصل‌اند.
 */
enum class PayambankUnwiredAction {
    FETCH_FROM_PHONE,
}
