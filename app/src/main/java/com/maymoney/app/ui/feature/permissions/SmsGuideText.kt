package com.maymoney.app.ui.feature.permissions

/** B180: متن راهنمای HyperOS کارت «پیامک‌ها» (دریافت پیامک بانکی وقتی برنامه بسته است). */
object SmsGuideText {
    const val TITLE = "گوشی شیائومی / پوکو (HyperOS)"
    val STEPS: List<String> = listOf(
        "۱. در تنظیمات برنامه «شروع خودکار» (Autostart) را روشن کنید.",
        "۲. در «مجوزهای برنامه» ← «سایر مجوزها»، «پیامک سرویس» (Service SMS) را «اجازه» دهید.",
        "۳. «صرفه‌جویی باتری» برنامه را «بدون محدودیت» بگذارید.",
    )
    const val APP_SETTINGS = "تنظیمات برنامه"
    const val SENDER = "شمارهٔ فرستندهٔ بانک"

    /** سازندهٔ گوشی شیائومی/ردمی/پوکو (`Build.MANUFACTURER`/`Build.BRAND`). */
    fun isXiaomiFamily(manufacturer: String?, brand: String?): Boolean =
        listOf(manufacturer, brand).any { v -> v != null && listOf("xiaomi", "redmi", "poco").any { v.lowercase().contains(it) } }
}
